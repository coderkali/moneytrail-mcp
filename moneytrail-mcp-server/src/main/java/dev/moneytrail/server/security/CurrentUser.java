package dev.moneytrail.server.security;

import dev.moneytrail.core.domain.UserId;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationToken;
import org.springframework.stereotype.Component;

import java.util.Optional;

/**
 * Who is calling: read from the CHECKED access token that Spring Security keeps for this request.
 * Never from a tool argument. Who was verified, not who was typed.
 */
@Component
public class CurrentUser {

    public Optional<UserId> find() {
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        if (auth instanceof JwtAuthenticationToken jwt) {
            try {
                return Optional.of(new UserId(jwt.getToken().getSubject()));   // "sub": who this note is about
            } catch (IllegalArgumentException e) {
                return Optional.empty();
            }
        }
        return Optional.empty();   // no checked user: nobody. No user, no data.
    }

    public UserId get() {
        return find().orElseThrow(() -> new IllegalStateException("No verified user for this request"));
    }
}
