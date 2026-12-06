package app.fitnesscoach.training.session;

import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

public interface SessionSwapRepository extends JpaRepository<SessionSwap, UUID> {

    List<SessionSwap> findBySessionId(UUID sessionId);

    Optional<SessionSwap> findBySessionIdAndSlotId(UUID sessionId, UUID slotId);
}
