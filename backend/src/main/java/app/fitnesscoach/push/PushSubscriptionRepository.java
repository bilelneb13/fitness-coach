package app.fitnesscoach.push;

import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

public interface PushSubscriptionRepository extends JpaRepository<PushSubscription, UUID> {

    List<PushSubscription> findByMemberId(UUID memberId);

    Optional<PushSubscription> findByEndpoint(String endpoint);

    @Query("select distinct p.memberId from PushSubscription p")
    List<UUID> memberIdsWithSubscriptions();
}
