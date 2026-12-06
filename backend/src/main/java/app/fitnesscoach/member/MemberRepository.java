package app.fitnesscoach.member;

import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

public interface MemberRepository extends JpaRepository<Member, UUID> {

    Optional<Member> findByEmail(String email);

    boolean existsByEmail(String email);

    List<Member> findByHouseholdIdOrderByCreatedAt(UUID householdId);

    long countByHouseholdId(UUID householdId);
}
