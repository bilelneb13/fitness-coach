package app.fitnesscoach.config;

import org.springframework.boot.context.properties.ConfigurationProperties;

/**
 * App settings under the {@code coach.*} prefix.
 *
 * @param allowNewHouseholds whether a sign-up without an invite code may create a new household.
 *                           Turn this off in production once your household exists.
 * @param maxHouseholdMembers how many profiles one household can hold.
 */
@ConfigurationProperties(prefix = "coach")
public record CoachProperties(boolean allowNewHouseholds, int maxHouseholdMembers) {

    public CoachProperties {
        if (maxHouseholdMembers < 1) {
            maxHouseholdMembers = 2;
        }
    }
}
