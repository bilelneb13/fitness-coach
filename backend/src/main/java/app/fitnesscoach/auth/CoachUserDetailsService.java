package app.fitnesscoach.auth;

import app.fitnesscoach.member.MemberRepository;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class CoachUserDetailsService implements UserDetailsService {

    private final MemberRepository members;

    public CoachUserDetailsService(MemberRepository members) {
        this.members = members;
    }

    @Override
    @Transactional(readOnly = true)
    public UserDetails loadUserByUsername(String email) {
        return members.findByEmail(Emails.normalize(email))
                .map(m -> new CoachUserDetails(m.getId(), m.getEmail(), m.getPasswordHash()))
                .orElseThrow(() -> new UsernameNotFoundException("No member with that email"));
    }
}
