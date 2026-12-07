package app.fitnesscoach.food;

import static org.assertj.core.api.Assertions.assertThat;

import app.fitnesscoach.food.nutrition.ActivityLevel;
import app.fitnesscoach.food.nutrition.TargetCalculator;
import app.fitnesscoach.food.nutrition.TargetCalculator.Inputs;
import app.fitnesscoach.food.nutrition.TargetCalculator.Result;
import app.fitnesscoach.food.nutrition.TargetCalculator.Targets;
import app.fitnesscoach.member.Goal;
import app.fitnesscoach.member.Sex;
import java.math.BigDecimal;
import org.junit.jupiter.api.Test;

class TargetCalculatorTest {

    private static Inputs in(Sex sex, int age, String height, String weight, ActivityLevel a, Goal goal, String pace) {
        return new Inputs(sex, age, new BigDecimal(height), new BigDecimal(weight), a, goal,
                pace == null ? null : new BigDecimal(pace));
    }

    @Test
    void recompEatsAtMaintenance() {
        // Mifflin: 10*80 + 6.25*178 - 5*30 + 5 = 1767.5; x1.55 = 2739.6
        Result r = TargetCalculator.calculate(in(Sex.MALE, 30, "178", "80", ActivityLevel.MODERATE, Goal.RECOMP, null));
        assertThat(r.restingKcal()).isEqualTo(1770);
        assertThat(r.maintenanceKcal()).isEqualTo(2740);
        assertThat(r.adjustmentKcal()).isZero();
        // protein 1.8 g/kg, fat 25% of kcal, carbs the rest
        assertThat(r.targets()).isEqualTo(new Targets(2740, 144, 370, 76));
    }

    @Test
    void fatLossDefaultsToHalfAPercentPerWeek() {
        // BMR 1370.25, TDEE 2123.9; 0.5% of 65 kg = 0.325 kg/week = 357.5 kcal/day
        Result r = TargetCalculator.calculate(in(Sex.FEMALE, 30, "165", "65", ActivityLevel.MODERATE, Goal.FAT_LOSS,
                null));
        assertThat(r.targets()).isEqualTo(new Targets(1770, 130, 202, 49));
        assertThat(r.adjustmentKcal()).isEqualTo(1770 - 2120);
    }

    @Test
    void neverGoesBelowTheCalorieFloor() {
        Result r = TargetCalculator.calculate(in(Sex.FEMALE, 60, "150", "45", ActivityLevel.SEDENTARY, Goal.FAT_LOSS,
                "1.0"));
        assertThat(r.targets().kcal()).isEqualTo(TargetCalculator.FLOOR_FEMALE);
        assertThat(r.notes()).anyMatch(n -> n.contains("safety floor"));
    }

    @Test
    void fatLossPaceIsCappedAtOnePercent() {
        Result capped = TargetCalculator.calculate(in(Sex.MALE, 30, "178", "80", ActivityLevel.MODERATE,
                Goal.FAT_LOSS, "3"));
        Result onePct = TargetCalculator.calculate(in(Sex.MALE, 30, "178", "80", ActivityLevel.MODERATE,
                Goal.FAT_LOSS, "1"));
        assertThat(capped.targets()).isEqualTo(onePct.targets());
    }

    @Test
    void leanBulkAddsFivePercent() {
        Result r = TargetCalculator.calculate(in(Sex.MALE, 30, "178", "80", ActivityLevel.MODERATE, Goal.MUSCLE_GAIN,
                null));
        assertThat(r.targets().kcal()).isEqualTo(2880); // 2739.6 * 1.05 = 2876.6
        assertThat(r.targets().protein()).isEqualTo(144);
    }
}
