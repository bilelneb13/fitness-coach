package app.fitnesscoach.coach;

import app.fitnesscoach.coach.CoachService.Adherence;
import app.fitnesscoach.coach.CoachService.LiftLine;
import app.fitnesscoach.coach.CoachService.WeekStats;
import app.fitnesscoach.member.CoachTone;
import app.fitnesscoach.member.Member;
import app.fitnesscoach.progress.StrengthTrend;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import org.springframework.stereotype.Component;

/**
 * Words for the weekly note. Every number in it was computed in Java and handed over as a fact; the AI only
 * writes sentences around them, in the person's chosen tone. Without an API key (or if the call fails) a
 * template writes a shorter note from the same facts.
 */
@Component
public class CoachNoteWriter {

    static final int MAX_LENGTH = 1200;

    private final CoachWriter writer;

    public CoachNoteWriter(CoachWriter writer) {
        this.writer = writer;
    }

    public record Note(String message, boolean byAi) {
    }

    public Note write(Member me, LocalDate weekStart, WeeklyReview.Result result, WeekStats stats,
                      List<CoachProposal> pending) {
        List<String> facts = facts(me, weekStart, result, stats, pending);
        if (writer.available()) {
            String text = writer.write(systemPrompt(me.getCoachTone()), String.join("\n", facts));
            if (text != null && !text.isBlank()) {
                String clean = text.strip();
                return new Note(clean.length() > MAX_LENGTH ? clean.substring(0, MAX_LENGTH - 1) + "…" : clean, true);
            }
        }
        return new Note(template(me.getCoachTone(), result, stats, pending), false);
    }

    static String systemPrompt(CoachTone tone) {
        return """
                You are the coach inside a personal fitness and nutrition app. Write this person's weekly check-in note.

                Rules:
                - 2 to 4 short sentences of plain text. No markdown, no lists, no emojis, no sign-off.
                - Use only numbers that appear in the facts. Never calculate, round differently or invent a number.
                - Never suggest calorie, macro or program changes beyond the proposals listed in the facts. You may
                  mention a proposal and that it takes one tap to accept or decline.
                - Mention one real win if there is one, the main signal of the week, and one focus for next week.
                - No medical advice. Never comment on how their body looks. If the facts mention pain or illness,
                  suggest seeing a professional.
                - Tone: %s
                """.formatted(switch (tone) {
            case SUPPORTIVE -> "warm and encouraging. Kind about misses, and point to the next small step.";
            case DIRECT -> "plain and brief. Facts first, no fluff, no exclamation marks.";
            case TOUGH_LOVE -> "blunt with high standards. Call out misses plainly, but never insult or shame.";
        });
    }

    static List<String> facts(Member me, LocalDate weekStart, WeeklyReview.Result result, WeekStats stats,
                              List<CoachProposal> pending) {
        List<String> f = new ArrayList<>();
        f.add("Name: " + me.getDisplayName());
        f.add("Week: %s to %s".formatted(weekStart, weekStart.plusDays(6)));
        f.add("Goal: " + me.getGoal().name().toLowerCase().replace('_', ' '));
        f.add("Weight verdict: " + result.headline());
        if (stats.weight().weeklyChangePct() != null) {
            f.add("Weight trend change: %s%% of body weight per week; the goal aims for %s%%".formatted(
                    stats.weight().weeklyChangePct(), stats.weight().band().aimPct()));
        }
        if (stats.waistChange4wCm() != null) {
            f.add("Waist change over 4 weeks: %s cm".formatted(stats.waistChange4wCm()));
        }
        for (LiftLine l : stats.lifts()) {
            if (l.direction() != StrengthTrend.Direction.UNKNOWN) {
                f.add("Lift %s: %s%s".formatted(l.name(), l.direction().name().toLowerCase(),
                        l.change4wPct() == null ? "" : " (%s%% in 4 weeks)".formatted(l.change4wPct())));
            }
            if (l.backToReference()) {
                f.add("Lift %s is back to the pre-break best".formatted(l.name()));
            }
        }
        Adherence a = stats.adherence();
        f.add("Sessions done: %d%s".formatted(a.sessionsDone(),
                a.sessionsPlanned() == null ? "" : " of " + a.sessionsPlanned() + " planned"));
        if (a.sessionsDone() > 0) {
            f.add("Mobility warm-ups done: %d of %d sessions".formatted(a.mobilityDone(), a.sessionsDone()));
        }
        if (a.cardioPlanned() > 0) {
            f.add("Cardio finishers done: %d of %d".formatted(a.cardioDone(), a.cardioPlanned()));
        }
        if (a.mealsPlanned() > 0) {
            f.add("Meals eaten as planned: %d of %d".formatted(a.mealsOnPlan(), a.mealsPlanned()));
        }
        if (a.avgSteps() != null) {
            f.add("Average steps: %d (target %d)".formatted(a.avgSteps(), a.stepTarget()));
        }
        if (a.takesCreatine()) {
            f.add("Creatine taken on %d of 7 days".formatted(a.creatineDays()));
        }
        if (stats.sleep().nightsLogged() > 0) {
            f.add("Sleep: average %s hours, %d poor nights".formatted(stats.sleep().avgHours(),
                    stats.sleep().poorNights()));
        }
        result.notes().forEach(n -> f.add("Coach note: " + n));
        pending.forEach(p -> f.add("Proposal waiting for a tap: " + p.getTitle()));
        return f;
    }

    static String template(CoachTone tone, WeeklyReview.Result result, WeekStats stats, List<CoachProposal> pending) {
        List<String> parts = new ArrayList<>();
        Adherence a = stats.adherence();
        String sessions = a.sessionsPlanned() == null ? "%d sessions done".formatted(a.sessionsDone())
                : "%d of %d sessions done".formatted(a.sessionsDone(), a.sessionsPlanned());
        parts.add(switch (tone) {
            case SUPPORTIVE -> "Week done: %s.".formatted(sessions);
            case DIRECT -> "%s.".formatted(capitalize(sessions));
            case TOUGH_LOVE -> a.sessionsPlanned() != null && a.sessionsDone() < a.sessionsPlanned()
                    ? "%s. Not good enough: protect your sessions next week.".formatted(capitalize(sessions))
                    : "%s. That's the standard.".formatted(capitalize(sessions));
        });
        parts.add(result.headline() + ".");
        if (!result.notes().isEmpty()) {
            parts.add(result.notes().getFirst());
        }
        if (!pending.isEmpty()) {
            parts.add(pending.size() == 1 ? "The coach suggests one change this week." : "The coach suggests %d changes this week.".formatted(pending.size()));
        } else if (tone == CoachTone.SUPPORTIVE) {
            parts.add("Keep going, it's working.");
        }
        return String.join(" ", parts);
    }

    private static String capitalize(String s) {
        return s.isEmpty() ? s : Character.toUpperCase(s.charAt(0)) + s.substring(1);
    }
}
