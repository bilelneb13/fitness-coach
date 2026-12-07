package app.fitnesscoach.coach;

import static org.assertj.core.api.Assertions.assertThat;

import app.fitnesscoach.coach.WeeklyReview.Inputs;
import app.fitnesscoach.coach.WeeklyReview.Result;
import app.fitnesscoach.coach.WeeklyReview.Verdict;
import app.fitnesscoach.member.Goal;
import app.fitnesscoach.member.Sex;
import app.fitnesscoach.progress.WeightTrend;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import org.junit.jupiter.api.Test;

class WeeklyReviewTest {

    private static final LocalDate WEEK = LocalDate.of(2026, 11, 30);

    private static WeightTrend.Result rate(String pctPerWeek) {
        BigDecimal pct = new BigDecimal(pctPerWeek);
        return new WeightTrend.Result(List.of(), new BigDecimal("70"), pct.multiply(new BigDecimal("0.7")), pct, 10);
    }

    private static Inputs fatLoss(String rate) {
        return new Inputs(WEEK, Goal.FAT_LOSS, null, Sex.FEMALE, 1700, rate(rate), null, 0, 0, List.of(), 0, 10, 10,
                3, false);
    }

    private static Inputs with(Inputs in, int poorNights, int mealsPlanned, int mealsOnPlan, boolean recentKcal,
                               Integer kcal) {
        return new Inputs(in.weekStart(), in.goal(), in.pacePct(), in.sex(), kcal, in.weight(), in.waistChange4wCm(),
                in.liftsUp(), in.liftsDown(), in.liftsBackToReference(), poorNights, mealsPlanned, mealsOnPlan,
                in.weeksOnGoal(), recentKcal);
    }

    @Test
    void fatLossOnPaceProposesNothing() {
        Result r = WeeklyReview.review(fatLoss("-0.5"));
        assertThat(r.verdict()).isEqualTo(Verdict.ON_TRACK);
        assertThat(r.proposals()).isEmpty();
    }

    @Test
    void fatLossBelowHalfThePaceProposesAHundredLess() {
        Result r = WeeklyReview.review(fatLoss("-0.2"));
        assertThat(r.verdict()).isEqualTo(Verdict.TOO_SLOW);
        assertThat(r.proposals()).singleElement().satisfies(p -> {
            assertThat(p.kcalDelta()).isEqualTo(-100);
            assertThat(p.ruleKey()).isEqualTo("kcal-down:2026-11-30");
        });
    }

    @Test
    void fatLossWhileGainingProposesAHundredAndFiftyLess() {
        assertThat(WeeklyReview.review(fatLoss("0.1")).proposals().getFirst().kcalDelta()).isEqualTo(-150);
    }

    @Test
    void fatLossTooFastAddsFoodBack() {
        Result r = WeeklyReview.review(fatLoss("-0.9"));
        assertThat(r.verdict()).isEqualTo(Verdict.TOO_FAST);
        assertThat(r.proposals().getFirst().kcalDelta()).isEqualTo(125);
    }

    @Test
    void neverCutsAfterTwoPoorNights() {
        Result r = WeeklyReview.review(with(fatLoss("-0.1"), 2, 10, 10, false, 1700));
        assertThat(r.proposals()).isEmpty();
        assertThat(r.notes()).anyMatch(n -> n.contains("poor nights"));
    }

    @Test
    void fixesThePlanBeforeCutting() {
        Result r = WeeklyReview.review(with(fatLoss("-0.1"), 0, 10, 6, false, 1700));
        assertThat(r.proposals()).isEmpty();
        assertThat(r.notes()).anyMatch(n -> n.contains("6 of 10 planned meals"));
    }

    @Test
    void waitsTwoWeeksAfterACalorieChange() {
        assertThat(WeeklyReview.review(with(fatLoss("-0.1"), 0, 10, 10, true, 1700)).proposals()).isEmpty();
    }

    @Test
    void neverCutsBelowTheFloor() {
        Result r = WeeklyReview.review(with(fatLoss("-0.1"), 0, 10, 10, false, 1250));
        assertThat(r.proposals()).isEmpty();
        assertThat(r.notes()).anyMatch(n -> n.contains("safety floor of 1200"));
    }

    @Test
    void noTargetsMeansANoteInsteadOfACalorieProposal() {
        Result r = WeeklyReview.review(with(fatLoss("-0.1"), 0, 10, 10, false, null));
        assertThat(r.proposals()).isEmpty();
        assertThat(r.notes()).anyMatch(n -> n.contains("Set your daily targets"));
    }

    @Test
    void notEnoughWeighInsSaysSo() {
        WeightTrend.Result none = new WeightTrend.Result(List.of(), null, null, null, 2);
        Result r = WeeklyReview.review(new Inputs(WEEK, Goal.FAT_LOSS, null, Sex.FEMALE, 1700, none, null, 0, 0,
                List.of(), 0, 0, 0, 1, false));
        assertThat(r.verdict()).isEqualTo(Verdict.NOT_ENOUGH_DATA);
        assertThat(r.proposals()).isEmpty();
    }

    private static Inputs recomp(String rate, String waist, int up, int down, long weeks, List<String> back) {
        return new Inputs(WEEK, Goal.RECOMP, null, Sex.MALE, 2600, rate(rate),
                waist == null ? null : new BigDecimal(waist), up, down, back, 0, 0, 0, weeks, false);
    }

    @Test
    void recompWithStableWeightFallingWaistAndRisingLiftsIsWorking() {
        Result r = WeeklyReview.review(recomp("0.05", "-0.8", 2, 0, 3, List.of()));
        assertThat(r.proposals()).isEmpty();
        assertThat(r.notes()).anyMatch(n -> n.contains("recomp is working"));
    }

    @Test
    void recompGainingWithRisingWaistTrims() {
        Result r = WeeklyReview.review(recomp("0.4", "1.2", 1, 0, 3, List.of()));
        assertThat(r.proposals()).singleElement().satisfies(p -> assertThat(p.kcalDelta()).isEqualTo(-100));
    }

    @Test
    void recompGainingWithFallingWaistIsLeftAlone() {
        assertThat(WeeklyReview.review(recomp("0.4", "-0.5", 2, 0, 3, List.of())).proposals()).isEmpty();
    }

    @Test
    void recompLosingWeightAndStrengthAddsFood() {
        Result r = WeeklyReview.review(recomp("-0.4", null, 0, 2, 3, List.of()));
        assertThat(r.proposals()).singleElement().satisfies(p -> assertThat(p.kcalDelta()).isEqualTo(100));
    }

    @Test
    void recompReviewAfterEightWeeks() {
        Result r = WeeklyReview.review(recomp("0", "-0.5", 1, 0, 9, List.of()));
        assertThat(r.proposals()).singleElement().satisfies(p -> {
            assertThat(p.kind()).isEqualTo(ProposalKind.SWITCH_GOAL);
            assertThat(p.newGoal()).isEqualTo(Goal.MUSCLE_GAIN);
            assertThat(p.newPacePct()).isEqualByComparingTo("5");
            assertThat(p.ruleKey()).isEqualTo("recomp-review:2");
            assertThat(p.rationale()).contains("9 weeks");
        });
    }

    @Test
    void recompReviewEarlyWhenLiftsAreBack() {
        Result r = WeeklyReview.review(recomp("0", null, 1, 0, 4, List.of("Back squat")));
        assertThat(r.proposals()).anyMatch(p -> p.kind() == ProposalKind.SWITCH_GOAL
                && p.rationale().contains("Back squat is back"));
    }

    @Test
    void recompReviewEvenWithoutWeighIns() {
        WeightTrend.Result none = new WeightTrend.Result(List.of(), null, null, null, 0);
        Result r = WeeklyReview.review(new Inputs(WEEK, Goal.RECOMP, null, Sex.MALE, 2600, none, null, 0, 0,
                List.of(), 0, 0, 0, 10, false));
        assertThat(r.proposals()).anyMatch(p -> p.kind() == ProposalKind.SWITCH_GOAL);
    }

    @Test
    void leanBulkTooFastOrWaistUpTrims() {
        Inputs fast = new Inputs(WEEK, Goal.MUSCLE_GAIN, null, Sex.MALE, 3000, rate("0.7"), null, 1, 0, List.of(), 0,
                0, 0, 3, false);
        assertThat(WeeklyReview.review(fast).proposals().getFirst().kcalDelta()).isEqualTo(-100);
        Inputs waist = new Inputs(WEEK, Goal.MUSCLE_GAIN, null, Sex.MALE, 3000, rate("0.3"), new BigDecimal("1.6"), 1, 0,
                List.of(), 0, 0, 0, 3, false);
        assertThat(WeeklyReview.review(waist).proposals().getFirst().kcalDelta()).isEqualTo(-100);
        Inputs slow = new Inputs(WEEK, Goal.MUSCLE_GAIN, null, Sex.MALE, 3000, rate("0.0"), null, 0, 0, List.of(), 0,
                0, 0, 3, false);
        assertThat(WeeklyReview.review(slow).proposals().getFirst().kcalDelta()).isEqualTo(100);
    }

    @Test
    void calorieChangesKeepProteinAndRespectTheFloor() {
        assertThat(CoachService.adjustTargets(1700, 130, 170, 47, -100, 1200)).containsExactly(1600, 130, 145, 47);
        assertThat(CoachService.adjustTargets(1250, 130, 40, 40, -100, 1200)).containsExactly(1200, 130, 28, 40);
        assertThat(CoachService.adjustTargets(1700, 130, 10, 60, -150, 1200)).containsExactly(1550, 130, 0, 48);
    }
}
