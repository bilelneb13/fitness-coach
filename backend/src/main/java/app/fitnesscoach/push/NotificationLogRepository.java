package app.fitnesscoach.push;

import java.time.LocalDate;
import java.util.List;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

public interface NotificationLogRepository extends JpaRepository<NotificationLog, UUID> {

    List<NotificationLog> findByMemberIdAndLocalDate(UUID memberId, LocalDate date);

    boolean existsByMemberIdAndDedupeKey(UUID memberId, String dedupeKey);

    List<NotificationLog> findTop20ByMemberIdOrderBySentAtDesc(UUID memberId);
}
