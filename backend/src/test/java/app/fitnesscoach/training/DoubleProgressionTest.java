package app.fitnesscoach.training;

import static org.assertj.core.api.Assertions.assertThat;

import app.fitnesscoach.training.session.DoubleProgression;
import app.fitnesscoach.training.session.DoubleProgression.LoggedSet;
import app.fitnesscoach.training.session.DoubleProgression.Reason;
import app.fitnesscoach.training.session.DoubleProgression.Target;
import java.math.BigDecimal;
import java.util.List;
import org.junit.jupiter.api.Test;

class DoubleProgressionTest {

    private static final BigDecimal STEP = new BigDecimal("2.5");

    private static LoggedSet set(String kg, int reps) {
        return new LoggedSet(new BigDecimal(kg), reps);
    }

    @Test
    void firstTimeHasNoWeightAndAimsForTheBottomOfTheRange() {
        Target t = DoubleProgression.next(3, 8, 12, STEP, List.of());
        assertThat(t.weightKg()).isNull();
        assertThat(t.reps()).containsExactly(8, 8, 8);
        assertThat(t.reason()).isEqualTo(Reason.FIRST_TIME);
    }

    @Test
    void addsARepPerSetUntilTheTop() {
        Target t = DoubleProgression.next(3, 8, 12, STEP, List.of(set("60", 10), set("60", 9), set("60", 12)));
        assertThat(t.weightKg()).isEqualByComparingTo("60");
        assertThat(t.reps()).containsExactly(11, 10, 12);
        assertThat(t.reason()).isEqualTo(Reason.ADD_REPS);
    }

    @Test
    void addsWeightWhenEverySetReachesTheTop() {
        Target t = DoubleProgression.next(3, 8, 12, STEP, List.of(set("60", 12), set("60", 12), set("60", 13)));
        assertThat(t.weightKg()).isEqualByComparingTo("62.5");
        assertThat(t.reps()).containsExactly(8, 8, 8);
        assertThat(t.reason()).isEqualTo(Reason.ADD_WEIGHT);
    }

    @Test
    void lighterBackOffSetsDoNotCountAsWorkingSets() {
        // Two sets at 60 at the top, then a back-off at 50: only two working sets, so not all three are done.
        Target t = DoubleProgression.next(3, 8, 12, STEP, List.of(set("60", 12), set("60", 12), set("50", 12)));
        assertThat(t.weightKg()).isEqualByComparingTo("60");
        assertThat(t.reps()).containsExactly(12, 12, 8);
    }

    @Test
    void missingRepsBelowTheRangeAimForTheBottomFirst() {
        Target t = DoubleProgression.next(3, 8, 12, STEP, List.of(set("80", 6), set("80", 5)));
        assertThat(t.reps()).containsExactly(8, 8, 8);
    }

    @Test
    void bodyweightAtTheTopAsksForLoadOrAHarderVersion() {
        Target t = DoubleProgression.next(3, 6, 10, BigDecimal.ZERO, List.of(set("0", 10), set("0", 10), set("0", 10)));
        assertThat(t.reason()).isEqualTo(Reason.TOP_OF_RANGE_NO_STEP);
    }
}
