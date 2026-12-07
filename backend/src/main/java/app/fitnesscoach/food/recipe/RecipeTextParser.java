package app.fitnesscoach.food.recipe;

import app.fitnesscoach.food.catalog.Food;
import app.fitnesscoach.food.catalog.FoodNames;
import app.fitnesscoach.food.catalog.FoodNames.Confidence;
import app.fitnesscoach.food.catalog.Unit;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.text.Normalizer;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Turns pasted ingredient lines ("500 g chicken breast", "2 tbsp olive oil", "3 eggs", "1/2 onion") into
 * quantities, units and library foods. Lines it cannot match are kept so the person can pick the food.
 */
public final class RecipeTextParser {

    public record ParsedLine(String text, String name, BigDecimal quantity, Unit unit, Food food,
                             Confidence confidence, String problem) {
    }

    private static final Map<String, String> VULGAR = Map.of("½", " 1/2", "¼", " 1/4", "¾", " 3/4", "⅓", " 1/3",
            "⅔", " 2/3");

    private static final String NUMBER = "(\\d+\\s+\\d+/\\d+|\\d+/\\d+|\\d+(?:[.,]\\d+)?)";
    private static final Pattern LEADING = Pattern.compile("^" + NUMBER + "(?:\\s*-\\s*\\d+(?:[.,]\\d+)?)?\\s*(.*)$");
    private static final Pattern TRAILING = Pattern.compile("^(.*?)[\\s:,(-]+" + NUMBER + "\\s*([a-z.]+)?\\)?$");
    private static final Pattern UNIT_WORD = Pattern.compile("^([a-z.]+)\\b\\.?\\s*(?:of\\s+|d\\s+|de\\s+)?(.*)$");

    private static final int MAX_PIECES_WITHOUT_UNIT = 20;

    private RecipeTextParser() {
    }

    public static List<ParsedLine> parse(String text, List<Food> library) {
        List<ParsedLine> out = new ArrayList<>();
        for (String raw : text.split("\\R")) {
            String line = raw.replaceFirst("^\\s*[-*•·]+\\s*", "").trim();
            if (!line.isEmpty() && !line.endsWith(":")) {
                out.add(parseLine(line, library));
            }
        }
        return out;
    }

    static ParsedLine parseLine(String line, List<Food> library) {
        String work = line;
        for (var e : VULGAR.entrySet()) {
            work = work.replace(e.getKey(), e.getValue());
        }
        work = ascii(work).replaceAll("(\\d)([a-z])", "$1 $2").replaceAll("\\s+", " ").trim();

        BigDecimal quantity = null;
        Unit unit = null;
        BigDecimal unitFactor = BigDecimal.ONE;
        String name = work;

        Matcher lead = LEADING.matcher(work);
        if (lead.matches()) {
            quantity = number(lead.group(1));
            name = lead.group(2);
            Matcher u = UNIT_WORD.matcher(name);
            if (u.matches()) {
                UnitWord w = unitWord(u.group(1));
                if (w != null) {
                    unit = w.unit;
                    unitFactor = w.factor;
                    name = u.group(2);
                }
            }
        } else {
            Matcher trail = TRAILING.matcher(work);
            if (trail.matches()) {
                UnitWord w = trail.group(3) == null ? null : unitWord(trail.group(3));
                if (trail.group(3) == null || w != null) {
                    name = trail.group(1);
                    quantity = number(trail.group(2));
                    if (w != null) {
                        unit = w.unit;
                        unitFactor = w.factor;
                    }
                }
            }
        }
        name = name.replaceAll("^(x|of)\\s+", "").replaceAll("\\s*,.*$", "").trim();
        if (quantity != null) {
            quantity = quantity.multiply(unitFactor);
        }

        FoodNames.Match match = FoodNames.match(name, library);
        Food food = match.food();
        String problem = null;
        if (food == null) {
            problem = "No match in the food table: pick the food or add it as a custom food";
        } else if (quantity == null) {
            if (food.kcal().signum() == 0) {
                quantity = BigDecimal.ZERO; // salt, spices: no quantity needed
                unit = Unit.G;
            } else {
                problem = "Add a quantity";
            }
        } else if (unit == null) {
            unit = food.countable() && quantity.compareTo(BigDecimal.valueOf(MAX_PIECES_WITHOUT_UNIT)) <= 0
                    ? Unit.PIECE : Unit.G;
        } else if (unit == Unit.PIECE && !food.countable()) {
            problem = food.name() + " is not counted in pieces: give grams instead";
        }
        if (quantity == null) {
            quantity = BigDecimal.ZERO;
        }
        if (unit == null) {
            unit = Unit.G;
        }
        return new ParsedLine(line, name, quantity.stripTrailingZeros(), unit, food, match.confidence(), problem);
    }

    private record UnitWord(Unit unit, BigDecimal factor) {
    }

    private static UnitWord unitWord(String word) {
        String w = word.replace(".", "");
        return switch (w) {
            case "g", "gr", "gram", "grams", "gramme", "grammes" -> new UnitWord(Unit.G, BigDecimal.ONE);
            case "kg", "kilo", "kilos" -> new UnitWord(Unit.KG, BigDecimal.ONE);
            case "ml" -> new UnitWord(Unit.ML, BigDecimal.ONE);
            case "cl" -> new UnitWord(Unit.ML, BigDecimal.TEN);
            case "dl" -> new UnitWord(Unit.ML, BigDecimal.valueOf(100));
            case "l", "litre", "litres", "liter", "liters" -> new UnitWord(Unit.L, BigDecimal.ONE);
            case "tsp", "teaspoon", "teaspoons", "cc", "cac" -> new UnitWord(Unit.TSP, BigDecimal.ONE);
            case "tbsp", "tbs", "tablespoon", "tablespoons", "cs", "cas", "tbsps" -> new UnitWord(Unit.TBSP,
                    BigDecimal.ONE);
            case "cup", "cups" -> new UnitWord(Unit.CUP, BigDecimal.ONE);
            case "piece", "pieces", "pc", "pcs", "slice", "slices", "can", "cans", "tin", "tins", "scoop", "scoops",
                 "clove", "cloves", "ball", "balls", "head", "heads", "x", "tranche", "tranches", "boite",
                 "boites", "gousse", "gousses" -> new UnitWord(Unit.PIECE, BigDecimal.ONE);
            default -> null;
        };
    }

    private static BigDecimal number(String s) {
        String t = s.trim().replace(',', '.');
        if (t.contains(" ")) {
            String[] parts = t.split("\\s+");
            return number(parts[0]).add(number(parts[1]));
        }
        if (t.contains("/")) {
            String[] parts = t.split("/");
            BigDecimal den = new BigDecimal(parts[1]);
            if (den.signum() == 0) {
                return BigDecimal.ZERO;
            }
            return new BigDecimal(parts[0]).divide(den, 3, RoundingMode.HALF_UP);
        }
        return new BigDecimal(t);
    }

    private static String ascii(String s) {
        return Normalizer.normalize(s, Normalizer.Form.NFD).replaceAll("\\p{M}", "").toLowerCase(Locale.ROOT);
    }
}
