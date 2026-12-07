package app.fitnesscoach.training.proposal;

import java.util.List;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

public interface ProposalRepository extends JpaRepository<Proposal, UUID> {

    List<Proposal> findByProgramIdOrderByCreatedAt(UUID programId);

    List<Proposal> findByProgramIdAndStatusOrderByCreatedAt(UUID programId, ProposalStatus status);

    long countByProgramIdAndStatus(UUID programId, ProposalStatus status);
}
