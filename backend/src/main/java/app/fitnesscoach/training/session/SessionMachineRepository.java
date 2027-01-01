package app.fitnesscoach.training.session;

import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

public interface SessionMachineRepository extends JpaRepository<SessionMachine, UUID> {

    Optional<SessionMachine> findBySessionIdAndExerciseId(UUID sessionId, String exerciseId);
}
