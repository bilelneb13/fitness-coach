package app.fitnesscoach.progress;

import app.fitnesscoach.body.BodyDataService;
import app.fitnesscoach.body.BodyDataService.VisibleEntry;
import app.fitnesscoach.checkin.DailyCheckinRepository;
import app.fitnesscoach.member.Member;
import app.fitnesscoach.training.exercise.Exercise;
import app.fitnesscoach.training.exercise.ExerciseLibrary;
import app.fitnesscoach.training.program.ProgramService;
import app.fitnesscoach.training.program.ProgramSlot;
import app.fitnesscoach.training.session.DatedSet;
import app.fitnesscoach.training.session.SetLogRepository;
import app.fitnesscoach.training.session.Sides;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.UUID;
import java.util.function.Function;
import java.util.stream.Collectors;
import org.springframework.stereotype.Component;

/**
 * Loads one person's own data for progress and coaching. Body data is read through {@link BodyDataService} as
 * the owner, like every other read, so the privacy rules stay in one place.
 */
@Component
public class ProgressData {

    /** Extra days loaded before a range so the smoothed weight trend has settled by its first day. */
    static final int TREND_WARMUP_DAYS = 30;
    static final int MAX_LIFTS = 6;

    private final BodyDataService bodyData;
    private final DailyCheckinRepository checkins;
    private final SetLogRepository sets;
    private final ProgramService programs;
    private final ExerciseLibrary library;
    private final LiftReferenceRepository references;

    public ProgressData(BodyDataService bodyData, DailyCheckinRepository checkins, SetLogRepository sets,
                        ProgramService programs, ExerciseLibrary library, LiftReferenceRepository references) {
        this.bodyData = bodyData;
        this.checkins = checkins;
        this.sets = sets;
        this.programs = programs;
        this.library = library;
        this.references = references;
    }

    public record Body(List<DatedValue> weight, List<DatedValue> waist, List<DatedValue> hips) {
    }

    public Body body(Member me, LocalDate from, LocalDate to) {
        List<VisibleEntry> entries = bodyData.list(me.getId(), me.getId(), from.minusDays(TREND_WARMUP_DAYS), to)
                .entries();
        return new Body(values(entries, VisibleEntry::weightKg), values(entries, VisibleEntry::waistCm),
                values(entries, VisibleEntry::hipsCm));
    }

    private static List<DatedValue> values(List<VisibleEntry> entries, Function<VisibleEntry, BigDecimal> field) {
        return entries.stream().filter(e -> field.apply(e) != null)
                .map(e -> new DatedValue(e.date(), field.apply(e).doubleValue())).toList();
    }

    public List<SleepSummary.Night> nights(Member me, LocalDate from, LocalDate to) {
        return checkins.findByMemberIdAndDateBetweenOrderByDateDesc(me.getId(), from, to).stream()
                .map(c -> new SleepSummary.Night(c.getDate(), c.getSleepHours(), c.getSleepQuality())).toList();
    }

    public List<DatedSet> sets(Member me, LocalDate from, LocalDate to) {
        return sets.datedSets(me.getId(), from, to);
    }

    public static List<StrengthTrend.LiftSet> liftSets(List<DatedSet> sets) {
        return sets.stream().map(s -> new StrengthTrend.LiftSet(s.date(), s.sessionId(), s.exerciseId(), variant(s),
                s.weightKg(), s.reps())).toList();
    }

    private static String variant(DatedSet s) {
        return (s.machineId() == null ? "" : s.machineId()) + (s.sides() == Sides.BOTH ? "" : "/one-side");
    }

    public static List<SlotInsight.Session> sessions(List<DatedSet> sets) {
        Map<UUID, SlotInsight.Session> out = new HashMap<>();
        sets.forEach(s -> out.putIfAbsent(s.sessionId(), new SlotInsight.Session(s.sessionId(), s.date(), s.slot())));
        return new ArrayList<>(out.values());
    }

    public Map<String, BigDecimal> references(Member me) {
        return references.findByMemberId(me.getId()).stream()
                .collect(Collectors.toMap(LiftReference::getExerciseId, LiftReference::getE1rmKg));
    }

    /**
     * The lifts to chart: compound lifts of the active program, plus any lift with a reference. Without a
     * program, the compound lifts logged most often.
     */
    public List<Exercise> mainLifts(Member me, List<DatedSet> logged, Set<String> withReference) {
        UUID household = me.getHousehold().getId();
        Map<String, Exercise> known = library.all(household).stream()
                .collect(Collectors.toMap(Exercise::id, e -> e, (a, b) -> a));
        Set<String> ids = new LinkedHashSet<>();
        programs.activeProgram(me.getId()).ifPresent(p -> p.getDays().forEach(d -> d.getSlots().stream()
                .map(ProgramSlot::getExerciseId).filter(id -> known.containsKey(id) && known.get(id).compound())
                .forEach(ids::add)));
        if (ids.isEmpty()) {
            Map<String, Set<UUID>> sessionsPerLift = new HashMap<>();
            logged.forEach(s -> sessionsPerLift.computeIfAbsent(s.exerciseId(), k -> new HashSet<>()).add(s.sessionId()));
            sessionsPerLift.entrySet().stream()
                    .filter(e -> known.containsKey(e.getKey()) && known.get(e.getKey()).compound())
                    .filter(e -> e.getValue().size() >= 2)
                    .sorted(Comparator.comparing((Map.Entry<String, Set<UUID>> e) -> e.getValue().size()).reversed())
                    .map(Map.Entry::getKey).forEach(ids::add);
        }
        List<String> chosen = new ArrayList<>(ids.stream().limit(MAX_LIFTS).toList());
        withReference.stream().filter(id -> !chosen.contains(id)).forEach(chosen::add);
        return chosen.stream().map(known::get).filter(Objects::nonNull).toList();
    }
}
