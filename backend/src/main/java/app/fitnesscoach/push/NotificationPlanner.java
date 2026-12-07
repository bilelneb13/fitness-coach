package app.fitnesscoach.push;

import app.fitnesscoach.life.LifeEventKind;
import app.fitnesscoach.member.CoachTone;
import app.fitnesscoach.training.session.NeverMissTwice;
import java.time.DayOfWeek;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Set;
import java.util.UUID;

/**
 * Decides which notifications are due for one person right now. Deterministic and tested.
 * <ul>
 *   <li>At most {@value #DAILY_CAP} a day, never in quiet hours. A missed window is skipped, not sent late.</li>
 *   <li>Morning: the plan for the day. Evening: a nudge only if the check-in or creatine is missing.</li>
 *   <li>Never miss twice: once per streak of two misses. Sunday: the weekly check-in.</li>
 *   <li>While ill or travelling the morning plan is replaced by a lighter message; nudges are skipped.</li>
 * </ul>
 */
public final class NotificationPlanner {

    public static final int DAILY_CAP = 3;
    /** How long after its time a notification may still go out (the scheduler runs every few minutes). */
    static final int WINDOW_MINUTES = 60;
    static final LocalTime WEEKLY_AT = LocalTime.of(18, 0);

    public record Context(LocalDateTime now, String name, CoachTone tone, LocalTime morningAt, LocalTime eveningAt,
                          LocalTime quietStart, LocalTime quietEnd, int sentToday, Set<String> sentKeys,
                          String nextSession, int sessionsThisWeek, Integer sessionsPlanned, String lunch,
                          String dinner, int stepTarget, boolean checkinDone, boolean creatineDue,
                          NeverMissTwice.State mobility, NeverMissTwice.State cardio, UUID lastSessionId,
                          long pendingProposals, LifeEventKind activeEvent) {
    }

    public record Planned(NotificationKind kind, String dedupeKey, String title, String body, String url) {
    }

    private NotificationPlanner() {
    }

    public static List<Planned> due(Context c) {
        if (inQuietHours(c.now().toLocalTime(), c.quietStart(), c.quietEnd())) {
            return List.of();
        }
        String date = c.now().toLocalDate().toString();
        List<Planned> out = new ArrayList<>();

        if (c.now().getDayOfWeek() == DayOfWeek.SUNDAY && inWindow(c.now().toLocalTime(), WEEKLY_AT)) {
            add(c, out, new Planned(NotificationKind.WEEKLY_CHECKIN, "weekly:" + date, "Weekly check-in",
                    weekly(c), "/?tab=progress"));
        }
        boolean paused = c.activeEvent() == LifeEventKind.ILLNESS || c.activeEvent() == LifeEventKind.TRAVEL;
        boolean missedTwice = c.mobility() == NeverMissTwice.State.MISSED_TWICE
                || c.cardio() == NeverMissTwice.State.MISSED_TWICE;
        if (missedTwice && !paused && c.lastSessionId() != null
                && !c.now().toLocalTime().isBefore(c.morningAt())) {
            add(c, out, new Planned(NotificationKind.NEVER_MISS_TWICE, "nmt:" + c.lastSessionId(), "Never miss twice",
                    neverMissTwice(c), "/?tab=train"));
        }
        if (inWindow(c.now().toLocalTime(), c.morningAt())) {
            add(c, out, new Planned(NotificationKind.MORNING_PLAN, "morning:" + date, "Today", morning(c), "/"));
        }
        if (inWindow(c.now().toLocalTime(), c.eveningAt()) && !paused && (!c.checkinDone() || c.creatineDue())) {
            add(c, out, new Planned(NotificationKind.EVENING_NUDGE, "evening:" + date, "Before bed", evening(c), "/"));
        }
        out.sort(Comparator.comparing(Planned::kind));
        int room = Math.max(0, DAILY_CAP - c.sentToday());
        return out.subList(0, Math.min(room, out.size()));
    }

    private static void add(Context c, List<Planned> out, Planned p) {
        if (!c.sentKeys().contains(p.dedupeKey())) {
            out.add(p);
        }
    }

    static boolean inWindow(LocalTime now, LocalTime at) {
        int minutes = Math.floorMod(now.toSecondOfDay() - at.toSecondOfDay(), 24 * 3600) / 60;
        return minutes < WINDOW_MINUTES;
    }

    /** Quiet hours may wrap past midnight (21:30 to 07:30). */
    static boolean inQuietHours(LocalTime now, LocalTime start, LocalTime end) {
        if (start.equals(end)) {
            return false;
        }
        return start.isBefore(end) ? !now.isBefore(start) && now.isBefore(end)
                : !now.isBefore(start) || now.isBefore(end);
    }

    static String morning(Context c) {
        if (c.activeEvent() == LifeEventKind.ILLNESS) {
            return switch (c.tone()) {
                case SUPPORTIVE -> "Rest today, %s. Eat at maintenance, drink plenty, and let your body recover."
                        .formatted(c.name());
                case DIRECT -> "Rest day while you're ill. Maintenance calories, fluids, sleep.";
                case TOUGH_LOVE -> "You're ill: resting is the job today. No heroics.";
            };
        }
        String meals = meals(c);
        if (c.activeEvent() == LifeEventKind.TRAVEL) {
            return "Reduced plan: a short session if you can, protein at every meal, and your steps." + meals;
        }
        String training;
        boolean weekDone = c.sessionsPlanned() != null && c.sessionsThisWeek() >= c.sessionsPlanned();
        if (c.nextSession() == null || weekDone) {
            training = weekDone ? "Week's sessions done. Get your %,d steps in.".formatted(c.stepTarget())
                    : "Get your %,d steps in.".formatted(c.stepTarget());
        } else {
            String count = c.sessionsPlanned() == null ? ""
                    : " (%d of %d this week)".formatted(c.sessionsThisWeek(), c.sessionsPlanned());
            training = switch (c.tone()) {
                case SUPPORTIVE -> "Good morning %s! Next session: %s%s.".formatted(c.name(), c.nextSession(), count);
                case DIRECT -> "Next session: %s%s.".formatted(c.nextSession(), count);
                case TOUGH_LOVE -> "%s is waiting%s. Get it done.".formatted(c.nextSession(), count);
            };
        }
        return training + meals;
    }

    private static String meals(Context c) {
        StringBuilder b = new StringBuilder();
        if (c.lunch() != null) {
            b.append(" Lunch: ").append(c.lunch()).append('.');
        }
        if (c.dinner() != null) {
            b.append(" Dinner: ").append(c.dinner()).append('.');
        }
        return b.toString();
    }

    static String evening(Context c) {
        List<String> missing = new ArrayList<>();
        if (!c.checkinDone()) {
            missing.add("your check-in (sleep and steps)");
        }
        if (c.creatineDue()) {
            missing.add("creatine");
        }
        String what = String.join(" and ", missing);
        return switch (c.tone()) {
            case SUPPORTIVE -> "Quick one before bed: %s. Ten seconds and you're done.".formatted(what);
            case DIRECT -> "Missing today: %s.".formatted(what);
            case TOUGH_LOVE -> "You skipped %s today. Fix it now.".formatted(what);
        };
    }

    static String neverMissTwice(Context c) {
        String block = c.mobility() == NeverMissTwice.State.MISSED_TWICE ? "warm-up" : "cardio finisher";
        String minimum = block.equals("warm-up") ? "3 minutes" : "5 easy minutes";
        return switch (c.tone()) {
            case SUPPORTIVE -> "Your %s slipped twice. Next session opens with it, and %s counts.".formatted(block, minimum);
            case DIRECT -> "%s missed twice in a row. Next session starts with it; minimum %s."
                    .formatted(capitalize(block), minimum);
            case TOUGH_LOVE -> "Two %s skips in a row. Not a third: %s, first thing next session.".formatted(block, minimum);
        };
    }

    static String weekly(Context c) {
        String base = "Your week in numbers is ready.";
        if (c.pendingProposals() > 0) {
            base += c.pendingProposals() == 1 ? " One change to accept or decline." : " %d changes to accept or decline."
                    .formatted(c.pendingProposals());
        }
        return base;
    }

    private static String capitalize(String s) {
        return Character.toUpperCase(s.charAt(0)) + s.substring(1);
    }
}
