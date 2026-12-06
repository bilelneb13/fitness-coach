package app.fitnesscoach.body;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

public interface BodyEntryRepository extends JpaRepository<BodyEntry, UUID> {

    Optional<BodyEntry> findByMemberIdAndDate(UUID memberId, LocalDate date);

    List<BodyEntry> findByMemberIdAndDateBetweenOrderByDate(UUID memberId, LocalDate from, LocalDate to);
}
