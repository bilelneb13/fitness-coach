package app.fitnesscoach.life;

import app.fitnesscoach.training.exercise.Equipment;
import app.fitnesscoach.training.exercise.Exercise;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.Function;

/**
 * The structured injury check. Deterministic and tested; the AI only explains the result.
 * <ul>
 *   <li>Red flags send you to a doctor or physio and the area isn't trained until then: pain 7/10 or more, sharp
 *       pain, numbness, tingling or weakness, pain at rest or at night, swelling after a fall or a "pop", or not being
 *       able to put weight on or use the joint.</li>
 *   <li>Otherwise a temporary plan: everything else trains as normal; exercises that load the area use pain-free
 *       swaps or lighter loads (60%, then 80%, then normal over three weeks), following the pain-monitoring rule:
 *       up to 3/10 during exercise is acceptable if it settles by the next morning.</li>
 * </ul>
 */
public final class InjuryTriage {

    public static final int RED_FLAG_PAIN = 7;
    public static final int ACCEPTABLE_PAIN = 3;
    static final int MAX_SWAPS = 2;

    public enum PainType { SHARP, DULL }

    public enum Answer {
        TRAUMA("It started with a fall, an impact or a pop"),
        SWELLING("It's swollen"),
        NUMBNESS("Numbness, tingling or weakness"),
        REST_PAIN("It hurts at rest or wakes me at night"),
        CANT_USE("I can't put weight on it or use it normally");

        private final String label;

        Answer(String label) {
            this.label = label;
        }

        public String label() {
            return label;
        }
    }

    public record Affected(String exerciseId, String exerciseName, List<String> swaps) {
    }

    public record Result(boolean seeProfessional, List<String> redFlags, List<Affected> affected, List<String> plan) {
    }

    private InjuryTriage() {
    }

    public static List<String> redFlags(int pain, PainType type, Set<Answer> answers) {
        List<String> flags = new ArrayList<>();
        if (pain >= RED_FLAG_PAIN) {
            flags.add("Pain of %d/10".formatted(pain));
        }
        if (type == PainType.SHARP) {
            flags.add("Sharp pain");
        }
        if (answers.contains(Answer.NUMBNESS)) {
            flags.add("Numbness, tingling or weakness");
        }
        if (answers.contains(Answer.REST_PAIN)) {
            flags.add("Pain at rest or at night");
        }
        if (answers.contains(Answer.TRAUMA) && answers.contains(Answer.SWELLING)) {
            flags.add("Swelling after a fall, impact or pop");
        }
        if (answers.contains(Answer.CANT_USE)) {
            flags.add("Can't put weight on it or use it normally");
        }
        return flags;
    }

    /**
     * @param programExercises the exercises in the active program, in order
     * @param alternatives     swap candidates for an exercise (same muscle or pattern)
     */
    public static Result triage(BodyArea area, int pain, PainType type, Set<Answer> answers,
                                List<Exercise> programExercises, Function<Exercise, List<Exercise>> alternatives) {
        List<String> flags = redFlags(pain, type, answers);
        boolean professional = !flags.isEmpty();

        Map<String, Affected> affected = new LinkedHashMap<>();
        for (Exercise e : programExercises) {
            if (!area.loads(e) || affected.containsKey(e.id())) {
                continue;
            }
            List<String> swaps = professional ? List.of() : alternatives.apply(e).stream()
                    .filter(a -> !area.loads(a))
                    .sorted(Comparator.comparing((Exercise a) -> !supported(a.equipment())))
                    .limit(MAX_SWAPS).map(Exercise::name).toList();
            affected.put(e.id(), new Affected(e.id(), e.name(), swaps));
        }

        List<String> plan = new ArrayList<>();
        if (professional) {
            plan.add("See a doctor or physio before training your %s again. These signs need a professional look, "
                    .formatted(area.label().toLowerCase()) + "not a workaround.");
            if (!affected.isEmpty()) {
                plan.add("Until then, leave out the exercises below. Everything else can go on if it doesn't hurt.");
            }
        } else {
            plan.add("Everything that doesn't load your %s trains as normal.".formatted(area.label().toLowerCase()));
            if (!affected.isEmpty()) {
                plan.add("For the exercises below, use a swap that doesn't hurt, or the same exercise lighter.");
            }
            plan.add("Week 1: about 60% of your usual weight on those. Week 2: about 80%. Week 3: back to normal if pain "
                    + "stays at 2/10 or less.");
            plan.add("Pain rule: up to %d/10 during an exercise is fine if it settles by the next morning. Above that, stop "
                    .formatted(ACCEPTABLE_PAIN) + "that exercise for the day.");
            plan.add("If it isn't better in 2 weeks, or gets worse, see a physio.");
        }
        return new Result(professional, flags, new ArrayList<>(affected.values()), plan);
    }

    /** Machines and cables guide the movement, so they're usually easier on a sore joint. */
    private static boolean supported(Equipment e) {
        return e == Equipment.MACHINE || e == Equipment.CABLE || e == Equipment.SMITH;
    }
}
