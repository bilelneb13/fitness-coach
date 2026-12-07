package app.fitnesscoach.training.session;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

public interface WorkoutSessionRepository extends JpaRepository<WorkoutSession, UUID> {

    Optional<WorkoutSession> findFirstByMemberIdAndFinishedAtIsNullOrderByStartedAtDesc(UUID memberId);

    List<WorkoutSession> findByMemberIdAndFinishedAtIsNotNullOrderByDateDescFinishedAtDesc(UUID memberId);

    List<WorkoutSession> findByMemberIdAndDateBetweenOrderByDateDescStartedAtDesc(UUID memberId, LocalDate from,
                                                                                   LocalDate to);

    List<WorkoutSession> findByTogetherId(UUID togetherId);
}
