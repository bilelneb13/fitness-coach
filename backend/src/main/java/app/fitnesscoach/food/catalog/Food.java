package app.fitnesscoach.food.catalog;

import java.math.BigDecimal;
import java.util.List;
import java.util.Set;

/**
 * A food with its values per 100 g, as bought (dry pasta, raw meat) unless the name says cooked.
 *
 * @param gramsPerPiece weight of one piece (an egg, a can, a scoop), or null if the food is not counted in pieces
 * @param pieceName     what one piece is called ("egg", "can", "scoop")
 * @param gramsPerMl    density for liquids measured in ml or spoons; null means 1 g per ml
 */
public record Food(String id, String name, FoodCategory category, BigDecimal kcal, BigDecimal protein,
                   BigDecimal carbs, BigDecimal fat, Set<FoodTag> tags, BigDecimal gramsPerPiece, String pieceName,
                   BigDecimal gramsPerMl, List<String> aliases, boolean custom) {

    public Food {
        tags = Set.copyOf(tags);
        aliases = List.copyOf(aliases);
    }

    public boolean countable() {
        return gramsPerPiece != null && gramsPerPiece.signum() > 0;
    }
}
