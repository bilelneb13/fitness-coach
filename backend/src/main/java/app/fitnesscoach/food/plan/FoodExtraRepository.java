package app.fitnesscoach.food.plan;

import java.time.LocalDate;
import java.util.List;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

public interface FoodExtraRepository extends JpaRepository<FoodExtra, UUID> {

    List<FoodExtra> findByMemberIdAndEatDateOrderByCreatedAt(UUID memberId, LocalDate date);
}
