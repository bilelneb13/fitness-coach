package app.fitnesscoach.body;

import app.fitnesscoach.common.BadRequestException;
import app.fitnesscoach.common.NotFoundException;
import app.fitnesscoach.member.BodyDataCategory;
import app.fitnesscoach.member.Member;
import app.fitnesscoach.member.MemberRepository;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.UUID;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * All reads and writes of body data go through here, so privacy is enforced in one layer
 * no matter which controller (or, later, which coach job or WhatsApp handler) asks.
 */
@Service
public class BodyDataService {

    private static final int MAX_RANGE_DAYS = 3 * 366;

    private final BodyEntryRepository entries;
    private final MemberRepository members;
    private final BodyDataAccessPolicy policy;

    public BodyDataService(BodyEntryRepository entries, MemberRepository members, BodyDataAccessPolicy policy) {
        this.entries = entries;
        this.members = members;
        this.policy = policy;
    }

    /**
     * A body entry as the viewer is allowed to see it. Fields the viewer may not see are null.
     */
    public record VisibleEntry(LocalDate date, BigDecimal weightKg, BigDecimal waistCm, BigDecimal hipsCm) {
        boolean isEmpty() {
            return weightKg == null && waistCm == null && hipsCm == null;
        }
    }

    public record Visibility(boolean weight, boolean measurements) {
    }

    public record EntriesView(UUID memberId, Visibility visible, List<VisibleEntry> entries) {
    }

    @Transactional(readOnly = true)
    public EntriesView list(UUID viewerId, UUID ownerId, LocalDate from, LocalDate to) {
        if (to.isBefore(from) || from.plusDays(MAX_RANGE_DAYS).isBefore(to)) {
            throw new BadRequestException("Date range must be in order and at most 3 years");
        }
        Member viewer = member(viewerId);
        Member owner = visibleOwner(viewer, ownerId);
        boolean weight = policy.canRead(viewer, owner, BodyDataCategory.WEIGHT);
        boolean measurements = policy.canRead(viewer, owner, BodyDataCategory.MEASUREMENTS);

        List<VisibleEntry> visible = List.of();
        if (weight || measurements) {
            visible = entries.findByMemberIdAndDateBetweenOrderByDate(owner.getId(), from, to).stream()
                    .map(e -> new VisibleEntry(
                            e.getDate(),
                            weight ? e.getWeightKg() : null,
                            measurements ? e.getWaistCm() : null,
                            measurements ? e.getHipsCm() : null))
                    .filter(e -> !e.isEmpty())
                    .toList();
        }
        return new EntriesView(owner.getId(), new Visibility(weight, measurements), visible);
    }

    @Transactional
    public VisibleEntry upsertOwn(UUID memberId, LocalDate date, BigDecimal weightKg, BigDecimal waistCm,
                                  BigDecimal hipsCm) {
        if (weightKg == null && waistCm == null && hipsCm == null) {
            throw new BadRequestException("Log at least one value");
        }
        Member me = member(memberId);
        if (!policy.canWrite(me, me)) {
            throw new NotFoundException("Member not found");
        }
        BodyEntry entry = entries.findByMemberIdAndDate(me.getId(), date)
                .orElseGet(() -> new BodyEntry(me, date));
        entry.update(weightKg, waistCm, hipsCm);
        entries.save(entry);
        return new VisibleEntry(entry.getDate(), entry.getWeightKg(), entry.getWaistCm(), entry.getHipsCm());
    }

    @Transactional
    public void deleteOwn(UUID memberId, LocalDate date) {
        BodyEntry entry = entries.findByMemberIdAndDate(memberId, date)
                .orElseThrow(() -> new NotFoundException("No entry on " + date));
        entries.delete(entry);
    }

    private Member visibleOwner(Member viewer, UUID ownerId) {
        // Outsiders get the same 404 as a missing id, so they learn nothing.
        return members.findById(ownerId)
                .filter(owner -> policy.canSeeOwner(viewer, owner))
                .orElseThrow(() -> new NotFoundException("Member not found"));
    }

    private Member member(UUID id) {
        return members.findById(id).orElseThrow(() -> new NotFoundException("Member not found"));
    }
}
