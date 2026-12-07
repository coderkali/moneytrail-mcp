package dev.moneytrail.auth;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Bean;
import org.springframework.security.core.userdetails.User;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.oauth2.server.authorization.OAuth2TokenType;
import org.springframework.security.oauth2.server.authorization.token.JwtEncodingContext;
import org.springframework.security.oauth2.server.authorization.token.OAuth2TokenCustomizer;
import org.springframework.security.provisioning.InMemoryUserDetailsManager;

import java.util.List;
import java.util.Map;

/**
 * MoneyTrail's LOGIN SERVER (a Spring Authorization Server). Local lab only:
 * two fictional users, demo passwords, kept in memory. Not a production identity provider.
 *
 * A person signs in here; our app gets an access token: a signed note that says
 * who (sub), which server it is for (aud), and until when (exp).
 */
@SpringBootApplication
@EnableConfigurationProperties(MoneyTrailAuthApplication.DemoUsers.class)
public class MoneyTrailAuthApplication {

    public static void main(String[] args) {
        SpringApplication.run(MoneyTrailAuthApplication.class, args);
    }

    @ConfigurationProperties("moneytrail")
    public record DemoUsers(Map<String, String> demoUsers) {}

    /** Sara and Dev, with demo passwords from application.yml. */
    @Bean
    UserDetailsService users(DemoUsers demo) {
        var manager = new InMemoryUserDetailsManager();
        demo.demoUsers().forEach((name, password) ->
                manager.createUser(User.withUsername(name).password("{noop}" + password).roles("USER").build()));
        return manager;
    }

    /** Every access token names the one server it is meant for (audience), so it can't open anyone else's door. */
    @Bean
    OAuth2TokenCustomizer<JwtEncodingContext> audience(@Value("${moneytrail.resource}") String resource) {
        return context -> {
            if (OAuth2TokenType.ACCESS_TOKEN.equals(context.getTokenType())) {
                context.getClaims().audience(List.of(resource));
            }
        };
    }
}
