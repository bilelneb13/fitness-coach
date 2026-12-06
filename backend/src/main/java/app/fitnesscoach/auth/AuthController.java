package app.fitnesscoach.auth;

import app.fitnesscoach.auth.RegistrationService.Registration;
import app.fitnesscoach.member.Member;
import app.fitnesscoach.member.ProfileController.ProfileResponse;
import app.fitnesscoach.member.ProfileService;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import java.util.Map;
import org.springframework.http.HttpStatus;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContext;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.core.context.SecurityContextHolderStrategy;
import org.springframework.security.web.context.SecurityContextRepository;
import org.springframework.security.web.csrf.CsrfToken;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api")
public class AuthController {

    private final AuthenticationManager authenticationManager;
    private final SecurityContextRepository securityContextRepository;
    private final RegistrationService registrationService;
    private final ProfileService profileService;
    private final SecurityContextHolderStrategy contextHolder = SecurityContextHolder.getContextHolderStrategy();

    public AuthController(AuthenticationManager authenticationManager,
                          SecurityContextRepository securityContextRepository,
                          RegistrationService registrationService,
                          ProfileService profileService) {
        this.authenticationManager = authenticationManager;
        this.securityContextRepository = securityContextRepository;
        this.registrationService = registrationService;
        this.profileService = profileService;
    }

    public record LoginRequest(@NotBlank String email, @NotBlank String password) {
    }

    public record RegisterRequest(
            @NotBlank @Email String email,
            @NotBlank @Size(min = 10, max = 200) String password,
            @NotBlank @Size(max = 60) String displayName,
            @Size(max = 80) String householdName,
            @Size(max = 20) String inviteCode) {
    }

    /** Makes sure the XSRF-TOKEN cookie is set. The frontend calls this once on start. */
    @GetMapping("/auth/csrf")
    public Map<String, String> csrf(CsrfToken token) {
        return Map.of("headerName", token.getHeaderName());
    }

    @PostMapping("/auth/login")
    public ProfileResponse login(@Valid @RequestBody LoginRequest body,
                                 HttpServletRequest request, HttpServletResponse response) {
        Authentication auth = authenticationManager.authenticate(
                UsernamePasswordAuthenticationToken.unauthenticated(body.email().trim(), body.password()));
        startSession(auth, request, response);
        return ProfileResponse.of(profileService.get(((CoachUserDetails) auth.getPrincipal()).getMemberId()));
    }

    @PostMapping("/auth/register")
    @ResponseStatus(HttpStatus.CREATED)
    public ProfileResponse register(@Valid @RequestBody RegisterRequest body,
                                    HttpServletRequest request, HttpServletResponse response) {
        Member member = registrationService.register(new Registration(
                body.email(), body.password(), body.displayName(), body.householdName(), body.inviteCode()));
        Authentication auth = authenticationManager.authenticate(
                UsernamePasswordAuthenticationToken.unauthenticated(member.getEmail(), body.password()));
        startSession(auth, request, response);
        return ProfileResponse.of(member);
    }

    @GetMapping("/me")
    public ProfileResponse me(CurrentMember me) {
        return ProfileResponse.of(profileService.get(me.id()));
    }

    private void startSession(Authentication auth, HttpServletRequest request, HttpServletResponse response) {
        // A new session id on login prevents session fixation.
        if (request.getSession(false) != null) {
            request.changeSessionId();
        }
        SecurityContext context = contextHolder.createEmptyContext();
        context.setAuthentication(auth);
        contextHolder.setContext(context);
        securityContextRepository.saveContext(context, request, response);
    }
}
