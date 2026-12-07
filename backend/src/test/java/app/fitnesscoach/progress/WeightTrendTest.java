package app.fitnesscoach.progress;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.within;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.Test;

class WeightTrendTest {

    private static final LocalDate TODAY = LocalDate.of(2026, 12, 6);

    @Test
    void noWeighInsMeansNoTrendAndNoRate() {
        WeightTrend.Result r = WeightTrend.compute(List.of(), TODAY);
        assertThat(r.points()).isEmpty();
        assertThat(r.latestTrendKg()).isNull();
        assertThat(r.hasRate()).isFalse();
    }

    @Test
    void steadyLossOfHalfAKiloAWeekIsReadCorrectlyDespiteGaps() {
        List<DatedValue> v = new ArrayList<>();
        // 80 kg falling 0.5 kg/week, weighed only on some days.
        for (int d = 27; d >= 0; d--) {
            if (d % 3 == 1) {
                continue;
            }
            v.add(new DatedValue(TODAY.minusDays(d), 80 - (27 - d) * 0.5 / 7));
        }
        WeightTrend.Result r = WeightTrend.compute(v, TODAY);
        assertThat(r.hasRate()).isTrue();
        assertThat(r.weeklyChangeKg().doubleValue()).isCloseTo(-0.5, within(0.01));
        assertThat(r.weeklyChangePct().doubleValue()).isCloseTo(-0.63, within(0.05));
    }

    @Test
    void oneHeavyDayMovesTheTrendOnlyALittle() {
        List<DatedValue> v = new ArrayList<>();
        for (int d = 10; d >= 1; d--) {
            v.add(new DatedValue(TODAY.minusDays(d), 70));
        }
        v.add(new DatedValue(TODAY, 72)); // salty dinner
        WeightTrend.Result r = WeightTrend.compute(v, TODAY);
        assertThat(r.latestTrendKg().doubleValue()).isCloseTo(70.2, within(0.01));
    }

    @Test
    void aLongGapCatchesUpWithTheNewWeight() {
        List<DatedValue> v = List.of(new DatedValue(TODAY.minusDays(30), 80), new DatedValue(TODAY, 76));
        WeightTrend.Result r = WeightTrend.compute(v, TODAY);
        // After 30 days the smoothing has mostly caught up: 1 - 0.9^30 = 96%.
        assertThat(r.latestTrendKg().doubleValue()).isCloseTo(76.17, within(0.01));
    }

    @Test
    void tooFewWeighInsGiveNoRate() {
        List<DatedValue> v = List.of(new DatedValue(TODAY.minusDays(10), 80), new DatedValue(TODAY.minusDays(5), 79.5),
                new DatedValue(TODAY, 79));
        WeightTrend.Result r = WeightTrend.compute(v, TODAY);
        assertThat(r.hasRate()).isFalse();
        assertThat(r.weighInsInWindow()).isEqualTo(3);
    }

    @Test
    void weighInsAfterTheReferenceDayAreIgnored() {
        List<DatedValue> v = List.of(new DatedValue(TODAY, 80), new DatedValue(TODAY.plusDays(1), 90));
        assertThat(WeightTrend.compute(v, TODAY).latestTrendKg().doubleValue()).isEqualTo(80.0);
    }

    @Test
    void waistChangeNeedsTwoMeasurementsTwoWeeksApart() {
        assertThat(MeasurementTrend.compute(List.of(new DatedValue(TODAY.minusDays(7), 90),
                new DatedValue(TODAY, 89)), TODAY).change4wCm()).isNull();
        MeasurementTrend.Result r = MeasurementTrend.compute(List.of(new DatedValue(TODAY.minusDays(28), 90),
                new DatedValue(TODAY.minusDays(14), 89.5), new DatedValue(TODAY, 89)), TODAY);
        assertThat(r.change4wCm().doubleValue()).isEqualTo(-1.0);
        assertThat(r.latestCm().doubleValue()).isEqualTo(89.0);
    }
}
