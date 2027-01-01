package app.fitnesscoach.training;

import static org.assertj.core.api.Assertions.assertThat;

import app.fitnesscoach.training.session.Comparison;
import app.fitnesscoach.training.session.Comparison.Change;
import app.fitnesscoach.training.session.Comparison.Done;
import app.fitnesscoach.training.session.Comparison.Kind;
import app.fitnesscoach.training.session.Comparison.Metric;
import app.fitnesscoach.training.session.Comparison.Result;
import app.fitnesscoach.training.session.Comparison.Verdict;
import app.fitnesscoach.training.session.Conditions;
import app.fitnesscoach.training.session.DayPart;
import app.fitnesscoach.training.session.DoubleProgression;
import app.fitnesscoach.training.session.DoubleProgression.LoggedSet;
import app.fitnesscoach.training.session.Drop;
import app.fitnesscoach.training.session.LastMeal;
import app.fitnesscoach.training.session.SessionViews.SetView;
import app.fitnesscoach.training.session.SetType;
import app.fitnesscoach.training.session.Sides;
import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalTime;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.Test;

class ComparisonTest {

    private static final Instant START = Instant.parse("2026-12-29T07:00:00Z");

    private static SetView set(double kg, int reps, Integer left, Integer rest, Sides sides, Integer other,
                               Integer hold, List<Drop> drops) {
        return new SetView(UUID.randomUUID(), 1, BigDecimal.valueOf(kg), reps, left, rest, false,
                drops.isEmpty() ? SetType.NORMAL : SetType.DROP, sides, null, BigDecimal.ZERO, other, null, hold, drops);
    }

    /** Sets of the same weight, one every {@code gap} seconds. */
    private static List<Done> sets(double kg, int gap, Integer left, int... reps) {
        List<Done> out = new ArrayList<>();
        for (int i = 0; i < reps.length; i++) {
            out.add(new Done(set(kg, reps[i], left, i == 0 ? null : gap - 40, Sides.BOTH, null, null, List.of()),
                    START.plusSeconds((long) gap * i)));
        }
        return out;
    }

    private static Result compare(List<Done> before, List<Done> now) {
        return Comparison.compare(before, now, true, false);
    }

    private static Metric metric(Result r, Kind kind) {
        return r.metrics().stream().filter(m -> m.kind() == kind).findFirst().orElse(null);
    }

    @Test
    void oneMoreRepIsProgressEvenWithoutARecord() {
        Result r = compare(sets(30, 180, null, 10, 9, 9), sets(30, 180, null, 10, 10, 9));
        assertThat(r.verdict()).isEqualTo(Verdict.BETTER);
        assertThat(r.detail()).isEqualTo("You did 1 more rep in total.");
        assertThat(metric(r, Kind.STRENGTH).change()).isEqualTo(Change.SAME);
        assertThat(metric(r, Kind.TOTAL_WEIGHT).now()).isEqualByComparingTo("870");
    }

    @Test
    void theSameWorkInLessTimeIsProgress() {
        Result r = compare(sets(30, 210, null, 10, 9, 9), sets(30, 145, null, 10, 9, 9));
        assertThat(r.verdict()).isEqualTo(Verdict.BETTER);
        assertThat(r.detail()).contains("about 2 minutes less");
        assertThat(metric(r, Kind.AVERAGE_REST).change()).isNull();
        assertThat(metric(r, Kind.AVERAGE_REST).now()).isEqualByComparingTo("105");
    }

    @Test
    void lessWorkInLessTimeIsNot() {
        assertThat(compare(sets(30, 210, null, 10, 9, 9), sets(30, 145, null, 10, 9, 8)).verdict())
                .isEqualTo(Verdict.LOWER);
        assertThat(compare(sets(30, 210, null, 10, 9, 9), sets(30, 210, null, 10, 9)).headline())
                .isEqualTo("Fewer sets than last time");
    }

    @Test
    void sameWorkWithMoreRepsLeftIsEasier() {
        Result r = compare(sets(30, 180, 0, 10, 9), sets(30, 180, 1, 10, 9));
        assertThat(r.verdict()).isEqualTo(Verdict.BETTER);
        // Reps left noted in only one of the two sessions must not look like a gain.
        assertThat(compare(sets(30, 180, null, 10, 9), sets(30, 180, 3, 10, 9)).verdict()).isEqualTo(Verdict.SAME);
    }

    @Test
    void aHeavierSetCountsAndALighterOneWithMoreRepsIsMixed() {
        assertThat(compare(sets(30, 180, null, 10, 10), sets(34, 180, null, 9, 8)).verdict()).isEqualTo(Verdict.BETTER);
        assertThat(compare(sets(40, 180, null, 8, 8), sets(30, 180, null, 12, 12)).verdict()).isEqualTo(Verdict.MIXED);
        assertThat(compare(sets(40, 180, null, 8, 8), sets(35, 180, null, 8, 8)).verdict()).isEqualTo(Verdict.LOWER);
    }

    @Test
    void setsTypedInAfterwardsHaveNoTime() {
        assertThat(metric(compare(sets(30, 180, null, 10, 9), sets(30, 3, null, 10, 9)), Kind.TIME)).isNull();
    }

    @Test
    void oneSidedAndDropSetsCountAllTheirReps() {
        List<Done> before = List.of(new Done(set(20, 10, null, null, Sides.ONE_SIDE, null, null, List.of()), START));
        List<Done> now = List.of(new Done(set(20, 10, null, null, Sides.ONE_SIDE, 11, null, List.of()), START));
        Result r = compare(before, now);
        assertThat(metric(r, Kind.TOTAL_REPS).before()).isEqualByComparingTo("20");
        assertThat(metric(r, Kind.TOTAL_REPS).now()).isEqualByComparingTo("21");
        List<Done> drop = List.of(new Done(set(50, 8, null, null, Sides.BOTH, null, null,
                List.of(new Drop(BigDecimal.valueOf(40), BigDecimal.ZERO, 6))), START));
        assertThat(metric(compare(sets(50, 180, null, 8), drop), Kind.TOTAL_WEIGHT).now()).isEqualByComparingTo("640");
    }

    @Test
    void holdsBodyweightAndHelpHaveNoOneRepMax() {
        List<Done> short30 = List.of(new Done(set(0, 1, null, null, Sides.BOTH, null, 30, List.of()), START));
        List<Done> long40 = List.of(new Done(set(0, 1, null, null, Sides.BOTH, null, 40, List.of()), START));
        Result hold = Comparison.compare(short30, long40, false, false);
        assertThat(hold.detail()).isEqualTo("You did 10 more seconds in total.");
        assertThat(metric(hold, Kind.STRENGTH)).isNull();

        Result dips = Comparison.compare(sets(0, 180, null, 10, 9), sets(5, 180, null, 9, 8), false, false);
        assertThat(dips.verdict()).isEqualTo(Verdict.BETTER);

        // 20 kg of help instead of 30 is harder.
        Result assisted = Comparison.compare(sets(30, 180, null, 8, 8), sets(20, 180, null, 8, 8), true, true);
        assertThat(assisted.detail()).isEqualTo("You needed less help.");
        assertThat(metric(assisted, Kind.TOP_WEIGHT).now()).isEqualByComparingTo("20");
    }

    @Test
    void helpIsTakenAwayInsteadOfAdded() {
        BigDecimal step = BigDecimal.valueOf(5);
        List<LoggedSet> top = List.of(new LoggedSet(BigDecimal.valueOf(30), 10), new LoggedSet(BigDecimal.valueOf(30), 10));
        assertThat(DoubleProgression.nextAssisted(2, 6, 10, step, top).weightKg()).isEqualByComparingTo("25");
        List<LoggedSet> last = List.of(new LoggedSet(BigDecimal.valueOf(5), 10), new LoggedSet(BigDecimal.valueOf(5), 10));
        assertThat(DoubleProgression.nextAssisted(2, 6, 10, step, last).advice()).contains("without help");
    }

    @Test
    void aFastedMorningIsNotLikeAnAfternoonAfterLunch() {
        Conditions fasted = new Conditions(DayPart.MORNING, LocalTime.of(7, 0), LastMeal.FASTED);
        Conditions afterLunch = new Conditions(DayPart.AFTERNOON, LocalTime.of(14, 30), LastMeal.TWO_HOURS);
        assertThat(fasted.similarTo(afterLunch)).isFalse();
        assertThat(fasted.similarTo(new Conditions(DayPart.MORNING, LocalTime.of(8, 0), LastMeal.ONE_HOUR))).isFalse();
        assertThat(fasted.similarTo(new Conditions(DayPart.MORNING, null, LastMeal.FASTED))).isTrue();
        // 16:45 and 17:15 are in different parts of the day, but it is the same time in practice.
        assertThat(new Conditions(DayPart.AFTERNOON, LocalTime.of(16, 45), LastMeal.TWO_HOURS)
                .similarTo(new Conditions(DayPart.EVENING, LocalTime.of(17, 15), LastMeal.THREE_HOURS))).isTrue();
        assertThat(afterLunch.similarTo(new Conditions(DayPart.AFTERNOON, null, null))).isTrue();
    }
}
