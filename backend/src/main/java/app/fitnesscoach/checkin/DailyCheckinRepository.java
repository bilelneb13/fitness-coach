package app.fitnesscoach.checkin;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

public interface DailyCheckinRepository extends JpaRepository<DailyCheckin, UUID> {

    Optional<DailyCheckin> findByMemberIdAndDate(UUID memberId, LocalDate date);

    List<DailyCheckin> findByMemberIdAndDateBetweenOrderByDateDesc(UUID memberId, LocalDate from, LocalDate to);
}
