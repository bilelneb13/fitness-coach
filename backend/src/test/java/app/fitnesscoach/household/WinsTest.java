package app.fitnesscoach.household;

import static org.assertj.core.api.Assertions.assertThat;

import app.fitnesscoach.progress.StrengthTrend;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import org.junit.jupiter.api.Test;

class WinsTest {

    private static final LocalDate MON = LocalDate.of(2026, 11, 30);

    private static Wins.Session s(LocalDate d) {
        return new Wins.Session(UUID.randomUUID(), d, "Upper A");
    }

    private static StrengthTrend.LiftSet set(LocalDate d, UUID session, double kg, int reps) {
        return new StrengthTrend.LiftSet(d, session, "bench", BigDecimal.valueOf(kg), reps);
    }

    @Test
    void bestsCountOnlyWhenBeatingEveryEarlierSession() {
        List<StrengthTrend.LiftSet> sets = List.of(
                set(MON, UUID.randomUUID(), 80, 5),
                set(MON.plusDays(2), UUID.randomUUID(), 82.5, 5),
                set(MON.plusDays(4), UUID.randomUUID(), 80, 5),
                set(MON.plusDays(7), UUID.randomUUID(), 85, 5));
        var wins = Wins.bests(sets, MON, id -> "Bench press");
        assertThat(wins).extracting(Wins.Win::date).containsExactlyInAnyOrder(MON.plusDays(2), MON.plusDays(7));
        assertThat(wins.getFirst().text()).isEqualTo("set a new best on Bench press");
        // from limits the feed window but earlier sessions still set the bar
        assertThat(Wins.bests(sets, MON.plusDays(5), id -> "Bench")).hasSize(1);
    }

    @Test
    void weekDoneOnTheDayTheTargetIsReached() {
        var finished = List.of(s(MON), s(MON.plusDays(1)), s(MON.plusDays(3)), s(MON.plusDays(4)), s(MON.plusDays(7)));
        var wins = Wins.weeksDone(finished, 4, MON);
        assertThat(wins).singleElement().satisfies(w -> {
            assertThat(w.date()).isEqualTo(MON.plusDays(4));
            assertThat(w.text()).isEqualTo("hit 4/4 sessions this week");
        });
        assertThat(Wins.weeksDone(finished, null, MON)).isEmpty();
    }

    @Test
    void streaksAndMilestones() {
        LocalDate today = LocalDate.of(2026, 12, 7);
        Set<LocalDate> days = new HashSet<>();
        for (int i = 1; i <= 8; i++) {
            days.add(today.minusDays(i));
        }
        assertThat(Wins.streak(days, today)).isEqualTo(8); // today not logged yet: counts to yesterday
        days.add(today);
        assertThat(Wins.streak(days, today)).isEqualTo(9);
        assertThat(Wins.streakMilestones(days, today.minusDays(13), today, "creatine"))
                .singleElement().satisfies(w -> {
                    assertThat(w.date()).isEqualTo(today.minusDays(2));
                    assertThat(w.text()).isEqualTo("reached 7 days of creatine in a row");
                });
        assertThat(Wins.streak(Set.of(today.minusDays(2)), today)).isZero();
    }

    @Test
    void weekStreakCountsFullWeeks() {
        LocalDate today = LocalDate.of(2026, 12, 9); // Wednesday
        LocalDate thisWeek = today.with(java.time.DayOfWeek.MONDAY);
        var finished = List.of(
                s(thisWeek.minusWeeks(1)), s(thisWeek.minusWeeks(1).plusDays(2)),
                s(thisWeek.minusWeeks(2)), s(thisWeek.minusWeeks(2).plusDays(3)),
                s(thisWeek.minusWeeks(3)),
                s(thisWeek));
        assertThat(Wins.weekStreak(finished, 2, today)).isEqualTo(2);
        assertThat(Wins.weekStreak(List.of(s(thisWeek), s(thisWeek.plusDays(1))), 2, today)).isEqualTo(1);
        assertThat(Wins.weekStreak(finished, null, today)).isZero();
    }
}
