package app.fitnesscoach.food;

import static org.assertj.core.api.Assertions.assertThat;

import app.fitnesscoach.food.nutrition.MealTiming;
import app.fitnesscoach.food.nutrition.MealTiming.Tip;
import app.fitnesscoach.food.nutrition.MealType;
import app.fitnesscoach.food.nutrition.ProteinTopUp;
import app.fitnesscoach.training.session.TimeSlot;
import java.math.BigDecimal;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;

class MealTimingTest {

    @Test
    void fastedSessionWantsAProteinBreakfast() {
        List<Tip> low = MealTiming.tips(TimeSlot.FASTED_MORNING, true, Map.of(MealType.BREAKFAST, new BigDecimal("12")));
        assertThat(low).singleElement().satisfies(t -> {
            assertThat(t.lowProtein()).isTrue();
            assertThat(t.text()).startsWith("You trained fasted");
        });
        List<Tip> ok = MealTiming.tips(TimeSlot.FASTED_MORNING, false, Map.of(MealType.BREAKFAST, new BigDecimal("35")));
        assertThat(ok.getFirst().lowProtein()).isFalse();
        assertThat(ok.getFirst().text()).startsWith("If you train today");
    }

    @Test
    void eveningSessionChecksDinnerProtein() {
        List<Tip> tips = MealTiming.tips(TimeSlot.EVENING, false, Map.of());
        assertThat(tips).extracting(Tip::meal).containsExactly(MealType.LUNCH, MealType.DINNER);
        assertThat(tips.get(1).lowProtein()).isTrue();
    }

    @Test
    void noSlotNoTips() {
        assertThat(MealTiming.tips(null, false, Map.of())).isEmpty();
    }

    @Test
    void wheyTopsUpBigProteinGapsOnly() {
        assertThat(ProteinTopUp.scoops(new BigDecimal("140"), new BigDecimal("130"))).isZero();
        assertThat(ProteinTopUp.scoops(new BigDecimal("140"), new BigDecimal("120"))).isEqualTo(1);
        assertThat(ProteinTopUp.scoops(new BigDecimal("140"), new BigDecimal("60"))).isEqualTo(2);
        assertThat(ProteinTopUp.scoops(null, BigDecimal.ZERO)).isZero();
    }
}
