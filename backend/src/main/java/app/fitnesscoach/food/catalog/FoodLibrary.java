package app.fitnesscoach.food.catalog;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.stereotype.Component;

/** Built-in foods plus the household's own. A household never sees another household's custom foods. */
@Component
public class FoodLibrary {

    private final CustomFoodRepository customFoods;

    public FoodLibrary(CustomFoodRepository customFoods) {
        this.customFoods = customFoods;
    }

    public List<Food> all(UUID householdId) {
        List<Food> out = new ArrayList<>(customFoods.findByHouseholdIdOrderByName(householdId).stream()
                .map(CustomFood::toFood).toList());
        out.addAll(FoodCatalog.all());
        return out;
    }

    public Optional<Food> find(UUID householdId, String id) {
        if (id == null) {
            return Optional.empty();
        }
        Optional<Food> builtIn = FoodCatalog.byId(id);
        if (builtIn.isPresent()) {
            return builtIn;
        }
        return customFoods.findById(id).filter(c -> c.getHouseholdId().equals(householdId)).map(CustomFood::toFood);
    }

    public List<Food> search(UUID householdId, String query, int limit) {
        List<Food> all = all(householdId);
        if (query == null || query.isBlank()) {
            return all.stream().limit(limit).toList();
        }
        String q = FoodNames.normalize(query);
        return all.stream()
                .filter(f -> FoodNames.normalize(f.name()).contains(q)
                        || f.aliases().stream().anyMatch(a -> FoodNames.normalize(a).contains(q)))
                .limit(limit).toList();
    }
}
