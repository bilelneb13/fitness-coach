package app.fitnesscoach.body;

import static org.assertj.core.api.Assertions.assertThat;

import app.fitnesscoach.household.Household;
import app.fitnesscoach.member.BodyDataCategory;
import app.fitnesscoach.member.Member;
import java.lang.reflect.Field;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

class BodyDataAccessPolicyTest {

    private final BodyDataAccessPolicy policy = new BodyDataAccessPolicy();

    private Member bilel;
    private Member partner;
    private Member outsider;

    @BeforeEach
    void setUp() throws Exception {
        Household home = withId(new Household("Home", "AAAA"), UUID.randomUUID());
        Household other = withId(new Household("Other", "BBBB"), UUID.randomUUID());
        bilel = withId(new Member(home, "b@example.com", "x", "Bilel"), UUID.randomUUID());
        partner = withId(new Member(home, "p@example.com", "x", "Partner"), UUID.randomUUID());
        outsider = withId(new Member(other, "o@example.com", "x", "Outsider"), UUID.randomUUID());
    }

    @Test
    void ownerAlwaysSeesAndEditsOwnData() {
        for (BodyDataCategory c : BodyDataCategory.values()) {
            assertThat(policy.canRead(bilel, bilel, c)).isTrue();
        }
        assertThat(policy.canWrite(bilel, bilel)).isTrue();
    }

    @Test
    void householdMemberSeesNothingByDefault() {
        for (BodyDataCategory c : BodyDataCategory.values()) {
            assertThat(policy.canRead(partner, bilel, c)).as(c.name()).isFalse();
        }
    }

    @Test
    void sharingIsPerCategory() {
        bilel.getSharing().setWeight(true);

        assertThat(policy.canRead(partner, bilel, BodyDataCategory.WEIGHT)).isTrue();
        assertThat(policy.canRead(partner, bilel, BodyDataCategory.MEASUREMENTS)).isFalse();
    }

    @Test
    void householdMemberCanNeverWriteSomeoneElsesData() {
        bilel.getSharing().setWeight(true);
        bilel.getSharing().setMeasurements(true);

        assertThat(policy.canWrite(partner, bilel)).isFalse();
    }

    @Test
    void outsiderSeesNothingEvenWhenShared() {
        bilel.getSharing().setWeight(true);
        bilel.getSharing().setMeasurements(true);

        assertThat(policy.canSeeOwner(outsider, bilel)).isFalse();
        for (BodyDataCategory c : BodyDataCategory.values()) {
            assertThat(policy.canRead(outsider, bilel, c)).isFalse();
        }
    }

    private static <T> T withId(T entity, UUID id) throws Exception {
        Field f = entity.getClass().getDeclaredField("id");
        f.setAccessible(true);
        f.set(entity, id);
        return entity;
    }
}
