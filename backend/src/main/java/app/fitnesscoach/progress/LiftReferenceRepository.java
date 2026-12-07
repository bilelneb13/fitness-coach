package app.fitnesscoach.progress;

import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

public interface LiftReferenceRepository extends JpaRepository<LiftReference, UUID> {

    List<LiftReference> findByMemberId(UUID memberId);

    Optional<LiftReference> findByMemberIdAndExerciseId(UUID memberId, String exerciseId);
}
