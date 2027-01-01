package app.fitnesscoach.training.routine;

import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

public interface RoutineRepository extends JpaRepository<Routine, UUID> {

    Optional<Routine> findByMemberIdAndAreaAndPhase(UUID memberId, Area area, Phase phase);
}
