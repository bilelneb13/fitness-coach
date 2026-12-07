package app.fitnesscoach.coach;

import java.time.LocalDate;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

public interface WeeklyNoteRepository extends JpaRepository<WeeklyNote, UUID> {

    Optional<WeeklyNote> findByMemberIdAndWeekStart(UUID memberId, LocalDate weekStart);
}
