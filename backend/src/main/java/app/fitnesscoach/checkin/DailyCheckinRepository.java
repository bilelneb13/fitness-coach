package app.fitnesscoach.checkin;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;

public interface DailyCheckinRepository extends JpaRepository<DailyCheckin, UUID> {

    Optional<DailyCheckin> findByMemberIdAndDate(UUID memberId, LocalDate date);

    /** Creates the day's row if missing. Safe when two taps arrive at the same time. */
    @Modifying
    @Query(nativeQuery = true, value = """
            INSERT INTO daily_checkins (id, member_id, checkin_date, creatine, updated_at)
            VALUES (gen_random_uuid(), :memberId, :date, FALSE, now())
            ON CONFLICT (member_id, checkin_date) DO NOTHING
            """)
    void ensureExists(UUID memberId, LocalDate date);

    List<DailyCheckin> findByMemberIdAndDateBetweenOrderByDateDesc(UUID memberId, LocalDate from, LocalDate to);
}
