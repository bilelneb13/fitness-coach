package app.fitnesscoach.training.proposal;

import app.fitnesscoach.common.ConflictException;
import app.fitnesscoach.common.NotFoundException;
import app.fitnesscoach.member.Member;
import app.fitnesscoach.training.TrainingMembers;
import app.fitnesscoach.training.exercise.Exercise;
import app.fitnesscoach.training.exercise.ExerciseLibrary;
import app.fitnesscoach.training.program.Program;
import app.fitnesscoach.training.program.ProgramDay;
import app.fitnesscoach.training.program.ProgramService;
import app.fitnesscoach.training.program.ProgramSlot;
import app.fitnesscoach.training.session.SessionService;
import app.fitnesscoach.training.session.SetLog;
import app.fitnesscoach.training.session.SetLogRepository;
import app.fitnesscoach.training.session.WorkoutSession;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.UUID;
import java.util.function.Function;
import java.util.stream.Collectors;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** Program improvement proposals: computed by {@link ProgramAnalyzer}, applied only when the owner accepts. */
@Service
public class ProposalService {

    static final int STALL_SESSIONS = 3;

    private final ProposalRepository proposals;
    private final ProgramService programs;
    private final ExerciseLibrary library;
    private final SetLogRepository sets;
    private final TrainingMembers members;

    public ProposalService(ProposalRepository proposals, ProgramService programs, ExerciseLibrary library,
                           SetLogRepository sets, TrainingMembers members) {
        this.proposals = proposals;
        this.programs = programs;
        this.library = library;
        this.sets = sets;
        this.members = members;
    }

    public record ProposalView(UUID id, ChangeType changeType, String title, String rationale,
                               ProposalStatus status, Instant createdAt) {
        static ProposalView of(Proposal p) {
            return new ProposalView(p.getId(), p.getChangeType(), p.getTitle(), p.getRationale(), p.getStatus(),
                    p.getCreatedAt());
        }
    }

    /** Re-runs the checks: adds new proposals, drops pending ones that no longer apply. Returns pending ones. */
    @Transactional
    public List<ProposalView> refresh(UUID memberId, UUID programId) {
        Member me = members.get(memberId);
        Program program = programs.owned(memberId, programId);
        UUID household = me.getHousehold().getId();
        List<Exercise> all = library.all(household);
        Map<String, Exercise> byId = all.stream().collect(Collectors.toMap(Exercise::id, e -> e));
        Function<String, Exercise> lookup = byId::get;

        List<ProgramAnalyzer.Candidate> candidates =
                ProgramAnalyzer.analyze(program, lookup, all, stalledSlots(memberId, program));
        Set<String> keys = candidates.stream().map(ProgramAnalyzer.Candidate::ruleKey).collect(Collectors.toSet());

        List<Proposal> existing = proposals.findByProgramIdOrderByCreatedAt(programId);
        Set<String> blocked = new HashSet<>();
        for (Proposal p : existing) {
            if (p.getStatus() == ProposalStatus.PENDING && !keys.contains(p.getRuleKey())) {
                proposals.delete(p);
            } else if (p.getStatus() != ProposalStatus.ACCEPTED) {
                blocked.add(p.getRuleKey());
            }
        }
        for (ProgramAnalyzer.Candidate c : candidates) {
            if (!blocked.contains(c.ruleKey())) {
                proposals.save(new Proposal(programId, c));
            }
        }
        proposals.flush();
        return pending(memberId, programId);
    }

    @Transactional(readOnly = true)
    public List<ProposalView> pending(UUID memberId, UUID programId) {
        programs.owned(memberId, programId);
        return proposals.findByProgramIdAndStatusOrderByCreatedAt(programId, ProposalStatus.PENDING).stream()
                .map(ProposalView::of).toList();
    }

    @Transactional
    public ProposalView accept(UUID memberId, UUID proposalId) {
        Proposal p = owned(memberId, proposalId);
        Program program = programs.owned(memberId, p.getProgramId());
        if (p.getStatus() != ProposalStatus.PENDING) {
            return ProposalView.of(p);
        }
        boolean applied = switch (p.getChangeType()) {
            case SET_SETS -> program.slot(p.getSlotId()).map(s -> {
                s.setSets(p.getSets());
                return true;
            }).orElse(false);
            case SET_REP_RANGE -> program.slot(p.getSlotId()).map(s -> {
                s.setRepRange(p.getRepMin(), p.getRepMax());
                return true;
            }).orElse(false);
            case SWAP_EXERCISE -> program.slot(p.getSlotId()).map(s -> {
                s.setExerciseId(p.getExerciseId());
                return true;
            }).orElse(false);
            case ADD_EXERCISE -> program.day(p.getDayId()).map(d -> {
                d.addSlot(p.getExerciseId(), p.getSets(), p.getRepMin(), p.getRepMax(), 75, null, null);
                return true;
            }).orElse(false);
        };
        if (!applied) {
            proposals.delete(p);
            throw new ConflictException("The program changed since this was proposed. Check the program again.");
        }
        program.touch();
        p.decide(ProposalStatus.ACCEPTED);
        return ProposalView.of(p);
    }

    @Transactional
    public ProposalView reject(UUID memberId, UUID proposalId) {
        Proposal p = owned(memberId, proposalId);
        if (p.getStatus() == ProposalStatus.PENDING) {
            p.decide(ProposalStatus.REJECTED);
        }
        return ProposalView.of(p);
    }

    private Proposal owned(UUID memberId, UUID proposalId) {
        Proposal p = proposals.findById(proposalId).orElseThrow(() -> new NotFoundException("Proposal not found"));
        programs.owned(memberId, p.getProgramId());
        return p;
    }

    /** Slots whose exercise's best estimated one-rep max has not beaten the oldest of its last three sessions. */
    Set<UUID> stalledSlots(UUID memberId, Program program) {
        Set<UUID> stalled = new HashSet<>();
        Map<String, Boolean> cache = new HashMap<>();
        for (ProgramDay day : program.getDays()) {
            for (ProgramSlot slot : day.getSlots()) {
                if (cache.computeIfAbsent(slot.getExerciseId(), id -> isStalled(memberId, id))) {
                    stalled.add(slot.getId());
                }
            }
        }
        return stalled;
    }

    /** Looks at the machine used last: numbers from another machine say nothing about a stall. */
    private boolean isStalled(UUID memberId, String exerciseId) {
        UUID machine = sets.newestSets(memberId, exerciseId, PageRequest.of(0, 1)).stream()
                .map(SetLog::getMachineId).filter(Objects::nonNull).findFirst().orElse(SetLogRepository.NO_MACHINE);
        List<WorkoutSession> recent = sets.sessionsOnMachine(memberId, exerciseId, machine, SetLogRepository.NO_MACHINE,
                PageRequest.of(0, STALL_SESSIONS));
        if (recent.size() < STALL_SESSIONS) {
            return false;
        }
        List<BigDecimal> best = recent.stream().map(s -> sets.findBySessionIdAndExerciseIdOrderBySetNumber(s.getId(), exerciseId)
                        .stream().filter(l -> l.isWorking() && l.getHoldSeconds() == null
                                && Objects.requireNonNullElse(l.getMachineId(), SetLogRepository.NO_MACHINE).equals(machine))
                        .map(l -> SessionService.estimatedOneRepMax(l.getWeightKg(), l.getReps()))
                        .max(BigDecimal::compareTo).orElse(BigDecimal.ZERO))
                .toList();
        BigDecimal oldest = best.get(STALL_SESSIONS - 1);
        return best.subList(0, STALL_SESSIONS - 1).stream().allMatch(b -> b.compareTo(oldest) <= 0);
    }

}
