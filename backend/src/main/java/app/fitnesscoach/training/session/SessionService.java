package app.fitnesscoach.training.session;

import app.fitnesscoach.common.BadRequestException;
import app.fitnesscoach.common.ConflictException;
import app.fitnesscoach.common.NotFoundException;
import app.fitnesscoach.member.Member;
import app.fitnesscoach.training.TrainingMembers;
import app.fitnesscoach.training.exercise.Exercise;
import app.fitnesscoach.training.exercise.ExerciseLibrary;
import app.fitnesscoach.training.exercise.Muscle;
import app.fitnesscoach.training.exercise.Equipment;
import app.fitnesscoach.training.machine.Machine;
import app.fitnesscoach.training.machine.MachineService;
import app.fitnesscoach.training.program.Program;
import app.fitnesscoach.training.program.ProgramDay;
import app.fitnesscoach.training.program.ProgramRepository;
import app.fitnesscoach.training.program.ProgramSlot;
import app.fitnesscoach.training.routine.Area;
import app.fitnesscoach.training.routine.Drill;
import app.fitnesscoach.training.routine.DrillCatalog;
import app.fitnesscoach.training.routine.Phase;
import app.fitnesscoach.training.routine.RoutineService;
import app.fitnesscoach.training.routine.RoutineService.RoutineView;
import app.fitnesscoach.training.session.Comparison.Done;
import app.fitnesscoach.training.session.DoubleProgression.LoggedSet;
import app.fitnesscoach.training.session.SessionViews.BlocksRequest;
import app.fitnesscoach.training.session.SessionViews.CardioBlock;
import app.fitnesscoach.training.session.SessionViews.ComparisonView;
import app.fitnesscoach.training.session.SessionViews.DrillsRequest;
import app.fitnesscoach.training.session.SessionViews.ElsewhereView;
import app.fitnesscoach.training.session.SessionViews.HistoryEntry;
import app.fitnesscoach.training.session.SessionViews.LastTime;
import app.fitnesscoach.training.session.SessionViews.PlannedDrill;
import app.fitnesscoach.training.session.SessionViews.RoutineBlock;
import app.fitnesscoach.training.session.SessionViews.RoutinePlan;
import app.fitnesscoach.training.session.SessionViews.SessionExercise;
import app.fitnesscoach.training.session.SessionViews.SessionSummary;
import app.fitnesscoach.training.session.SessionViews.SessionView;
import app.fitnesscoach.training.session.SessionViews.SetRequest;
import app.fitnesscoach.training.session.SessionViews.SetView;
import app.fitnesscoach.training.session.SessionViews.SlotSettingsRequest;
import app.fitnesscoach.training.session.SessionViews.StartRequest;
import app.fitnesscoach.training.session.SessionViews.SwapRequest;
import app.fitnesscoach.training.session.SessionViews.TogetherView;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalTime;
import java.time.ZoneId;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Collectors;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** Training sessions: start, log sets fast, swap exercises, check off the blocks, finish. Owner only. */
@Service
public class SessionService {

    private static final int MAX_HISTORY = 12;
    /** A session in the same conditions is preferred over a newer one only when it is this recent. */
    private static final int COMPARABLE_DAYS = 42;

    private final WorkoutSessionRepository sessions;
    private final SetLogRepository sets;
    private final SessionSwapRepository swaps;
    private final TogetherSessionRepository togethers;
    private final ProgramRepository programs;
    private final ExerciseLibrary library;
    private final TrainingMembers members;
    private final SessionMachineRepository sessionMachines;
    private final MachineService machines;
    private final RoutineService routines;

    public SessionService(WorkoutSessionRepository sessions, SetLogRepository sets, SessionSwapRepository swaps,
                          TogetherSessionRepository togethers, ProgramRepository programs, ExerciseLibrary library,
                          TrainingMembers members, SessionMachineRepository sessionMachines,
                          MachineService machines, RoutineService routines) {
        this.sessions = sessions;
        this.sets = sets;
        this.swaps = swaps;
        this.togethers = togethers;
        this.programs = programs;
        this.library = library;
        this.members = members;
        this.sessionMachines = sessionMachines;
        this.machines = machines;
        this.routines = routines;
    }

    // ---- Starting and finishing ----

    @Transactional
    public SessionView start(UUID memberId, StartRequest request) {
        Member me = members.get(memberId);
        sessions.findFirstByMemberIdAndFinishedAtIsNullOrderByStartedAtDesc(memberId).ifPresent(open -> {
            throw new ConflictException("Finish or discard the session you already started");
        });
        LocalDate date = request.date() != null ? request.date() : members.today(me);

        ProgramDay day = null;
        if (request.programDayId() != null) {
            day = programs.findDay(request.programDayId())
                    .filter(d -> d.getProgram().getMemberId().equals(memberId))
                    .orElseThrow(() -> new NotFoundException("Program day not found"));
        }
        TogetherSession together = null;
        if (request.togetherId() != null) {
            together = togethers.findById(request.togetherId())
                    .filter(t -> t.getHouseholdId().equals(me.getHousehold().getId()))
                    .orElseThrow(() -> new NotFoundException("Together session not found"));
            if (!together.getDate().equals(date)) {
                throw new BadRequestException("That together session was for another day");
            }
        }

        List<WorkoutSession> finished = sessions.findByMemberIdAndFinishedAtIsNotNullOrderByDateDescFinishedAtDesc(memberId);
        boolean cardioMissedTwice = NeverMissTwice.state(Block.CARDIO, finished) == NeverMissTwice.State.MISSED_TWICE;
        boolean mobilityMissedTwice =
                NeverMissTwice.state(Block.MOBILITY, finished) == NeverMissTwice.State.MISSED_TWICE;
        Block leadWith = cardioMissedTwice ? Block.CARDIO : mobilityMissedTwice ? Block.MOBILITY : null;
        boolean cardioPlanned = (day != null && day.isCardioFinisher()) || cardioMissedTwice;

        TimeSlot slot = request.timeSlot() != null ? request.timeSlot() : defaultSlot(me);
        WorkoutSession session = new WorkoutSession(memberId, day == null ? null : day.getId(),
                day == null ? "Free session" : day.getName(), date, slot, cardioPlanned, leadWith);
        if (together != null) {
            session.setTogetherId(together.getId());
            List<WorkoutSession> group = sessions.findByTogetherId(together.getId());
            if (group.stream().anyMatch(WorkoutSession::isCardioPlanned)) {
                session.setCardioPlanned(true);
            }
            if (session.isCardioPlanned()) {
                group.forEach(s -> s.setCardioPlanned(true));
            }
            // The warm-up is shared, so if a partner already did it, it is done for you too.
            group.stream().map(WorkoutSession::getMobilityStatus).filter(Objects::nonNull).findFirst()
                    .ifPresent(session::setMobilityStatus);
            group.forEach(s -> session.setDrillsDone(List.of(), s.getDrillsDone()));
        }
        return view(me, sessions.save(session));
    }

    @Transactional
    public SessionView finish(UUID memberId, UUID sessionId) {
        Member me = members.get(memberId);
        WorkoutSession session = owned(memberId, sessionId);
        if (!session.isFinished()) {
            session.finish();
        }
        return view(me, session);
    }

    @Transactional
    public void discard(UUID memberId, UUID sessionId) {
        WorkoutSession session = owned(memberId, sessionId);
        UUID togetherId = session.getTogetherId();
        sessions.delete(session);
        // Without anyone left in it, the partner would be invited to a workout that no longer exists.
        if (togetherId != null && sessions.findByTogetherId(togetherId).isEmpty()) {
            togethers.deleteById(togetherId);
        }
    }

    @Transactional
    public SessionView setLastMeal(UUID memberId, UUID sessionId, LastMeal meal) {
        Member me = members.get(memberId);
        WorkoutSession session = owned(memberId, sessionId);
        session.setLastMeal(meal, Conditions.of(session, zone(me)).part());
        return view(me, session);
    }

    /** Invites the household to train together today: shared warm-up and finisher, separate lifts. */
    @Transactional
    public SessionView trainTogether(UUID memberId, UUID sessionId) {
        Member me = members.get(memberId);
        WorkoutSession session = owned(memberId, sessionId);
        if (session.getTogetherId() == null) {
            TogetherSession together = togethers.save(
                    new TogetherSession(me.getHousehold().getId(), memberId, session.getDate()));
            session.setTogetherId(together.getId());
        }
        return view(me, session);
    }

    // ---- Blocks ----

    @Transactional
    public SessionView updateBlocks(UUID memberId, UUID sessionId, BlocksRequest request) {
        Member me = members.get(memberId);
        WorkoutSession session = owned(memberId, sessionId);
        List<WorkoutSession> targets = session.getTogetherId() == null
                ? List.of(session)
                : sessions.findByTogetherId(session.getTogetherId());
        for (WorkoutSession s : targets) {
            if (request.mobility() != null) {
                s.setMobilityStatus(request.mobility());
            }
            if (request.stretching() != null) {
                s.setStretchingStatus(request.stretching());
            }
            if (request.cardio() != null) {
                s.setCardioPlanned(true);
                s.setCardioStatus(request.cardio());
            }
        }
        return view(me, session);
    }

    /**
     * Ticks drills off. Every drill of the routine makes it done, and as many as the short version has makes it
     * the short version, whichever drills they are.
     */
    @Transactional
    public SessionView updateDrills(UUID memberId, UUID sessionId, DrillsRequest request) {
        Member me = members.get(memberId);
        WorkoutSession session = owned(memberId, sessionId);
        Phase phase = request.phase();
        List<String> ofPhase = DrillCatalog.all().stream().filter(d -> d.phase() == phase).map(Drill::id).toList();
        List<String> planned = routines.get(memberId, areaOf(me, session), phase).drills().stream().map(Drill::id).toList();
        List<String> done = planned.stream().filter(request.done()::contains).toList();
        BlockStatus status = done.size() == planned.size() ? BlockStatus.DONE
                : done.size() >= phase.shortCount() ? BlockStatus.MINIMUM : null;
        List<WorkoutSession> targets = session.getTogetherId() == null
                ? List.of(session)
                : sessions.findByTogetherId(session.getTogetherId());
        for (WorkoutSession s : targets) {
            s.setDrillsDone(ofPhase, done);
            if (phase == Phase.BEFORE) {
                s.setMobilityStatus(status);
            } else {
                s.setStretchingStatus(status);
            }
        }
        return view(me, session);
    }

    /** Uses the warm-up and stretches of another area in this session. Null follows the exercises again. */
    @Transactional
    public SessionView setRoutineArea(UUID memberId, UUID sessionId, Area area) {
        Member me = members.get(memberId);
        WorkoutSession session = owned(memberId, sessionId);
        session.setRoutineArea(area);
        return view(me, session);
    }

    // ---- Sets and swaps ----

    @Transactional
    public SessionView logSet(UUID memberId, UUID sessionId, SetRequest request) {
        Member me = members.get(memberId);
        WorkoutSession session = owned(memberId, sessionId);
        SetDetails details = request.details();
        check(me, request.exerciseId(), details);
        if (request.slotId() != null) {
            slotOf(session, request.slotId());
        }
        List<SetLog> existing = request.slotId() != null
                ? sets.findBySessionIdAndSlotIdOrderBySetNumber(sessionId, request.slotId())
                : sets.findBySessionIdAndExerciseIdOrderBySetNumber(sessionId, request.exerciseId()).stream()
                        .filter(l -> l.getSlotId() == null).toList();
        int number = existing.stream().mapToInt(SetLog::getSetNumber).max().orElse(0) + 1;
        sets.save(new SetLog(sessionId, request.slotId(), request.exerciseId(), number,
                machineFor(memberId, sessionId, request.exerciseId()), details, request.restSeconds(), Boolean.TRUE.equals(request.restEstimated())));
        return view(me, session);
    }

    @Transactional
    public SessionView updateSet(UUID memberId, UUID sessionId, UUID setId, SetDetails update) {
        Member me = members.get(memberId);
        WorkoutSession session = owned(memberId, sessionId);
        SetLog log = ownedSet(sessionId, setId);
        check(me, log.getExerciseId(), update);
        log.update(update);
        return view(me, session);
    }

    @Transactional
    public SessionView deleteSet(UUID memberId, UUID sessionId, UUID setId) {
        Member me = members.get(memberId);
        WorkoutSession session = owned(memberId, sessionId);
        sets.delete(ownedSet(sessionId, setId));
        return view(me, session);
    }

    /** Takes an exercise added on the spot out of the session, with its sets. Sets done for the program stay. */
    @Transactional
    public SessionView removeExercise(UUID memberId, UUID sessionId, String exerciseId) {
        Member me = members.get(memberId);
        WorkoutSession session = owned(memberId, sessionId);
        Set<UUID> planned = dayOf(session).map(ProgramDay::getSlots).orElse(List.of()).stream()
                .map(ProgramSlot::getId).collect(Collectors.toSet());
        sets.deleteAll(sets.findBySessionIdAndExerciseIdOrderBySetNumber(sessionId, exerciseId).stream()
                .filter(l -> l.getSlotId() == null || !planned.contains(l.getSlotId())).toList());
        return view(me, session);
    }

    /**
     * Swaps the exercise in a slot for this session. Each exercise keeps its own progression history,
     * and the slot remembers what was done in it, so nothing is lost either way. With {@code permanent},
     * the program itself changes too.
     */
    @Transactional
    public SessionView swap(UUID memberId, UUID sessionId, SwapRequest request) {
        Member me = members.get(memberId);
        WorkoutSession session = owned(memberId, sessionId);
        library.requireKnown(me.getHousehold().getId(), request.exerciseId());
        ProgramSlot slot = slotOf(session, request.slotId());
        if (Boolean.TRUE.equals(request.permanent())) {
            slot.setExerciseId(request.exerciseId());
            slot.getDay().getProgram().touch();
        }
        Optional<SessionSwap> existing = swaps.findBySessionIdAndSlotId(sessionId, slot.getId());
        if (slot.getExerciseId().equals(request.exerciseId())) {
            existing.ifPresent(swaps::delete);
        } else if (existing.isPresent()) {
            existing.get().setExerciseId(request.exerciseId());
        } else {
            swaps.save(new SessionSwap(sessionId, slot.getId(), request.exerciseId()));
        }
        return view(me, session);
    }

    /**
     * Keeps the rest time and weight step chosen during a session, so they are there next time. The step belongs to
     * the machine when one is chosen, and to the program otherwise.
     */
    @Transactional
    public SessionView updateSlotSettings(UUID memberId, UUID sessionId, UUID slotId, SlotSettingsRequest request) {
        Member me = members.get(memberId);
        WorkoutSession session = owned(memberId, sessionId);
        ProgramSlot slot = slotOf(session, slotId);
        if (request.restSeconds() != null) {
            slot.setRestSeconds(request.restSeconds());
        }
        if (request.weightStepKg() != null) {
            String exerciseId = swaps.findBySessionIdAndSlotId(sessionId, slotId).map(SessionSwap::getExerciseId)
                    .orElse(slot.getExerciseId());
            UUID machineId = machineFor(memberId, sessionId, exerciseId);
            if (machineId != null) {
                machines.get(me.getHousehold().getId(), machineId).setStepKg(request.weightStepKg());
            } else {
                slot.setWeightStepKg(request.weightStepKg());
            }
        }
        slot.getDay().getProgram().touch();
        return view(me, session);
    }

    /** Chooses the machine for an exercise in this session. Sets already logged keep the machine they were done on. */
    @Transactional
    public SessionView chooseMachine(UUID memberId, UUID sessionId, String exerciseId, UUID machineId) {
        Member me = members.get(memberId);
        WorkoutSession session = owned(memberId, sessionId);
        library.requireKnown(me.getHousehold().getId(), exerciseId);
        if (machineId != null
                && !machines.get(me.getHousehold().getId(), machineId).getExerciseId().equals(exerciseId)) {
            throw new BadRequestException("That machine is for another exercise");
        }
        sessionMachines.findBySessionIdAndExerciseId(sessionId, exerciseId).ifPresentOrElse(
                m -> m.setMachineId(machineId),
                () -> sessionMachines.save(new SessionMachine(sessionId, exerciseId, machineId)));
        return view(me, session);
    }

    private void check(Member me, String exerciseId, SetDetails details) {
        UUID household = me.getHousehold().getId();
        library.requireKnown(household, exerciseId);
        details.check(library.get(household, exerciseId).equipment() == Equipment.BODYWEIGHT);
    }

    /** The machine in use for an exercise: the one chosen or used in this session, else the one used last. Null if unknown. */
    private UUID machineFor(UUID memberId, UUID sessionId, String exerciseId) {
        Optional<SessionMachine> chosen = sessionMachines.findBySessionIdAndExerciseId(sessionId, exerciseId);
        if (chosen.isPresent()) {
            return chosen.get().getMachineId();
        }
        // A past session keeps its own machine, whatever was used since.
        List<SetLog> here = sets.findBySessionIdAndExerciseIdOrderBySetNumber(sessionId, exerciseId);
        if (!here.isEmpty()) {
            return here.getLast().getMachineId();
        }
        return sets.newestSets(memberId, exerciseId, PageRequest.of(0, 1)).stream()
                .map(SetLog::getMachineId).filter(Objects::nonNull).findFirst().orElse(null);
    }

    // ---- Reading ----

    @Transactional(readOnly = true)
    public SessionView get(UUID memberId, UUID sessionId) {
        return view(members.get(memberId), owned(memberId, sessionId));
    }

    @Transactional(readOnly = true)
    public Optional<WorkoutSession> open(UUID memberId) {
        return sessions.findFirstByMemberIdAndFinishedAtIsNullOrderByStartedAtDesc(memberId);
    }

    @Transactional(readOnly = true)
    public List<SessionSummary> list(UUID memberId, LocalDate from, LocalDate to) {
        if (to.isBefore(from) || from.plusDays(400).isBefore(to)) {
            throw new BadRequestException("Date range must be in order and at most a year");
        }
        return sessions.findByMemberIdAndDateBetweenOrderByDateDescStartedAtDesc(memberId, from, to).stream()
                .map(this::summary)
                .toList();
    }

    public SessionSummary summary(WorkoutSession s) {
        int count = (int) sets.findBySessionIdOrderByLoggedAt(s.getId()).stream().filter(SetLog::isWorking).count();
        return new SessionSummary(s.getId(), s.getDate(), s.getDayName(), s.getTimeSlot(), s.isFinished(), count,
                s.getMobilityStatus(), s.isCardioPlanned(), s.getCardioStatus(), s.getTogetherId() != null);
    }

    /** This member's history for one exercise, newest first, with an estimated one-rep max per session. */
    @Transactional(readOnly = true)
    public List<HistoryEntry> history(UUID memberId, String exerciseId) {
        Member me = members.get(memberId);
        library.get(me.getHousehold().getId(), exerciseId);
        List<HistoryEntry> history = new ArrayList<>();
        for (WorkoutSession s : sets.sessionsWithExercise(memberId, exerciseId, PageRequest.of(0, MAX_HISTORY))) {
            Map<UUID, List<SetLog>> byMachine = new LinkedHashMap<>();
            sets.findBySessionIdAndExerciseIdOrderBySetNumber(s.getId(), exerciseId)
                    .forEach(l -> byMachine.computeIfAbsent(l.getMachineId(), k -> new ArrayList<>()).add(l));
            byMachine.forEach((machineId, logs) -> {
                BigDecimal best = logs.stream().filter(l -> l.isWorking() && l.getHoldSeconds() == null)
                        .map(l -> estimatedOneRepMax(l.getWeightKg(), l.getReps()))
                        .max(BigDecimal::compareTo).orElse(BigDecimal.ZERO);
                String name = machineId == null ? null : machines.get(me.getHousehold().getId(), machineId).getBrand();
                history.add(new HistoryEntry(s.getDate(), s.getDayName(), machineId, name,
                        logs.stream().map(SessionService::setView).toList(), best));
            });
        }
        return history;
    }

    /** Epley estimate, the usual formula for sets of up to about 10 reps. */
    public static BigDecimal estimatedOneRepMax(BigDecimal weightKg, int reps) {
        if (reps <= 0) {
            return BigDecimal.ZERO;
        }
        if (reps == 1) {
            return weightKg.setScale(1, RoundingMode.HALF_UP);
        }
        return weightKg.multiply(BigDecimal.ONE.add(BigDecimal.valueOf(reps).divide(BigDecimal.valueOf(30), 4,
                RoundingMode.HALF_UP))).setScale(1, RoundingMode.HALF_UP);
    }

    /**
     * The working sets of the last finished session in which this member did the exercise on this machine (null when
     * no machine is noted).
     */
    private Optional<LastTime> lastTime(UUID memberId, String exerciseId, String exerciseName, UUID machineId,
                                        UUID excludeSession) {
        UUID machine = Objects.requireNonNullElse(machineId, SetLogRepository.NO_MACHINE);
        return sets.sessionsOnMachine(memberId, exerciseId, machine, SetLogRepository.NO_MACHINE, PageRequest.of(0, 2))
                .stream()
                .filter(s -> !s.getId().equals(excludeSession))
                .findFirst()
                .map(s -> new LastTime(s.getDate(), exerciseName,
                        sets.findBySessionIdAndExerciseIdOrderBySetNumber(s.getId(), exerciseId).stream()
                                .filter(l -> l.isWorking() && Objects.equals(l.getMachineId(), machineId))
                                .map(SessionService::setView).toList()));
    }

    /**
     * This exercise next to an earlier session on the same machine, done the same way (both arms or one). The newest
     * one in similar conditions comes first, if it isn't too old, and otherwise the newest one of all. Null without a
     * set done today or without an earlier session.
     */
    private ComparisonView comparison(Member me, WorkoutSession session, Exercise e, UUID machineId,
                                      List<SetView> todaySets, List<SetLog> logged) {
        List<SetView> working = todaySets.stream()
                .filter(s -> s.type() != SetType.WARM_UP && Objects.equals(s.machineId(), machineId)).toList();
        if (working.isEmpty()) {
            return null;
        }
        Sides sides = working.getFirst().sides();
        Map<UUID, Instant> times = new HashMap<>();
        logged.forEach(l -> times.put(l.getId(), l.getLoggedAt()));
        List<Done> now = working.stream().filter(s -> s.sides() == sides).map(s -> new Done(s, times.get(s.id()))).toList();

        ZoneId zone = zone(me);
        Conditions today = Conditions.of(session, zone);
        UUID machine = Objects.requireNonNullElse(machineId, SetLogRepository.NO_MACHINE);
        WorkoutSession newest = null;
        List<Done> newestSets = null;
        for (WorkoutSession s : sets.sessionsOnMachine(me.getId(), e.id(), machine, SetLogRepository.NO_MACHINE,
                PageRequest.of(0, MAX_HISTORY))) {
            if (s.getId().equals(session.getId()) || s.getFinishedAt().isAfter(session.getStartedAt())) {
                continue;
            }
            if (newest != null && s.getDate().isBefore(session.getDate().minusDays(COMPARABLE_DAYS))) {
                break;
            }
            boolean similar = today.similarTo(Conditions.of(s, zone));
            if (newest != null && !similar) {
                continue;
            }
            List<Done> then = sets.findBySessionIdAndExerciseIdOrderBySetNumber(s.getId(), e.id()).stream()
                    .filter(l -> l.isWorking() && l.getSides() == sides && Objects.equals(l.getMachineId(), machineId))
                    .map(l -> new Done(setView(l), l.getLoggedAt())).toList();
            if (then.isEmpty()) {
                continue;
            }
            if (similar) {
                return comparisonView(s, zone, true, e, then, now);
            }
            newest = s;
            newestSets = then;
        }
        return newest == null ? null : comparisonView(newest, zone, false, e, newestSets, now);
    }

    private static ComparisonView comparisonView(WorkoutSession s, ZoneId zone, boolean similar, Exercise e,
                                                 List<Done> then, List<Done> now) {
        Comparison.Result r = Comparison.compare(then, now, e.equipment() != Equipment.BODYWEIGHT, e.assisted());
        return new ComparisonView(s.getDate(), Conditions.of(s, zone).part(), s.getLastMeal(), similar, r.verdict(),
                r.headline(), r.detail(), r.metrics());
    }

    /** The last session on another machine, shown as a guide when this one has no history yet. */
    private ElsewhereView elsewhere(Member me, String exerciseId, UUID excludeSession) {
        List<SetLog> newest = sets.newestSets(me.getId(), exerciseId, PageRequest.of(0, 30)).stream()
                .filter(l -> l.isWorking() && !l.getSessionId().equals(excludeSession)).toList();
        if (newest.isEmpty()) {
            return null;
        }
        SetLog last = newest.getFirst();
        List<SetView> same = newest.stream()
                .filter(l -> l.getSessionId().equals(last.getSessionId())
                        && Objects.equals(l.getMachineId(), last.getMachineId()))
                .sorted(Comparator.comparing(SetLog::getSetNumber)).map(SessionService::setView).toList();
        String name = last.getMachineId() == null ? null
                : machines.get(me.getHousehold().getId(), last.getMachineId()).getBrand();
        return new ElsewhereView(sessions.findById(last.getSessionId()).orElseThrow().getDate(), name, same);
    }

    private static DoubleProgression.Target target(Exercise e, int sets, int min, int max, BigDecimal step,
                                                   Optional<LastTime> last) {
        List<LoggedSet> done = progressionSets(e, last);
        if (e.assisted() && !done.isEmpty()) {
            return DoubleProgression.nextAssisted(sets, min, max, step, done);
        }
        return e.timed() ? DoubleProgression.nextHold(sets, min, max, step, done)
                : DoubleProgression.next(sets, min, max, step, done);
    }

    /** The target that follows from a finished session. Null when the exercise was done again since on this machine. */
    private DoubleProgression.Target nextTarget(Member me, WorkoutSession session, Exercise e, UUID machineId,
                                                List<SetView> done, int count, int min, int max, BigDecimal step) {
        List<SetView> here = done.stream()
                .filter(s -> s.type() != SetType.WARM_UP && Objects.equals(s.machineId(), machineId)).toList();
        if (!session.isFinished() || here.isEmpty()) {
            return null;
        }
        boolean newest = sets.sessionsOnMachine(me.getId(), e.id(),
                        Objects.requireNonNullElse(machineId, SetLogRepository.NO_MACHINE), SetLogRepository.NO_MACHINE,
                        PageRequest.of(0, 1)).stream().anyMatch(s -> s.getId().equals(session.getId()));
        return newest ? target(e, count, min, max, step, Optional.of(new LastTime(session.getDate(), e.name(), here))) : null;
    }

    private UUID newBest(Member me, WorkoutSession session, Exercise e, List<SetView> done) {
        return !session.isFinished() || done.isEmpty() ? null : SessionTotals.newBest(e, done,
                sets.setsBefore(me.getId(), e.id(), session.getFinishedAt()).stream().map(SessionService::setView).toList());
    }

    /** What double progression builds on: reps, or seconds for exercises that are timed. */
    private static List<LoggedSet> progressionSets(Exercise e, Optional<LastTime> last) {
        return last.map(l -> l.sets().stream()
                        .filter(s -> e.timed() || s.holdSeconds() == null)
                        .map(s -> new LoggedSet(s.weightKg(),
                                e.timed() && s.holdSeconds() != null ? s.holdSeconds() : weakerSide(s)))
                        .toList())
                .orElse(List.of());
    }

    /** When the sides differ, the weaker one decides when to go heavier. */
    private static int weakerSide(SetView s) {
        return s.otherSideReps() == null ? s.reps() : Math.min(s.reps(), s.otherSideReps());
    }

    // ---- Building the view ----

    private SessionView view(Member me, WorkoutSession session) {
        UUID household = me.getHousehold().getId();
        Map<String, Exercise> cache = new LinkedHashMap<>();
        java.util.function.Function<String, Exercise> exercise =
                id -> cache.computeIfAbsent(id, k -> library.find(household, k).orElse(null));

        List<SetLog> logged = sets.findBySessionIdOrderByLoggedAt(session.getId());
        Map<UUID, String> swapped = new LinkedHashMap<>();
        swaps.findBySessionId(session.getId()).forEach(s -> swapped.put(s.getSlotId(), s.getExerciseId()));

        List<SessionExercise> exercises = new ArrayList<>();
        Optional<ProgramDay> day = dayOf(session);
        for (ProgramSlot slot : day.map(ProgramDay::getSlots).orElse(List.of())) {
            Exercise planned = exercise.apply(slot.getExerciseId());
            // The program may have changed since a finished session, so what was logged decides.
            String doneId = logged.stream().filter(l -> session.isFinished() && slot.getId().equals(l.getSlotId()))
                    .map(SetLog::getExerciseId).reduce((a, b) -> b)
                    .orElse(swapped.getOrDefault(slot.getId(), slot.getExerciseId()));
            Exercise done = exercise.apply(doneId);
            if (done == null) {
                continue;
            }
            List<SetView> slotSets = logged.stream()
                    .filter(l -> slot.getId().equals(l.getSlotId()))
                    .filter(l -> !session.isFinished() || l.getExerciseId().equals(doneId))
                    .map(SessionService::setView).toList();
            UUID machineId = machineFor(me.getId(), session.getId(), done.id());
            Machine machine = machineId == null ? null : machines.get(household, machineId);
            Optional<LastTime> last = lastTime(me.getId(), done.id(), done.name(), machineId, session.getId());
            LastTime slotLast = last.isPresent() ? null : slotLastTime(me.getId(), slot.getId(), session.getId(), exercise);
            BigDecimal step = machine != null && machine.getStepKg() != null ? machine.getStepKg()
                    : slot.getWeightStepKg() != null ? slot.getWeightStepKg() : done.equipment().defaultStepKg();
            DoubleProgression.Target target = target(done, slot.getSets(), slot.getRepMin(), slot.getRepMax(), step, last);
            exercises.add(new SessionExercise(slot.getId(), done, planned, !doneId.equals(slot.getExerciseId()),
                    slot.getSets(), slot.getRepMin(), slot.getRepMax(), slot.getRestSeconds(), step, target,
                    last.orElse(null), slotLast, slotSets, done.timed(),
                    machine == null ? null : machines.view(me.getId(), machine),
                    last.isPresent() ? null : elsewhere(me, done.id(), session.getId()),
                    comparison(me, session, done, machineId, slotSets, logged),
                    nextTarget(me, session, done, machineId, slotSets, slot.getSets(), slot.getRepMin(), slot.getRepMax(), step),
                    newBest(me, session, done, slotSets)));
        }
        // Exercises added on the spot, and those that have left the program since.
        Set<UUID> shown = exercises.stream().flatMap(e -> e.logged().stream()).map(SetView::id)
                .collect(Collectors.toSet());
        Map<String, List<SetView>> extras = new LinkedHashMap<>();
        logged.stream().filter(l -> !shown.contains(l.getId()))
                .forEach(l -> extras.computeIfAbsent(l.getExerciseId(), k -> new ArrayList<>()).add(setView(l)));
        extras.forEach((id, list) -> {
            Exercise e = exercise.apply(id);
            if (e != null) {
                UUID machineId = machineFor(me.getId(), session.getId(), id);
                Machine machine = machineId == null ? null : machines.get(household, machineId);
                BigDecimal step = machine != null && machine.getStepKg() != null ? machine.getStepKg()
                        : e.equipment().defaultStepKg();
                Optional<LastTime> last = lastTime(me.getId(), id, e.name(), machineId, session.getId());
                int min = e.timed() ? 20 : 8;
                int max = e.timed() ? 60 : 12;
                DoubleProgression.Target target = target(e, 3, min, max, step, last);
                exercises.add(new SessionExercise(null, e, null, false, 3, min, max, null,
                        step, target, last.orElse(null), null, list, e.timed(),
                        machine == null ? null : machines.view(me.getId(), machine),
                        last.isPresent() ? null : elsewhere(me, id, session.getId()),
                        comparison(me, session, e, machineId, list, logged),
                        nextTarget(me, session, e, machineId, list, 3, min, max, step), newBest(me, session, e, list)));
            }
        });

        TogetherView together = null;
        if (session.getTogetherId() != null) {
            List<String> partners = new ArrayList<>();
            for (WorkoutSession other : sessions.findByTogetherId(session.getTogetherId())) {
                if (!other.getId().equals(session.getId())) {
                    partners.add(members.get(other.getMemberId()).getDisplayName());
                }
            }
            together = new TogetherView(session.getTogetherId(), partners);
        }

        Area area = areaOf(me, session);
        return new SessionView(session.getId(), session.getDate(), session.getDayName(), session.getProgramDayId(),
                session.getTimeSlot(), Conditions.of(session, zone(me)).part(), session.getLastMeal(),
                session.isFinished(), session.getStartedAt(), session.getFinishedAt(),
                session.getLeadWith(), together, area,
                new RoutineBlock(routinePlan(session, area, Phase.BEFORE), session.getMobilityStatus()),
                new RoutineBlock(routinePlan(session, area, Phase.AFTER), session.getStretchingStatus()),
                new CardioBlock(session.isCardioPlanned(), CardioPlanner.cardio(), session.getCardioStatus()),
                exercises, session.isFinished() ? Math.round(exercises.stream()
                        .mapToDouble(e -> SessionTotals.weightMoved(e.exercise(), e.logged())).sum()) : 0);
    }

    /** The area picked for this session, or the one its exercises train. Together, both workouts count. */
    private Area areaOf(Member me, WorkoutSession session) {
        if (session.getRoutineArea() != null) {
            return session.getRoutineArea();
        }
        List<WorkoutSession> group = session.getTogetherId() == null
                ? List.of(session)
                : sessions.findByTogetherId(session.getTogetherId());
        List<Muscle> trained = new ArrayList<>();
        for (WorkoutSession s : group) {
            Map<UUID, String> swapped = new LinkedHashMap<>();
            swaps.findBySessionId(s.getId()).forEach(w -> swapped.put(w.getSlotId(), w.getExerciseId()));
            List<String> ids = new ArrayList<>();
            dayOf(s).ifPresent(d -> d.getSlots()
                    .forEach(slot -> ids.add(swapped.getOrDefault(slot.getId(), slot.getExerciseId()))));
            sets.findBySessionIdOrderByLoggedAt(s.getId()).stream().filter(l -> l.getSlotId() == null)
                    .map(SetLog::getExerciseId).distinct().forEach(ids::add);
            ids.forEach(id -> library.find(me.getHousehold().getId(), id).map(Exercise::primaryMuscle).ifPresent(trained::add));
        }
        return Area.of(trained);
    }

    private RoutinePlan routinePlan(WorkoutSession session, Area area, Phase phase) {
        RoutineView routine = routines.get(session.getMemberId(), area, phase);
        BlockStatus status = phase == Phase.BEFORE ? session.getMobilityStatus() : session.getStretchingStatus();
        List<PlannedDrill> drills = new ArrayList<>();
        for (Drill d : routine.drills()) {
            boolean inShort = drills.size() < phase.shortCount();
            // Sessions from before drills could be ticked only know that the whole block was done.
            boolean done = status == BlockStatus.DONE || session.getDrillsDone().contains(d.id());
            drills.add(new PlannedDrill(d.id(), d.name(), d.cue(), d.steps(), d.feel(), d.reps(), d.seconds(),
                    d.perSide(), d.totalSeconds(), inShort, done));
        }
        return new RoutinePlan(drills, drills.stream().mapToInt(PlannedDrill::seconds).sum(),
                drills.stream().filter(PlannedDrill::inMinimum).mapToInt(PlannedDrill::seconds).sum(), routine.custom());
    }

    private LastTime slotLastTime(UUID memberId, UUID slotId, UUID excludeSession,
                                  java.util.function.Function<String, Exercise> exercise) {
        return sets.sessionsWithSlot(memberId, slotId, PageRequest.of(0, 2)).stream()
                .filter(s -> !s.getId().equals(excludeSession))
                .findFirst()
                .map(s -> {
                    List<SetLog> logs = sets.findBySessionIdAndSlotIdOrderBySetNumber(s.getId(), slotId);
                    Exercise e = logs.isEmpty() ? null : exercise.apply(logs.get(0).getExerciseId());
                    return new LastTime(s.getDate(), e == null ? "" : e.name(),
                            logs.stream().map(SessionService::setView).toList());
                })
                .orElse(null);
    }

    private Optional<ProgramDay> dayOf(WorkoutSession session) {
        if (session.getProgramDayId() == null) {
            return Optional.empty();
        }
        return programs.findDay(session.getProgramDayId());
    }

    private ProgramSlot slotOf(WorkoutSession session, UUID slotId) {
        return dayOf(session)
                .flatMap(d -> d.getSlots().stream().filter(s -> s.getId().equals(slotId)).findFirst())
                .orElseThrow(() -> new BadRequestException("That exercise is not part of this session's day"));
    }

    private WorkoutSession owned(UUID memberId, UUID sessionId) {
        return sessions.findById(sessionId)
                .filter(s -> s.getMemberId().equals(memberId))
                .orElseThrow(() -> new NotFoundException("Session not found"));
    }

    private SetLog ownedSet(UUID sessionId, UUID setId) {
        return sets.findById(setId)
                .filter(l -> l.getSessionId().equals(sessionId))
                .orElseThrow(() -> new NotFoundException("Set not found"));
    }

    private static SetView setView(SetLog l) {
        return new SetView(l.getId(), l.getSetNumber(), l.getWeightKg().stripTrailingZeros(), l.getReps(), l.getRir(),
                l.getRestSeconds(), l.isRestEstimated(), l.getType(), l.getSides(), l.getMachineId(),
                l.getAddonKg().stripTrailingZeros(), l.getOtherSideReps(), l.getPauseSeconds(), l.getHoldSeconds(),
                List.copyOf(l.getDrops()));
    }

    private static ZoneId zone(Member me) {
        try {
            return ZoneId.of(me.getTimezone());
        } catch (RuntimeException e) {
            return ZoneId.systemDefault();
        }
    }

    /** The person's usual slot, or a guess from the clock. */
    public TimeSlot defaultSlot(Member me) {
        if (me.getDefaultTimeSlot() != null) {
            return me.getDefaultTimeSlot();
        }
        return LocalTime.now(zone(me)).isBefore(LocalTime.of(14, 0)) ? TimeSlot.AFTER_BREAKFAST : TimeSlot.EVENING;
    }

    /** Used by the program screen to say which day comes next in the rotation. */
    public Optional<ProgramDay> nextDay(UUID memberId, Program program) {
        if (program.getDays().isEmpty()) {
            return Optional.empty();
        }
        for (WorkoutSession s : sessions.findByMemberIdAndFinishedAtIsNotNullOrderByDateDescFinishedAtDesc(memberId)) {
            if (s.getProgramDayId() == null) {
                continue;
            }
            Optional<ProgramDay> last = program.day(s.getProgramDayId());
            if (last.isPresent()) {
                int next = (program.getDays().indexOf(last.get()) + 1) % program.getDays().size();
                return Optional.of(program.getDays().get(next));
            }
        }
        return Optional.of(program.getDays().get(0));
    }

    public List<WorkoutSession> finishedNewestFirst(UUID memberId) {
        return sessions.findByMemberIdAndFinishedAtIsNotNullOrderByDateDescFinishedAtDesc(memberId);
    }
}
