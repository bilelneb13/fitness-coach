package app.fitnesscoach.training.session;

import java.time.LocalDate;
import java.util.List;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

public interface TogetherSessionRepository extends JpaRepository<TogetherSession, UUID> {

    List<TogetherSession> findByHouseholdIdAndDate(UUID householdId, LocalDate date);
}
