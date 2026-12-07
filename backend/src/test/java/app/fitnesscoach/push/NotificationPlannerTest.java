package app.fitnesscoach.push;

import static org.assertj.core.api.Assertions.assertThat;

import app.fitnesscoach.life.LifeEventKind;
import app.fitnesscoach.member.CoachTone;
import app.fitnesscoach.training.session.NeverMissTwice;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import org.junit.jupiter.api.Test;

class NotificationPlannerTest {

    private static final UUID LAST = UUID.fromString("00000000-0000-0000-0000-000000000001");

    /** Monday 7 Dec 2026, defaults: 07:45 morning, 20:00 evening, quiet 21:30 to 07:30. */
    private static NotificationPlanner.Context ctx(LocalDateTime now) {
        return new NotificationPlanner.Context(now, "Sam", CoachTone.DIRECT, LocalTime.of(7, 45), LocalTime.of(20, 0),
                LocalTime.of(21, 30), LocalTime.of(7, 30), 0, Set.of(), "Upper A", 1, 4, "Chicken rice", "Chili",
                8000, false, true, NeverMissTwice.State.ON_TRACK, NeverMissTwice.State.ON_TRACK, LAST, 0, null);
    }

    private static NotificationPlanner.Context with(NotificationPlanner.Context c, int sentToday, Set<String> keys,
                                                    NeverMissTwice.State mobility, LifeEventKind event,
                                                    boolean checkinDone, boolean creatineDue) {
        return new NotificationPlanner.Context(c.now(), c.name(), c.tone(), c.morningAt(), c.eveningAt(),
                c.quietStart(), c.quietEnd(), sentToday, keys, c.nextSession(), c.sessionsThisWeek(),
                c.sessionsPlanned(), c.lunch(), c.dinner(), c.stepTarget(), checkinDone, creatineDue, mobility,
                c.cardio(), c.lastSessionId(), c.pendingProposals(), event);
    }

    private static List<NotificationKind> kinds(NotificationPlanner.Context c) {
        return NotificationPlanner.due(c).stream().map(NotificationPlanner.Planned::kind).toList();
    }

    @Test
    void morningPlanInsideItsWindowOnly() {
        assertThat(kinds(ctx(LocalDateTime.of(2026, 12, 7, 7, 40)))).isEmpty();
        List<NotificationPlanner.Planned> due = NotificationPlanner.due(ctx(LocalDateTime.of(2026, 12, 7, 7, 50)));
        assertThat(due).hasSize(1);
        assertThat(due.getFirst().body()).isEqualTo("Next session: Upper A (1 of 4 this week). Lunch: Chicken rice. "
                + "Dinner: Chili.");
        assertThat(due.getFirst().dedupeKey()).isEqualTo("morning:2026-12-07");
        // missed window: skipped, not sent late
        assertThat(kinds(ctx(LocalDateTime.of(2026, 12, 7, 9, 0)))).isEmpty();
    }

    @Test
    void alreadySentIsNotSentAgain() {
        var c = with(ctx(LocalDateTime.of(2026, 12, 7, 7, 50)), 1, Set.of("morning:2026-12-07"),
                NeverMissTwice.State.ON_TRACK, null, false, true);
        assertThat(kinds(c)).isEmpty();
    }

    @Test
    void eveningNudgeOnlyWhenSomethingIsMissing() {
        LocalDateTime evening = LocalDateTime.of(2026, 12, 7, 20, 10);
        assertThat(kinds(ctx(evening))).containsExactly(NotificationKind.EVENING_NUDGE);
        assertThat(NotificationPlanner.due(ctx(evening)).getFirst().body())
                .isEqualTo("Missing today: your check-in (sleep and steps) and creatine.");
        var done = with(ctx(evening), 1, Set.of(), NeverMissTwice.State.ON_TRACK, null, true, false);
        assertThat(kinds(done)).isEmpty();
    }

    @Test
    void quietHoursWrapPastMidnight() {
        LocalTime start = LocalTime.of(21, 30);
        LocalTime end = LocalTime.of(7, 30);
        assertThat(NotificationPlanner.inQuietHours(LocalTime.of(23, 0), start, end)).isTrue();
        assertThat(NotificationPlanner.inQuietHours(LocalTime.of(3, 0), start, end)).isTrue();
        assertThat(NotificationPlanner.inQuietHours(LocalTime.of(7, 30), start, end)).isFalse();
        assertThat(NotificationPlanner.inQuietHours(LocalTime.of(12, 0), start, end)).isFalse();
        assertThat(NotificationPlanner.inQuietHours(LocalTime.of(13, 0), LocalTime.of(12, 0), LocalTime.of(14, 0)))
                .isTrue();
        assertThat(NotificationPlanner.inQuietHours(LocalTime.of(3, 0), end, end)).isFalse();
    }

    @Test
    void windowWorksAcrossMidnight() {
        assertThat(NotificationPlanner.inWindow(LocalTime.of(0, 10), LocalTime.of(23, 30))).isTrue();
        assertThat(NotificationPlanner.inWindow(LocalTime.of(0, 40), LocalTime.of(23, 30))).isFalse();
        assertThat(NotificationPlanner.inWindow(LocalTime.of(23, 29), LocalTime.of(23, 30))).isFalse();
    }

    @Test
    void neverMissTwiceOncePerSessionAndPausedWhileIll() {
        LocalDateTime noon = LocalDateTime.of(2026, 12, 7, 12, 0);
        var missed = with(ctx(noon), 0, Set.of(), NeverMissTwice.State.MISSED_TWICE, null, false, true);
        var due = NotificationPlanner.due(missed);
        assertThat(due).extracting(NotificationPlanner.Planned::kind).containsExactly(NotificationKind.NEVER_MISS_TWICE);
        assertThat(due.getFirst().dedupeKey()).isEqualTo("nmt:" + LAST);
        assertThat(due.getFirst().body()).contains("Warm-up missed twice");

        var sent = with(ctx(noon), 1, Set.of("nmt:" + LAST), NeverMissTwice.State.MISSED_TWICE, null, false, true);
        assertThat(kinds(sent)).isEmpty();
        var ill = with(ctx(noon), 0, Set.of(), NeverMissTwice.State.MISSED_TWICE, LifeEventKind.ILLNESS, false, true);
        assertThat(kinds(ill)).isEmpty();
    }

    @Test
    void illnessReplacesMorningPlanAndSkipsEveningNudge() {
        var morning = with(ctx(LocalDateTime.of(2026, 12, 7, 7, 50)), 0, Set.of(), NeverMissTwice.State.ON_TRACK,
                LifeEventKind.ILLNESS, false, true);
        assertThat(NotificationPlanner.due(morning).getFirst().body()).startsWith("Rest day while you're ill");
        var evening = with(ctx(LocalDateTime.of(2026, 12, 7, 20, 5)), 0, Set.of(), NeverMissTwice.State.ON_TRACK,
                LifeEventKind.TRAVEL, false, true);
        assertThat(kinds(evening)).isEmpty();
    }

    @Test
    void dailyCapKeepsTheMostImportant() {
        // Sunday 18:00, with evening moved to 18:00 too and a never-miss-twice pending
        LocalDateTime sunday = LocalDateTime.of(2026, 12, 13, 18, 5);
        var base = ctx(sunday);
        var c = new NotificationPlanner.Context(sunday, "Sam", CoachTone.SUPPORTIVE, LocalTime.of(18, 0),
                LocalTime.of(18, 0), base.quietStart(), base.quietEnd(), 0, Set.of(), "Upper A", 1, 4, null, null,
                8000, false, true, NeverMissTwice.State.MISSED_TWICE, NeverMissTwice.State.ON_TRACK, LAST, 2, null);
        assertThat(kinds(c)).containsExactly(NotificationKind.WEEKLY_CHECKIN, NotificationKind.NEVER_MISS_TWICE,
                NotificationKind.MORNING_PLAN);
        assertThat(NotificationPlanner.due(c).getFirst().body()).isEqualTo("Your week in numbers is ready. "
                + "2 changes to accept or decline.");
        var twoSent = new NotificationPlanner.Context(sunday, "Sam", CoachTone.SUPPORTIVE, LocalTime.of(18, 0),
                LocalTime.of(18, 0), base.quietStart(), base.quietEnd(), 2, Set.of(), "Upper A", 1, 4, null, null,
                8000, false, true, NeverMissTwice.State.MISSED_TWICE, NeverMissTwice.State.ON_TRACK, LAST, 0, null);
        assertThat(kinds(twoSent)).containsExactly(NotificationKind.WEEKLY_CHECKIN);
    }

    @Test
    void toneChangesTheWords() {
        LocalDateTime evening = LocalDateTime.of(2026, 12, 7, 20, 10);
        var base = ctx(evening);
        for (CoachTone tone : CoachTone.values()) {
            var c = new NotificationPlanner.Context(evening, "Sam", tone, base.morningAt(), base.eveningAt(),
                    base.quietStart(), base.quietEnd(), 0, Set.of(), null, 0, null, null, null, 8000, true, true,
                    NeverMissTwice.State.ON_TRACK, NeverMissTwice.State.ON_TRACK, null, 0, null);
            String body = NotificationPlanner.due(c).getFirst().body();
            assertThat(body).contains("creatine");
            switch (tone) {
                case SUPPORTIVE -> assertThat(body).startsWith("Quick one before bed");
                case DIRECT -> assertThat(body).startsWith("Missing today");
                case TOUGH_LOVE -> assertThat(body).startsWith("You skipped");
            }
        }
    }
}
