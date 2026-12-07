package app.fitnesscoach.food.nutrition;

import app.fitnesscoach.member.Goal;
import app.fitnesscoach.member.Sex;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.ArrayList;
import java.util.List;

/**
 * Daily calorie and macro targets. Deterministic and tested; nothing here is AI.
 * <ul>
 *   <li>Resting energy: Mifflin-St Jeor, the best-validated equation for non-athletes and athletes alike.</li>
 *   <li>Fat loss: deficit sized from the weekly pace (default 0.5% of body weight), about 7,700 kcal per kg,
 *       capped at 1% per week and never below a calorie floor (1,200 women, 1,500 men).</li>
 *   <li>Muscle gain: a lean-bulk surplus (default 5%, at most 10%). Recomp and maintenance: maintenance.</li>
 *   <li>Protein: 2.0 g/kg in a deficit, 1.8 g/kg otherwise (inside the 1.6-2.2 g/kg evidence range).
 *       Fat: 25% of calories, at least 0.6 g/kg. Carbs: the rest.</li>
 * </ul>
 */
public final class TargetCalculator {

    public static final int FLOOR_FEMALE = 1200;
    public static final int FLOOR_MALE = 1500;
    public static final BigDecimal DEFAULT_FAT_LOSS_PACE = new BigDecimal("0.5");
    public static final BigDecimal DEFAULT_SURPLUS_PCT = new BigDecimal("5");
    private static final BigDecimal MAX_FAT_LOSS_PACE = new BigDecimal("1.0");
    private static final BigDecimal MIN_FAT_LOSS_PACE = new BigDecimal("0.25");
    private static final BigDecimal MAX_SURPLUS_PCT = new BigDecimal("10");
    private static final BigDecimal KCAL_PER_KG = new BigDecimal("7700");

    public record Inputs(Sex sex, int age, BigDecimal heightCm, BigDecimal weightKg, ActivityLevel activity,
                         Goal goal, BigDecimal pacePct) {
    }

    public record Targets(int kcal, int protein, int carbs, int fat) {
    }

    public record Result(Targets targets, int restingKcal, int maintenanceKcal, int adjustmentKcal,
                         List<String> notes) {
    }

    private TargetCalculator() {
    }

    public static Result calculate(Inputs in) {
        List<String> notes = new ArrayList<>();
        BigDecimal w = in.weightKg();
        BigDecimal bmr = BigDecimal.TEN.multiply(w)
                .add(new BigDecimal("6.25").multiply(in.heightCm()))
                .subtract(BigDecimal.valueOf(5L * in.age()))
                .add(BigDecimal.valueOf(in.sex() == Sex.MALE ? 5 : -161));
        BigDecimal tdee = bmr.multiply(in.activity().factor());

        BigDecimal adjustment = BigDecimal.ZERO;
        switch (in.goal()) {
            case FAT_LOSS -> {
                BigDecimal pace = clamp(in.pacePct() == null ? DEFAULT_FAT_LOSS_PACE : in.pacePct().abs(),
                        MIN_FAT_LOSS_PACE, MAX_FAT_LOSS_PACE);
                adjustment = pace.divide(BigDecimal.valueOf(100), 6, RoundingMode.HALF_UP).multiply(w)
                        .multiply(KCAL_PER_KG).divide(BigDecimal.valueOf(7), 2, RoundingMode.HALF_UP).negate();
                notes.add("Deficit for losing about %s%% of body weight per week.".formatted(pace.stripTrailingZeros()
                        .toPlainString()));
            }
            case MUSCLE_GAIN -> {
                BigDecimal surplus = clamp(in.pacePct() == null ? DEFAULT_SURPLUS_PCT : in.pacePct().abs(),
                        BigDecimal.ZERO, MAX_SURPLUS_PCT);
                adjustment = tdee.multiply(surplus).divide(BigDecimal.valueOf(100), 2, RoundingMode.HALF_UP);
                notes.add("Lean-bulk surplus of %s%%.".formatted(surplus.stripTrailingZeros().toPlainString()));
            }
            case RECOMP -> notes.add("Recomp: eat at maintenance, train hard, keep protein high.");
            case MAINTENANCE -> notes.add("Maintenance calories.");
        }

        int floor = in.sex() == Sex.MALE ? FLOOR_MALE : FLOOR_FEMALE;
        int kcal = roundTo(tdee.add(adjustment), 10);
        if (kcal < floor) {
            kcal = floor;
            notes.add("Raised to the safety floor of %d kcal. Lose weight more slowly rather than eat less."
                    .formatted(floor));
        }

        BigDecimal proteinPerKg = in.goal() == Goal.FAT_LOSS ? new BigDecimal("2.0") : new BigDecimal("1.8");
        int protein = w.multiply(proteinPerKg).setScale(0, RoundingMode.HALF_UP).intValue();
        int fatFromShare = BigDecimal.valueOf(kcal).multiply(new BigDecimal("0.25"))
                .divide(BigDecimal.valueOf(9), 0, RoundingMode.HALF_UP).intValue();
        int fatMin = w.multiply(new BigDecimal("0.6")).setScale(0, RoundingMode.HALF_UP).intValue();
        int fat = Math.max(fatFromShare, fatMin);
        int carbs = Math.max(0, (kcal - protein * 4 - fat * 9) / 4);

        int maintenance = roundTo(tdee, 10);
        return new Result(new Targets(kcal, protein, carbs, fat), roundTo(bmr, 10), maintenance, kcal - maintenance,
                notes);
    }

    private static BigDecimal clamp(BigDecimal v, BigDecimal min, BigDecimal max) {
        return v.max(min).min(max);
    }

    private static int roundTo(BigDecimal v, int step) {
        return v.divide(BigDecimal.valueOf(step), 0, RoundingMode.HALF_UP).intValue() * step;
    }
}
