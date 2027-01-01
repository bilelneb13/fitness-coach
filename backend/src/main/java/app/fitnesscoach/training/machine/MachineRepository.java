package app.fitnesscoach.training.machine;

import java.util.List;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

public interface MachineRepository extends JpaRepository<Machine, UUID> {

    List<Machine> findByHouseholdIdAndExerciseIdOrderByCreatedAt(UUID householdId, String exerciseId);
}
