package app.fitnesscoach.auth;

import java.util.UUID;

/** The signed-in person. Controllers receive it as a method argument. */
public record CurrentMember(UUID id) {
}
