package app.fitnesscoach.food.shopping;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

public interface ShoppingCheckRepository extends JpaRepository<ShoppingCheck, UUID> {

    List<ShoppingCheck> findByHouseholdIdAndWeekStart(UUID householdId, LocalDate weekStart);

    Optional<ShoppingCheck> findByHouseholdIdAndWeekStartAndItemKey(UUID householdId, LocalDate weekStart,
                                                                     String itemKey);
}
