package app.fitnesscoach.life;

import java.util.ArrayList;
import java.util.List;
import java.util.Set;

/**
 * Being ill: calories to maintenance and training paused. The "neck check": with symptoms above the neck only
 * (runny nose, sore throat) and no fever, a light session is fine if you feel up to it; anything below the neck or a
 * fever means rest. Red flags go to a doctor.
 */
public final class IllnessPlan {

    public enum Answer {
        ABOVE_NECK("Runny nose, sore throat or a mild cold"),
        FEVER("Fever"),
        CHEST("Cough, chest tightness or body aches"),
        STOMACH("Stomach bug"),
        BREATHING("Chest pain or trouble breathing"),
        LONG_FEVER("Fever for more than 3 days");

        private final String label;

        Answer(String label) {
            this.label = label;
        }

        public String label() {
            return label;
        }
    }

    public record Result(boolean seeDoctor, List<String> redFlags, boolean lightSessionOk, List<String> plan) {
    }

    private IllnessPlan() {
    }

    public static Result plan(Set<Answer> answers) {
        List<String> flags = new ArrayList<>();
        if (answers.contains(Answer.BREATHING)) {
            flags.add("Chest pain or trouble breathing");
        }
        if (answers.contains(Answer.LONG_FEVER)) {
            flags.add("Fever for more than 3 days");
        }
        boolean belowNeck = answers.contains(Answer.FEVER) || answers.contains(Answer.CHEST)
                || answers.contains(Answer.STOMACH) || !flags.isEmpty();
        boolean light = answers.contains(Answer.ABOVE_NECK) && !belowNeck;

        List<String> plan = new ArrayList<>();
        if (!flags.isEmpty()) {
            plan.add("See a doctor. These signs need a professional, today if breathing is hard.");
        }
        plan.add("Eat at maintenance while you're ill: recovering needs the energy, and a deficit can wait.");
        plan.add(light ? "Symptoms above the neck only and no fever: a light session is fine if you feel up to it "
                + "(half your sets, easy weights, no failure). Otherwise rest."
                : "Training is paused. Rest, drink plenty and sleep.");
        if (answers.contains(Answer.STOMACH)) {
            plan.add("With a stomach bug, fluids and salt come first; eat what you can keep down.");
        }
        plan.add("Coming back: your first session at about 70% of your usual weights, then normal.");
        return new Result(!flags.isEmpty(), flags, light, plan);
    }
}
