package app.fitnesscoach.food.shopping;

import java.time.LocalDate;
import java.util.List;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

public interface ShoppingExtraRepository extends JpaRepository<ShoppingExtra, UUID> {

    List<ShoppingExtra> findByHouseholdIdAndWeekStartOrderByCreatedAt(UUID householdId, LocalDate weekStart);
}
