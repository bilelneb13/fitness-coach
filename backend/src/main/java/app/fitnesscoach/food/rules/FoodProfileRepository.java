package app.fitnesscoach.food.rules;

import java.util.Collection;
import java.util.List;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

public interface FoodProfileRepository extends JpaRepository<FoodProfile, UUID> {

    List<FoodProfile> findByMemberIdIn(Collection<UUID> memberIds);
}
