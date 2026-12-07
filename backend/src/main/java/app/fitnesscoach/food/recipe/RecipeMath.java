package app.fitnesscoach.food.recipe;

import app.fitnesscoach.food.catalog.Food;
import app.fitnesscoach.food.catalog.Unit;
import app.fitnesscoach.food.nutrition.Macros;
import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;

/** Grams and macros of each line and of the whole pot. Deterministic: the AI never does this math. */
public final class RecipeMath {

    /** One ingredient line resolved against the library (food may be null). */
    public record Line(Food food, BigDecimal quantity, Unit unit, String label) {
    }

    public record LineResult(Line line, BigDecimal grams, Macros macros, String problem) {
    }

    public record Result(List<LineResult> lines, Macros total, BigDecimal totalGrams, int unresolved) {
    }

    private RecipeMath() {
    }

    public static Result compute(List<Line> lines) {
        List<LineResult> out = new ArrayList<>();
        Macros total = Macros.ZERO;
        BigDecimal grams = BigDecimal.ZERO;
        int unresolved = 0;
        for (Line l : lines) {
            if (l.food() == null) {
                out.add(new LineResult(l, null, Macros.ZERO, "Not matched to a food: counts as zero"));
                unresolved++;
                continue;
            }
            BigDecimal g;
            try {
                g = l.unit().toGrams(l.food(), l.quantity());
            } catch (IllegalArgumentException e) {
                out.add(new LineResult(l, null, Macros.ZERO, e.getMessage()));
                unresolved++;
                continue;
            }
            Macros m = Macros.of(l.food(), g);
            out.add(new LineResult(l, g, m.rounded(), null));
            total = total.plus(m);
            grams = grams.add(g);
        }
        return new Result(out, total, grams, unresolved);
    }
}
