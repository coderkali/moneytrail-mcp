package dev.moneytrail.server.security;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.oauth2.core.DelegatingOAuth2TokenValidator;
import org.springframework.security.oauth2.core.OAuth2Error;
import org.springframework.security.oauth2.core.OAuth2TokenValidator;
import org.springframework.security.oauth2.core.OAuth2TokenValidatorResult;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.security.oauth2.jwt.JwtValidators;
import org.springframework.security.oauth2.jwt.NimbusJwtDecoder;
import org.springframework.security.oauth2.jwt.SupplierJwtDecoder;
import org.springframework.security.web.SecurityFilterChain;

/**
 * Ep 2: every call to our MCP server needs a valid access token from OUR login server.
 * No valid token: 401, and no tool runs.
 */
@Configuration(proxyBeanMethods = false)
public class SecurityConfig {

    @Bean
    SecurityFilterChain mcp(HttpSecurity http,
                            @Value("${moneytrail.security.issuer}") String issuer,
                            @Value("${moneytrail.security.resource}") String resource) throws Exception {
        return http
                .authorizeHttpRequests(a -> a
                        .requestMatchers("/.well-known/oauth-protected-resource/**").permitAll()   // "where do I log in?" is public
                        .anyRequest().authenticated())                                            // everything else needs a token
                .csrf(c -> c.disable())   // bearer tokens only, no cookies, so no CSRF risk here
                .oauth2ResourceServer(o -> o
                        .jwt(j -> {})
                        // The MCP spec: tell clients which login server to use (RFC 9728 metadata)
                        .protectedResourceMetadata(m -> m.protectedResourceMetadataCustomizer(b -> b
                                .resource(resource)
                                .authorizationServer(issuer)
                                .resourceName("MoneyTrail (synthetic data)")
                                .tlsClientCertificateBoundAccessTokens(false))))
                .build();
    }

    /** How we check a token: Spring checks the signature and expiry; we add issuer + audience. */
    @Bean
    JwtDecoder jwtDecoder(@Value("${moneytrail.security.issuer}") String issuer,
                          @Value("${moneytrail.security.resource}") String resource) {
        // Lazy, so the MCP server starts even if the login server isn't up yet.
        return new SupplierJwtDecoder(() -> {
            NimbusJwtDecoder decoder = NimbusJwtDecoder.withIssuerLocation(issuer).build();   // signature: our login server's keys
            decoder.setJwtValidator(new DelegatingOAuth2TokenValidator<>(
                    JwtValidators.createDefaultWithIssuer(issuer),   // not expired + issued by our login server
                    audience(resource)));                            // meant for THIS server
            return decoder;
        });
    }

    public static OAuth2TokenValidator<Jwt> audience(String resource) {
        return jwt -> jwt.getAudience() != null && jwt.getAudience().contains(resource)
                ? OAuth2TokenValidatorResult.success()
                : OAuth2TokenValidatorResult.failure(new OAuth2Error("invalid_token", "This token is not meant for " + resource, null));
    }
}
