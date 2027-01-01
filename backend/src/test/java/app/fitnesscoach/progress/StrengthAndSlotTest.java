package app.fitnesscoach.progress;

import static org.assertj.core.api.Assertions.assertThat;

import app.fitnesscoach.training.session.TimeSlot;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.Test;

class StrengthAndSlotTest {

    private static final LocalDate TODAY = LocalDate.of(2026, 12, 6);

    private static StrengthTrend.LiftSet set(LocalDate date, UUID session, String lift, double kg, int reps) {
        return new StrengthTrend.LiftSet(date, session, lift, BigDecimal.valueOf(kg), reps);
    }

    @Test
    void sessionBestUsesTheStrongestSetAndSkipsHighRepSets() {
        UUID s = UUID.randomUUID();
        List<StrengthTrend.Point> p = StrengthTrend.sessionBests(List.of(
                set(TODAY, s, "squat", 100, 5),   // 116.7
                set(TODAY, s, "squat", 105, 3),   // 115.5
                set(TODAY, s, "squat", 60, 20))); // too many reps to estimate
        assertThat(p).hasSize(1);
        assertThat(p.getFirst().e1rmKg()).isEqualByComparingTo("116.7");
    }

    @Test
    void risingLiftIsUpAndReachesItsReference() {
        List<StrengthTrend.LiftSet> sets = new ArrayList<>();
        for (int w = 0; w < 4; w++) {
            sets.add(set(TODAY.minusDays(21 - w * 7L), UUID.randomUUID(), "bench", 80 + w * 2.5, 5));
        }
        StrengthTrend.Lift l = StrengthTrend.compute("bench", sets, TODAY, new BigDecimal("100"));
        assertThat(l.direction()).isEqualTo(StrengthTrend.Direction.UP);
        assertThat(l.recentBestKg()).isEqualByComparingTo("102.1"); // 87.5 x 5
        assertThat(l.backToReference()).isTrue();
    }

    @Test
    void followsOnlyTheMachineUsedLast() {
        List<StrengthTrend.LiftSet> sets = List.of(
                new StrengthTrend.LiftSet(TODAY.minusDays(14), UUID.randomUUID(), "pulldown", "cybex",
                        BigDecimal.valueOf(90), 8),
                new StrengthTrend.LiftSet(TODAY.minusDays(7), UUID.randomUUID(), "pulldown", "panatta",
                        BigDecimal.valueOf(60), 10));
        StrengthTrend.Lift l = StrengthTrend.compute("pulldown", sets, TODAY, null);
        assertThat(l.points()).hasSize(1);
        assertThat(l.bestKg()).isEqualByComparingTo("80.0");
    }

    @Test
    void flatLiftIsHoldingAndTwoSessionsAreNotEnough() {
        List<StrengthTrend.LiftSet> sets = new ArrayList<>();
        for (int w = 0; w < 4; w++) {
            sets.add(set(TODAY.minusDays(21 - w * 7L), UUID.randomUUID(), "row", 70, 8));
        }
        assertThat(StrengthTrend.compute("row", sets, TODAY, null).direction())
                .isEqualTo(StrengthTrend.Direction.HOLDING);
        assertThat(StrengthTrend.compute("row", sets.subList(0, 2), TODAY, null).direction())
                .isEqualTo(StrengthTrend.Direction.UNKNOWN);
    }

    @Test
    void eveningSessionsStrongerThanTrendWin() {
        List<SlotInsight.Session> sessions = new ArrayList<>();
        List<StrengthTrend.LiftSet> sets = new ArrayList<>();
        // 8 weeks of comeback (+1 kg a week), alternating slots; evenings run 4% above the trend.
        for (int i = 0; i < 8; i++) {
            LocalDate date = TODAY.minusDays(56 - i * 7L);
            boolean evening = i % 2 == 0;
            UUID id = UUID.randomUUID();
            sessions.add(new SlotInsight.Session(id, date, evening ? TimeSlot.EVENING : TimeSlot.FASTED_MORNING));
            double base = 100 + i;
            sets.add(set(date, id, "squat", (evening ? base * 1.04 : base) / (1 + 5 / 30.0), 5));
        }
        SlotInsight.Result r = SlotInsight.compute(sessions, sets);
        assertThat(r.enoughData()).isTrue();
        assertThat(r.best()).isEqualTo(TimeSlot.EVENING);
        assertThat(r.differencePct().doubleValue()).isGreaterThan(2.0);
    }

    @Test
    void comebackAloneDoesNotFavourTheLaterSlot() {
        List<SlotInsight.Session> sessions = new ArrayList<>();
        List<StrengthTrend.LiftSet> sets = new ArrayList<>();
        // First 4 weeks mornings, then 4 weeks evenings, steady +1.5 kg a week: no real slot effect.
        for (int i = 0; i < 8; i++) {
            LocalDate date = TODAY.minusDays(56 - i * 7L);
            UUID id = UUID.randomUUID();
            sessions.add(new SlotInsight.Session(id, date, i < 4 ? TimeSlot.FASTED_MORNING : TimeSlot.EVENING));
            sets.add(set(date, id, "squat", (100 + i * 1.5) / (1 + 5 / 30.0), 5));
        }
        SlotInsight.Result r = SlotInsight.compute(sessions, sets);
        assertThat(r.enoughData()).isTrue();
        assertThat(r.best()).isNull();
    }

    @Test
    void oneSlotOnlyIsNotEnoughData() {
        List<SlotInsight.Session> sessions = new ArrayList<>();
        List<StrengthTrend.LiftSet> sets = new ArrayList<>();
        for (int i = 0; i < 5; i++) {
            UUID id = UUID.randomUUID();
            LocalDate date = TODAY.minusDays(i * 3L);
            sessions.add(new SlotInsight.Session(id, date, TimeSlot.EVENING));
            sets.add(set(date, id, "squat", 100, 5));
        }
        assertThat(SlotInsight.compute(sessions, sets).enoughData()).isFalse();
    }

    @Test
    void poorNightIsShortOrRatedBadly() {
        assertThat(new SleepSummary.Night(TODAY, new BigDecimal("5.5"), 4).poor()).isTrue();
        assertThat(new SleepSummary.Night(TODAY, new BigDecimal("7.5"), 2).poor()).isTrue();
        assertThat(new SleepSummary.Night(TODAY, new BigDecimal("7"), 3).poor()).isFalse();
        SleepSummary.Result r = SleepSummary.compute(List.of(
                new SleepSummary.Night(TODAY, new BigDecimal("5"), 2),
                new SleepSummary.Night(TODAY.minusDays(1), new BigDecimal("7"), 4),
                new SleepSummary.Night(TODAY.minusDays(9), new BigDecimal("8"), 4)), TODAY);
        assertThat(r.poorNights7()).isEqualTo(1);
        assertThat(r.avgHours7()).isEqualByComparingTo("6.0");
        assertThat(r.avgHoursPrevious7()).isEqualByComparingTo("8.0");
    }
}
