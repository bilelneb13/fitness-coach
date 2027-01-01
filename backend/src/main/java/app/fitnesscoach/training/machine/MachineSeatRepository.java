package app.fitnesscoach.training.machine;

import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

public interface MachineSeatRepository extends JpaRepository<MachineSeat, UUID> {

    Optional<MachineSeat> findByMachineIdAndMemberId(UUID machineId, UUID memberId);
}
