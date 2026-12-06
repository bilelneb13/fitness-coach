package app.fitnesscoach.checkin;

import static org.assertj.core.api.Assertions.assertThat;

import java.time.LocalDate;
import java.time.LocalTime;
import java.util.Set;
import org.junit.jupiter.api.Test;

class SupplementRulesTest {

    @Test
    void caffeineWithinEightHoursOfBedIsTooLate() {
        LocalTime bed = LocalTime.of(23, 0);
        assertThat(SupplementRules.caffeineTooLate(LocalTime.of(14, 30), bed)).isFalse();
        assertThat(SupplementRules.caffeineTooLate(LocalTime.of(15, 30), bed)).isTrue();
        assertThat(SupplementRules.caffeineTooLate(LocalTime.of(18, 0), LocalTime.of(0, 30))).isTrue();
        assertThat(SupplementRules.caffeineTooLate(LocalTime.of(7, 0), LocalTime.of(0, 30))).isFalse();
    }

    @Test
    void creatineStreakCountsBackFromTodayOrYesterday() {
        LocalDate today = LocalDate.of(2026, 12, 10);
        Set<LocalDate> days = Set.of(today.minusDays(1), today.minusDays(2), today.minusDays(3), today.minusDays(5));
        assertThat(SupplementRules.creatineStreak(days, today)).isEqualTo(3);
        assertThat(SupplementRules.creatineStreak(Set.of(today), today)).isEqualTo(1);
        assertThat(SupplementRules.creatineStreak(Set.of(today.minusDays(2)), today)).isZero();
    }
}
