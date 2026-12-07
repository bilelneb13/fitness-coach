package app.fitnesscoach.food.plan;

import java.time.LocalDate;
import java.util.List;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

public interface CookRepository extends JpaRepository<Cook, UUID> {

    boolean existsByRecipeId(UUID recipeId);

    List<Cook> findByHouseholdIdAndCookDateBetweenOrderByCookDate(UUID householdId, LocalDate from, LocalDate to);
}
