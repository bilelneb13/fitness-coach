package app.fitnesscoach.coach;

import app.fitnesscoach.food.nutrition.TargetCalculator;
import app.fitnesscoach.member.Goal;
import app.fitnesscoach.member.Sex;
import app.fitnesscoach.progress.GoalPace;
import app.fitnesscoach.progress.WeightTrend;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

/**
 * The Sunday check-in's decisions. Deterministic and tested; the AI only words the note around them.
 * <ul>
 *   <li>Fat loss: losing slower than half the target pace over 2 weeks proposes 100 kcal less a day (150 if the
 *       trend is going up); losing faster than 1.5 times the pace (or over 1% a week) proposes 125 kcal more.</li>
 *   <li>No cut is proposed in a week with 2 or more poor nights, when under 80% of planned meals were eaten as
 *       planned, within 2 weeks of the last calorie change, or below the calorie floor.</li>
 *   <li>Recomp and maintenance read the waist and strength more than the scale: a rising weight with a rising
 *       (or unmeasured) waist proposes 100 kcal less; falling weight with falling strength proposes 100 more.</li>
 *   <li>Muscle gain: under +0.1% a week proposes 100 kcal more; over +0.5% a week, or the waist up 1.5 cm in
 *       4 weeks, proposes 100 less.</li>
 *   <li>Recomp review: after 8 weeks on recomp, or once a main lift is back to its pre-break best, proposes a
 *       lean bulk at a 5% surplus. Turned down, it comes back 4 weeks later.</li>
 * </ul>
 */
public final class WeeklyReview {

    public static final int CUT_KCAL = 100;
    public static final int CUT_KCAL_GAINING = 150;
    public static final int ADD_BACK_KCAL = 125;
    public static final int SMALL_STEP_KCAL = 100;
    public static final int POOR_NIGHTS_NO_CUT = 2;
    public static final double MIN_MEAL_ADHERENCE = 0.8;
    public static final int MIN_MEALS_TO_JUDGE = 5;
    public static final int RECOMP_REVIEW_WEEKS = 8;
    public static final BigDecimal LEAN_BULK_SURPLUS = new BigDecimal("5");
    static final BigDecimal WAIST_RISING_CM = new BigDecimal("1.0");
    static final BigDecimal WAIST_RISING_FAST_CM = new BigDecimal("1.5");

    public enum Verdict { ON_TRACK, TOO_SLOW, TOO_FAST, NOT_ENOUGH_DATA }

    public record Inputs(LocalDate weekStart, Goal goal, BigDecimal pacePct, Sex sex, Integer kcalTarget,
                         WeightTrend.Result weight, BigDecimal waistChange4wCm, int liftsUp, int liftsDown,
                         List<String> liftsBackToReference, int poorNights, int mealsPlanned, int mealsOnPlan,
                         long weeksOnGoal, boolean kcalChangedRecently) {
    }

    public record Candidate(String ruleKey, ProposalKind kind, String title, String rationale, Integer kcalDelta,
                            Goal newGoal, BigDecimal newPacePct) {
    }

    public record Result(Verdict verdict, String headline, List<Candidate> proposals, List<String> notes) {
    }

    private WeeklyReview() {
    }

    public static Result review(Inputs in) {
        List<Candidate> proposals = new ArrayList<>();
        List<String> notes = new ArrayList<>();
        GoalPace.Band band = GoalPace.band(in.goal(), in.pacePct());
        WeightTrend.Result w = in.weight();
        Verdict verdict;
        String headline;

        if (!w.hasRate()) {
            verdict = Verdict.NOT_ENOUGH_DATA;
            headline = "Not enough weigh-ins to read the trend yet";
            notes.add("The trend needs at least %d weigh-ins over the last 2 weeks (you have %d). Skipping days is fine."
                    .formatted(WeightTrend.MIN_WEIGH_INS, w.weighInsInWindow()));
        } else {
            BigDecimal rate = w.weeklyChangePct();
            // For fat loss the band is negative: above it is losing too slowly, below it too fast.
            boolean loss = in.goal() == Goal.FAT_LOSS;
            if (loss ? band.above(rate) : band.below(rate)) {
                verdict = Verdict.TOO_SLOW;
            } else if (loss ? band.below(rate) : band.above(rate)) {
                verdict = Verdict.TOO_FAST;
            } else {
                verdict = Verdict.ON_TRACK;
            }
            headline = headline(in.goal(), verdict, w);
            switch (in.goal()) {
                case FAT_LOSS -> fatLoss(in, verdict, rate, proposals, notes);
                case MUSCLE_GAIN -> muscleGain(in, verdict, proposals, notes);
                case RECOMP, MAINTENANCE -> recomp(in, rate, proposals, notes);
            }
        }
        if (in.goal() == Goal.RECOMP) {
            recompReview(in, proposals);
        }
        if (in.kcalTarget() == null && proposals.stream().anyMatch(p -> p.kind() == ProposalKind.KCAL_CHANGE)) {
            proposals.removeIf(p -> p.kind() == ProposalKind.KCAL_CHANGE);
            notes.add("Set your daily targets in Food settings so the coach can suggest calorie changes.");
        }
        return new Result(verdict, headline, proposals, notes);
    }

    private static String headline(Goal goal, Verdict verdict, WeightTrend.Result w) {
        String change = signed(w.weeklyChangeKg()) + " kg a week";
        return switch (verdict) {
            case ON_TRACK -> "On track: " + change;
            case TOO_SLOW -> goal == Goal.FAT_LOSS ? "Losing slower than planned: " + change
                    : goal == Goal.MUSCLE_GAIN ? "Gaining slower than planned: " + change
                    : "Weight drifting down: " + change;
            case TOO_FAST -> goal == Goal.FAT_LOSS ? "Losing faster than planned: " + change
                    : goal == Goal.MUSCLE_GAIN ? "Gaining faster than planned: " + change
                    : "Weight drifting up: " + change;
            case NOT_ENOUGH_DATA -> "Not enough weigh-ins";
        };
    }

    private static void fatLoss(Inputs in, Verdict verdict, BigDecimal rate, List<Candidate> proposals,
                                List<String> notes) {
        if (verdict == Verdict.TOO_SLOW) {
            if (blockedCut(in, notes)) {
                return;
            }
            int cut = rate.signum() > 0 ? CUT_KCAL_GAINING : CUT_KCAL;
            int floor = in.sex() == Sex.MALE ? TargetCalculator.FLOOR_MALE : TargetCalculator.FLOOR_FEMALE;
            if (in.kcalTarget() != null && in.kcalTarget() - cut < floor) {
                notes.add("Your target is at the safety floor of %d kcal, so the coach won't cut further. Add 2,000 "
                        .formatted(floor) + "steps a day instead, and check the plan is followed.");
                return;
            }
            proposals.add(new Candidate(key(in, "kcal-down"), ProposalKind.KCAL_CHANGE,
                    "Eat %d kcal less per day".formatted(cut),
                    ("Over the last 2 weeks the trend moved %s%% a week; the plan is about %s%%. A small cut gets you back "
                            + "on pace without making the diet much harder. Protein stays the same.")
                            .formatted(signed(rate), signed(GoalPace.band(in.goal(), in.pacePct()).aimPct())),
                    -cut, null, null));
        } else if (verdict == Verdict.TOO_FAST) {
            proposals.add(new Candidate(key(in, "kcal-up"), ProposalKind.KCAL_CHANGE,
                    "Eat %d kcal more per day".formatted(ADD_BACK_KCAL),
                    ("You're losing %s%% of your weight a week, faster than planned. Losing too fast costs muscle and "
                            + "is harder to keep up, so add a little food back.").formatted(rate.abs()),
                    ADD_BACK_KCAL, null, null));
        }
    }

    private static void muscleGain(Inputs in, Verdict verdict, List<Candidate> proposals, List<String> notes) {
        boolean waistFast = in.waistChange4wCm() != null && in.waistChange4wCm().compareTo(WAIST_RISING_FAST_CM) >= 0;
        if (verdict == Verdict.TOO_FAST || waistFast) {
            if (blockedCut(in, notes)) {
                return;
            }
            proposals.add(new Candidate(key(in, "kcal-down"), ProposalKind.KCAL_CHANGE,
                    "Eat %d kcal less per day".formatted(SMALL_STEP_KCAL),
                    waistFast ? "Your waist is up %s cm in 4 weeks: more of the gain is fat than needed. Trim the surplus a little."
                            .formatted(in.waistChange4wCm())
                            : "You're gaining faster than 0.5% a week; past that, extra gain is mostly fat. Trim the surplus a little.",
                    -SMALL_STEP_KCAL, null, null));
        } else if (verdict == Verdict.TOO_SLOW && !in.kcalChangedRecently()) {
            proposals.add(new Candidate(key(in, "kcal-up"), ProposalKind.KCAL_CHANGE,
                    "Eat %d kcal more per day".formatted(SMALL_STEP_KCAL),
                    "Your weight is barely moving. A lean bulk aims for 0.25–0.5% a week, so add a little food.",
                    SMALL_STEP_KCAL, null, null));
        }
    }

    private static void recomp(Inputs in, BigDecimal rate, List<Candidate> proposals, List<String> notes) {
        BigDecimal waist = in.waistChange4wCm();
        boolean waistRising = waist == null || waist.compareTo(WAIST_RISING_CM) >= 0;
        boolean waistDown = waist != null && waist.signum() < 0;
        if (rate.compareTo(new BigDecimal("0.25")) > 0 && waistRising) {
            if (blockedCut(in, notes)) {
                return;
            }
            proposals.add(new Candidate(key(in, "kcal-down"), ProposalKind.KCAL_CHANGE,
                    "Eat %d kcal less per day".formatted(SMALL_STEP_KCAL),
                    waist == null ? "Your weight is creeping up and there's no waist measurement to show it's muscle. "
                            + "A small trim keeps the recomp at maintenance. Measuring your waist weekly helps the coach."
                            : "Your weight and waist are both going up, so you're above maintenance. A small trim fixes it.",
                    -SMALL_STEP_KCAL, null, null));
        } else if (rate.compareTo(new BigDecimal("-0.25")) < 0 && in.liftsDown() > in.liftsUp()) {
            if (!in.kcalChangedRecently()) {
                proposals.add(new Candidate(key(in, "kcal-up"), ProposalKind.KCAL_CHANGE,
                        "Eat %d kcal more per day".formatted(SMALL_STEP_KCAL),
                        "You're losing weight and your lifts are slipping: you're below maintenance. Add a little food.",
                        SMALL_STEP_KCAL, null, null));
            }
        } else if (waistDown && in.liftsUp() > 0) {
            notes.add("Waist down %s cm in 4 weeks while lifts go up: the recomp is working.".formatted(waist.abs()));
        } else if (in.liftsUp() > 0) {
            notes.add("Weight steady and lifts going up: that's what a recomp looks like on the scale.");
        }
    }

    private static boolean blockedCut(Inputs in, List<String> notes) {
        if (in.kcalChangedRecently()) {
            notes.add("Your calories changed less than 2 weeks ago. Give it another week before changing again.");
            return true;
        }
        if (in.poorNights() >= POOR_NIGHTS_NO_CUT) {
            notes.add(("%d poor nights this week. Short sleep makes a diet burn more muscle and raises hunger, so no "
                    + "cut this week: sleep first.").formatted(in.poorNights()));
            return true;
        }
        if (in.mealsPlanned() >= MIN_MEALS_TO_JUDGE && in.mealsOnPlan() < in.mealsPlanned() * MIN_MEAL_ADHERENCE) {
            notes.add(("%d of %d planned meals were eaten as planned. Getting closer to the plan is the first step, "
                    + "before eating less.").formatted(in.mealsOnPlan(), in.mealsPlanned()));
            return true;
        }
        return false;
    }

    private static void recompReview(Inputs in, List<Candidate> proposals) {
        boolean time = in.weeksOnGoal() >= RECOMP_REVIEW_WEEKS;
        boolean lifts = !in.liftsBackToReference().isEmpty();
        if (!time && !lifts) {
            return;
        }
        String why = lifts
                ? "%s %s back to your pre-break best".formatted(String.join(", ", in.liftsBackToReference()),
                in.liftsBackToReference().size() == 1 ? "is" : "are")
                : "you've been on recomp for %d weeks".formatted(in.weeksOnGoal());
        // One key per 4-week block, so a "not yet" is asked again a month later, not every week.
        proposals.add(new Candidate("recomp-review:" + (in.weeksOnGoal() / 4), ProposalKind.SWITCH_GOAL,
                "Switch to a lean bulk (+5% calories)",
                ("Time for the recomp review: %s. Regaining lost muscle at maintenance is mostly done; a small surplus "
                        + "builds new muscle faster with little fat. Your targets are recalculated. Stay on recomp if your "
                        + "waist is still coming down and you're happy with it.").formatted(why),
                null, Goal.MUSCLE_GAIN, LEAN_BULK_SURPLUS));
    }

    private static String key(Inputs in, String rule) {
        return rule + ":" + in.weekStart();
    }

    static String signed(BigDecimal v) {
        String s = v.stripTrailingZeros().toPlainString();
        return v.signum() > 0 ? "+" + s : s;
    }
}
