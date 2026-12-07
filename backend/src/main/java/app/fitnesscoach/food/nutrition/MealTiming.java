package app.fitnesscoach.food.nutrition;

import app.fitnesscoach.training.session.TimeSlot;
import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/**
 * Meal advice around the training slot (spec: "Training time and breakfast"). Daily calories decide fat loss,
 * so timing is about training well and getting protein in, never about fasting for its own sake.
 */
public final class MealTiming {

    /** Protein per meal that maximises muscle protein synthesis for most adults: about 0.4 g/kg, 30-40 g. */
    public static final BigDecimal PROTEIN_PER_MEAL = new BigDecimal("30");

    public record Tip(MealType meal, String text, boolean lowProtein) {
    }

    private MealTiming() {
    }

    /**
     * @param slot          the slot of today's session, or the usual slot when no session is logged yet
     * @param trained       true when a session is logged for that day
     * @param proteinByMeal planned protein per meal of the day (missing meal = nothing planned)
     */
    public static List<Tip> tips(TimeSlot slot, boolean trained, Map<MealType, BigDecimal> proteinByMeal) {
        if (slot == null) {
            return List.of();
        }
        String when = trained ? "You trained" : "If you train today";
        List<Tip> out = new ArrayList<>();
        switch (slot) {
            case FASTED_MORNING -> {
                boolean low = low(proteinByMeal, MealType.BREAKFAST);
                out.add(new Tip(MealType.BREAKFAST, when + " fasted: make breakfast right after the session "
                        + "protein-rich, 30-40 g of protein." + (low ? " The planned breakfast is short on protein."
                        : ""), low));
            }
            case AFTER_BREAKFAST -> out.add(new Tip(MealType.BREAKFAST, when + " after breakfast: eat it 1-2 hours "
                    + "before, with carbs and some protein, light on fat and fibre so it sits well.", false));
            case EVENING -> {
                out.add(new Tip(MealType.LUNCH, when + " in the evening: have a moderate meal or a snack 2-3 hours "
                        + "before the session.", false));
                boolean low = low(proteinByMeal, MealType.DINNER);
                out.add(new Tip(MealType.DINNER, "Dinner after training: aim for 30-40 g of protein."
                        + (low ? " The planned dinner is short on protein." : ""), low));
            }
        }
        return out;
    }

    private static boolean low(Map<MealType, BigDecimal> proteinByMeal, MealType meal) {
        BigDecimal p = proteinByMeal.get(meal);
        return p == null || p.compareTo(PROTEIN_PER_MEAL) < 0;
    }
}
