package app.fitnesscoach.coach;

import java.time.Instant;
import java.time.LocalDate;
import java.util.List;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

public interface CoachProposalRepository extends JpaRepository<CoachProposal, UUID> {

    List<CoachProposal> findByMemberIdOrderByCreatedAt(UUID memberId);

    List<CoachProposal> findByMemberIdAndWeekStartOrderByCreatedAt(UUID memberId, LocalDate weekStart);

    boolean existsByMemberIdAndKindAndStatusAndDecidedAtAfter(UUID memberId, ProposalKind kind, ProposalStatus status,
                                                              Instant after);

    long countByMemberIdAndStatus(UUID memberId, ProposalStatus status);
}
