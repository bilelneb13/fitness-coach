package app.fitnesscoach.food.recipe;

import java.util.List;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

public interface RecipeRepository extends JpaRepository<Recipe, UUID> {

    List<Recipe> findByHouseholdIdOrderByName(UUID householdId);
}
