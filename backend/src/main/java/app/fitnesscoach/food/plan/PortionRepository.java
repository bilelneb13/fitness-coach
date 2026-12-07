package app.fitnesscoach.food.plan;

import app.fitnesscoach.food.nutrition.MealType;
import java.time.LocalDate;
import java.util.Collection;
import java.util.List;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

public interface PortionRepository extends JpaRepository<Portion, UUID> {

    List<Portion> findByMemberIdAndEatDate(UUID memberId, LocalDate date);

    List<Portion> findByMemberIdInAndEatDateBetween(Collection<UUID> memberIds, LocalDate from, LocalDate to);

    boolean existsByMemberIdAndEatDateAndMeal(UUID memberId, LocalDate date, MealType meal);
}
