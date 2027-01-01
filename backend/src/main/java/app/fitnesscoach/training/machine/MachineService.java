package app.fitnesscoach.training.machine;

import app.fitnesscoach.common.NotFoundException;
import app.fitnesscoach.member.Member;
import app.fitnesscoach.training.TrainingMembers;
import app.fitnesscoach.training.exercise.ExerciseLibrary;
import app.fitnesscoach.training.session.SetLog;
import app.fitnesscoach.training.session.SetLogRepository;
import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.Comparator;
import java.util.List;
import java.util.UUID;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** The machines a household trains on. Everyone in it can add and edit them; sets and seat notes stay personal. */
@Service
public class MachineService {

    public record MachineRequest(
            @NotBlank @Size(max = 40) String brand,
            @NotNull Loading loading,
            @DecimalMin("0.25") @DecimalMax("50") BigDecimal stepKg,
            @Size(max = 6) List<@NotNull @DecimalMin("0.1") @DecimalMax("50") BigDecimal> addonsKg,
            @Size(max = 80) String seatNote) {
    }

    /** A machine as one person sees it, with their seat note. */
    public record MachineView(UUID id, String exerciseId, String brand, Loading loading, BigDecimal stepKg,
                              List<BigDecimal> addonsKg, String seatNote) {
    }

    /** The heaviest set this person logged on a machine; null fields when they never used it. */
    public record MachineChoice(MachineView machine, BigDecimal bestKg, Integer bestReps, Instant lastUsed) {
    }

    private final MachineRepository machines;
    private final MachineSeatRepository seats;
    private final SetLogRepository sets;
    private final ExerciseLibrary library;
    private final TrainingMembers members;

    public MachineService(MachineRepository machines, MachineSeatRepository seats, SetLogRepository sets,
                          ExerciseLibrary library, TrainingMembers members) {
        this.machines = machines;
        this.seats = seats;
        this.sets = sets;
        this.library = library;
        this.members = members;
    }

    /** The machines known for an exercise, the one used last first. */
    @Transactional(readOnly = true)
    public List<MachineChoice> forExercise(UUID memberId, String exerciseId) {
        Member me = members.get(memberId);
        library.get(household(me), exerciseId);
        return machines.findByHouseholdIdAndExerciseIdOrderByCreatedAt(household(me), exerciseId).stream()
                .map(m -> choice(me, m))
                .sorted(Comparator.comparing(MachineChoice::lastUsed, Comparator.nullsFirst(Comparator.naturalOrder()))
                        .reversed())
                .toList();
    }

    @Transactional
    public MachineView create(UUID memberId, String exerciseId, MachineRequest request) {
        Member me = members.get(memberId);
        library.get(household(me), exerciseId);
        return save(me, new Machine(household(me), exerciseId), request);
    }

    @Transactional
    public MachineView update(UUID memberId, UUID machineId, MachineRequest request) {
        Member me = members.get(memberId);
        return save(me, get(household(me), machineId), request);
    }

    public Machine get(UUID householdId, UUID machineId) {
        return machines.findById(machineId)
                .filter(m -> m.getHouseholdId().equals(householdId))
                .orElseThrow(() -> new NotFoundException("Machine not found"));
    }

    public MachineView view(UUID memberId, Machine m) {
        String note = seats.findByMachineIdAndMemberId(m.getId(), memberId).map(MachineSeat::getNote).orElse(null);
        return new MachineView(m.getId(), m.getExerciseId(), m.getBrand(), m.getLoading(), plain(m.getStepKg()),
                m.getAddonsKg().stream().map(MachineService::plain).toList(), note);
    }

    private MachineView save(Member me, Machine machine, MachineRequest r) {
        List<BigDecimal> addons = r.addonsKg() == null ? List.of()
                : r.addonsKg().stream().map(BigDecimal::stripTrailingZeros).distinct().sorted().toList();
        machine.describe(r.brand().trim(), r.loading(), r.stepKg(), addons);
        machines.save(machine);

        String note = r.seatNote() == null ? "" : r.seatNote().trim();
        var seat = seats.findByMachineIdAndMemberId(machine.getId(), me.getId());
        if (note.isEmpty()) {
            seat.ifPresent(seats::delete);
        } else {
            seat.ifPresentOrElse(s -> s.setNote(note),
                    () -> seats.save(new MachineSeat(machine.getId(), me.getId(), note)));
        }
        return view(me.getId(), machine);
    }

    private MachineChoice choice(Member me, Machine m) {
        List<SetLog> logs = sets.workingSetsOnMachine(me.getId(), m.getId());
        SetLog best = logs.stream().max(Comparator.comparing(SetLog::getWeightKg).thenComparing(SetLog::getReps))
                .orElse(null);
        Instant last = logs.stream().map(SetLog::getLoggedAt).max(Comparator.naturalOrder()).orElse(null);
        return new MachineChoice(view(me.getId(), m), best == null ? null : plain(best.getWeightKg()),
                best == null ? null : best.getReps(), last);
    }

    private static UUID household(Member me) {
        return me.getHousehold().getId();
    }

    private static BigDecimal plain(BigDecimal d) {
        return d == null ? null : d.stripTrailingZeros();
    }
}
