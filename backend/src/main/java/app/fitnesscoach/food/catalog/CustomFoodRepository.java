package app.fitnesscoach.food.catalog;

import java.util.List;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

public interface CustomFoodRepository extends JpaRepository<CustomFood, String> {

    List<CustomFood> findByHouseholdIdOrderByName(UUID householdId);
}
