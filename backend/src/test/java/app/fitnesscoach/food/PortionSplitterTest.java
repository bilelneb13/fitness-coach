package app.fitnesscoach.food;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import app.fitnesscoach.food.nutrition.PortionSplitter;
import app.fitnesscoach.food.nutrition.PortionSplitter.Split;
import java.math.BigDecimal;
import java.util.List;
import org.junit.jupiter.api.Test;

class PortionSplitterTest {

    private static final BigDecimal POT = new BigDecimal("2000");
    // Dinner for Bilel (2740 x 30%), dinner for the partner (1770 x 30%), the partner's lunch box tomorrow (x 35%)
    private static final List<BigDecimal> BUDGETS = List.of(new BigDecimal("822"), new BigDecimal("531"),
            new BigDecimal("619.5"));

    private static BigDecimal d(String s) {
        return new BigDecimal(s);
    }

    @Test
    void choosesHowMuchToCookAndSplitsByBudget() {
        Split s = PortionSplitter.split(POT, BUDGETS, null);
        assertThat(s.scale()).isEqualByComparingTo("1"); // 1972.5 kcal needed: one recipe
        assertThat(s.shares()).containsExactly(d("0.411"), d("0.265"), d("0.309"));
        assertThat(s.spare()).isEqualByComparingTo("0.015");
        assertThat(s.potTooSmall()).isFalse();
    }

    @Test
    void roundsTheScaleUpToAQuarter() {
        Split s = PortionSplitter.split(POT, List.of(d("1100"), d("1100")), null);
        assertThat(s.scale()).isEqualByComparingTo("1.25"); // 2200 kcal needed
        assertThat(s.shares()).containsExactly(d("0.440"), d("0.440"));
    }

    @Test
    void aSmallFixedPotSharesTheShortfallFairly() {
        Split s = PortionSplitter.split(POT, BUDGETS, d("0.5"));
        assertThat(s.potTooSmall()).isTrue();
        assertThat(s.shares()).containsExactly(d("0.416"), d("0.269"), d("0.314"));
        assertThat(s.shares().stream().reduce(BigDecimal.ZERO, BigDecimal::add)).isLessThanOrEqualTo(BigDecimal.ONE);
    }

    @Test
    void sharesNeverAddUpToMoreThanThePot() {
        for (int n = 1; n <= 10; n++) {
            List<BigDecimal> budgets = java.util.Collections.nCopies(n, d("333.3"));
            Split s = PortionSplitter.split(d("997"), budgets, null);
            assertThat(s.shares().stream().reduce(BigDecimal.ZERO, BigDecimal::add)).isLessThanOrEqualTo(BigDecimal.ONE);
            assertThat(s.spare()).isNotNegative();
        }
    }

    @Test
    void showsPracticalUnitsInHalves() {
        assertThat(PortionSplitter.units(d("0.411"), d("10"))).isEqualByComparingTo("4");
        assertThat(PortionSplitter.units(d("0.265"), d("10"))).isEqualByComparingTo("2.5");
        assertThat(PortionSplitter.units(d("0.26"), null)).isNull();
    }

    @Test
    void refusesARecipeWithoutCalories() {
        assertThatThrownBy(() -> PortionSplitter.split(BigDecimal.ZERO, BUDGETS, null))
                .isInstanceOf(IllegalArgumentException.class);
    }
}
