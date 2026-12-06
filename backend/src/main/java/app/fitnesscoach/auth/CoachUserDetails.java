package app.fitnesscoach.auth;

import java.util.List;
import java.util.UUID;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.userdetails.User;

public class CoachUserDetails extends User {

    private final UUID memberId;

    public CoachUserDetails(UUID memberId, String email, String passwordHash) {
        super(email, passwordHash, List.of(new SimpleGrantedAuthority("ROLE_MEMBER")));
        this.memberId = memberId;
    }

    public UUID getMemberId() {
        return memberId;
    }
}
