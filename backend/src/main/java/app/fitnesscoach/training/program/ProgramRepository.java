package app.fitnesscoach.training.program;

import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

public interface ProgramRepository extends JpaRepository<Program, UUID> {

    Optional<Program> findByMemberIdAndActiveTrue(UUID memberId);

    List<Program> findByMemberIdOrderByCreatedAtDesc(UUID memberId);

    @Query("select d from ProgramDay d join fetch d.program where d.id = :dayId")
    Optional<ProgramDay> findDay(UUID dayId);
}
