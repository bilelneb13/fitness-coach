package app.fitnesscoach.progress;

import app.fitnesscoach.common.BadRequestException;
import app.fitnesscoach.common.NotFoundException;
import app.fitnesscoach.food.rules.FoodProfile;
import app.fitnesscoach.food.rules.FoodProfileRepository;
import app.fitnesscoach.member.Member;
import app.fitnesscoach.member.MemberRepository;
import app.fitnesscoach.training.exercise.Exercise;
import app.fitnesscoach.training.exercise.ExerciseLibrary;
import app.fitnesscoach.training.session.DatedSet;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.temporal.ChronoUnit;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** Your own progress: weight trend, waist and hips, strength per main lift, sleep, and your best training slot. */
@Service
public class ProgressService {

    public static final int DEFAULT_DAYS = 90;
    private static final int MIN_DAYS = 14;
    private static final int MAX_DAYS = 366;

    private final MemberRepository members;
    private final ProgressData data;
    private final FoodProfileRepository foodProfiles;
    private final LiftReferenceRepository references;
    private final ExerciseLibrary library;

    public ProgressService(MemberRepository members, ProgressData data, FoodProfileRepository foodProfiles,
                           LiftReferenceRepository references, ExerciseLibrary library) {
        this.members = members;
        this.data = data;
        this.foodProfiles = foodProfiles;
        this.references = references;
        this.library = library;
    }

    public record WeightSection(List<WeightTrend.Point> points, BigDecimal latestTrendKg, BigDecimal weeklyChangeKg,
                                BigDecimal weeklyChangePct, int weighInsLast14Days, GoalPace.Band band) {
    }

    public record MeasurementSection(List<DatedValue> points, BigDecimal latestCm, BigDecimal change4wCm) {
    }

    public record LiftView(String exerciseId, String name, List<StrengthTrend.Point> points, BigDecimal bestKg,
                           BigDecimal recentBestKg, BigDecimal change4wPct, StrengthTrend.Direction direction,
                           BigDecimal referenceKg, boolean backToReference) {
    }

    public record ProgressView(LocalDate from, LocalDate to, String goal, LocalDate goalStartedOn, long weeksOnGoal,
                               WeightSection weight, MeasurementSection waist, MeasurementSection hips,
                               List<LiftView> lifts, SleepSummary.Result sleep, SlotInsight.Result slots) {
    }

    @Transactional(readOnly = true)
    public ProgressView view(UUID memberId, int days) {
        if (days < MIN_DAYS || days > MAX_DAYS) {
            throw new BadRequestException("Pick between 14 and 366 days");
        }
        Member me = member(memberId);
        LocalDate today = me.localToday();
        LocalDate from = today.minusDays(days - 1L);

        ProgressData.Body body = data.body(me, from, today);
        WeightTrend.Result weight = WeightTrend.compute(body.weight(), today);
        FoodProfile food = foodProfiles.findById(me.getId()).orElse(new FoodProfile(me.getId()));
        WeightSection weightSection = new WeightSection(
                weight.points().stream().filter(p -> !p.date().isBefore(from)).toList(),
                weight.latestTrendKg(), weight.weeklyChangeKg(), weight.weeklyChangePct(), weight.weighInsInWindow(),
                GoalPace.band(me.getGoal(), food.getGoalPacePct()));

        List<DatedSet> sets = data.sets(me, from, today);
        Map<String, BigDecimal> refs = data.references(me);
        List<StrengthTrend.LiftSet> liftSets = ProgressData.liftSets(sets);
        List<LiftView> lifts = data.mainLifts(me, sets, refs.keySet()).stream()
                .map(e -> liftView(e, StrengthTrend.compute(e.id(), liftSets, today, refs.get(e.id()))))
                .toList();

        return new ProgressView(from, today, me.getGoal().name(), me.getGoalStartedOn(), weeksOnGoal(me, today),
                weightSection, measurement(body.waist(), from, today), measurement(body.hips(), from, today), lifts,
                SleepSummary.compute(data.nights(me, from, today), today),
                SlotInsight.compute(ProgressData.sessions(sets), liftSets));
    }

    /** Set or clear your best before a break for one lift (estimated one-rep max in kg). */
    @Transactional
    public void setReference(UUID memberId, String exerciseId, BigDecimal e1rmKg) {
        Member me = member(memberId);
        library.get(me.getHousehold().getId(), exerciseId);
        var existing = references.findByMemberIdAndExerciseId(me.getId(), exerciseId);
        if (e1rmKg == null) {
            existing.ifPresent(references::delete);
            return;
        }
        existing.ifPresentOrElse(r -> r.setE1rmKg(e1rmKg),
                () -> references.save(new LiftReference(me.getId(), exerciseId, e1rmKg)));
    }

    public static long weeksOnGoal(Member me, LocalDate today) {
        return Math.max(0, ChronoUnit.WEEKS.between(me.getGoalStartedOn(), today));
    }

    private static MeasurementSection measurement(List<DatedValue> values, LocalDate from, LocalDate today) {
        MeasurementTrend.Result r = MeasurementTrend.compute(values, today);
        return new MeasurementSection(r.points().stream().filter(p -> !p.date().isBefore(from)).toList(), r.latestCm(),
                r.change4wCm());
    }

    private static LiftView liftView(Exercise e, StrengthTrend.Lift l) {
        return new LiftView(e.id(), e.name(), l.points(), l.bestKg(), l.recentBestKg(), l.change4wPct(), l.direction(),
                l.referenceKg(), l.backToReference());
    }

    private Member member(UUID id) {
        return members.findById(id).orElseThrow(() -> new NotFoundException("Member not found"));
    }
}
