package dev.moneytrail.app;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpStatus;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.oauth2.core.oidc.user.OidcUser;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.authentication.HttpStatusEntryPoint;
import org.springframework.security.web.servlet.util.matcher.PathPatternRequestMatcher;
import org.springframework.web.util.UriComponentsBuilder;

/** Ep 2: every page needs a signed-in person. Signing in happens at our login server. */
@Configuration(proxyBeanMethods = false)
public class AppSecurity {

    @Bean
    SecurityFilterChain app(HttpSecurity http,
                            @Value("${moneytrail.login-server-logout}") String loginServerLogout,
                            @Value("${moneytrail.after-logout}") String afterLogout) throws Exception {
        return http
                .authorizeHttpRequests(a -> a.anyRequest().authenticated())
                .oauth2Login(o -> o.loginPage("/oauth2/authorization/moneytrail"))   // straight to the login server
                .exceptionHandling(e -> e.defaultAuthenticationEntryPointFor(
                        new HttpStatusEntryPoint(HttpStatus.UNAUTHORIZED), PathPatternRequestMatcher.pathPattern("/api/**")))
                // Sign out here AND at the login server, or it would sign the same person straight back in.
                .logout(l -> l.logoutSuccessHandler((req, res, auth) -> {
                    var url = UriComponentsBuilder.fromUriString(loginServerLogout)
                            .queryParam("client_id", "moneytrail-app")
                            .queryParam("post_logout_redirect_uri", afterLogout);
                    if (auth != null && auth.getPrincipal() instanceof OidcUser user) {
                        url.queryParam("id_token_hint", user.getIdToken().getTokenValue());
                    }
                    res.sendRedirect(url.build().encode().toUriString());
                }))
                .build();
    }
}
