package app.fitnesscoach.body;

import app.fitnesscoach.member.BodyDataCategory;
import app.fitnesscoach.member.Member;
import org.springframework.stereotype.Component;

/**
 * The single place that decides who may see whose body data.
 *
 * <ul>
 *   <li>You always see and edit your own data.</li>
 *   <li>Another member of your household sees a category only if its owner shared it. Read only.</li>
 *   <li>Anyone outside the household sees nothing, and is not told the person exists.</li>
 * </ul>
 */
@Component
public class BodyDataAccessPolicy {

    public boolean canWrite(Member viewer, Member owner) {
        return viewer.getId().equals(owner.getId());
    }

    public boolean canSeeOwner(Member viewer, Member owner) {
        return viewer.getId().equals(owner.getId()) || viewer.isInSameHouseholdAs(owner);
    }

    public boolean canRead(Member viewer, Member owner, BodyDataCategory category) {
        if (viewer.getId().equals(owner.getId())) {
            return true;
        }
        return viewer.isInSameHouseholdAs(owner) && owner.getSharing().isShared(category);
    }
}
