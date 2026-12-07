package dev.moneytrail.server;

import io.modelcontextprotocol.client.McpClient;
import io.modelcontextprotocol.client.McpSyncClient;
import io.modelcontextprotocol.client.transport.HttpClientStreamableHttpTransport;
import io.modelcontextprotocol.spec.McpSchema;
import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.boot.test.web.server.LocalServerPort;
import org.springframework.context.annotation.Bean;
import org.springframework.security.oauth2.jwt.BadJwtException;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.security.oauth2.jwt.JwtValidationException;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;
import java.time.Instant;
import java.util.List;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Ep 2: the second user. A stand-in decoder replaces the login server's signature check,
 * but OUR audience check is the real one. Tokens are named after what they contain.
 */
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT,
        properties = "spring.main.allow-bean-definition-overriding=true")
class SecondUserIT {

    static final String US = "http://127.0.0.1:8090/mcp";

    @TestConfiguration
    static class StandInLoginServer {
        @Bean
        JwtDecoder jwtDecoder() {
            var audience = dev.moneytrail.server.security.SecurityConfig.audience(US);
            return token -> {
                Jwt jwt = switch (token) {
                    case "token-for-sara" -> jwt("sara", US);
                    case "token-for-dev" -> jwt("dev", US);
                    case "sara-token-for-another-app" -> jwt("sara", "http://photo-app.example/api");
                    default -> throw new BadJwtException("unknown token");
                };
                var result = audience.validate(jwt);
                if (result.hasErrors()) throw new JwtValidationException("not meant for us", result.getErrors());
                return jwt;
            };
        }

        static Jwt jwt(String sub, String aud) {
            return Jwt.withTokenValue("t").header("alg", "none").subject(sub).audience(List.of(aud))
                    .issuer("http://localhost:9400").issuedAt(Instant.now()).expiresAt(Instant.now().plusSeconds(600)).build();
        }
    }

    @LocalServerPort int port;

    String listTransactions(String token, String accountId) {
        var transport = HttpClientStreamableHttpTransport.builder("http://127.0.0.1:" + port)
                .requestBuilder(HttpRequest.newBuilder().header("Authorization", "Bearer " + token)).build();
        try (McpSyncClient mcp = McpClient.sync(transport).requestTimeout(Duration.ofSeconds(20)).build()) {
            mcp.initialize();
            var result = mcp.callTool(new McpSchema.CallToolRequest("list_transactions", Map.of("accountId", accountId)));
            return ((McpSchema.TextContent) result.content().get(0)).text();
        }
    }

    int statusOfRawCall(String authorization) throws Exception {
        var request = HttpRequest.newBuilder(URI.create("http://127.0.0.1:" + port + "/mcp"))
                .header("Content-Type", "application/json").header("Accept", "application/json, text/event-stream");
        if (authorization != null) request.header("Authorization", authorization);
        request.POST(HttpRequest.BodyPublishers.ofString("{\"jsonrpc\":\"2.0\",\"id\":1,\"method\":\"tools/list\"}"));
        return HttpClient.newHttpClient().send(request.build(), HttpResponse.BodyHandlers.discarding()).statusCode();
    }

    @Test
    void saraReadsHerOwnAccount() {
        assertThat(listTransactions("token-for-sara", "ICICI-XX07")).contains(" | ").doesNotContain("No account");
    }

    @Test
    void devCannotReadSarasAccount() {
        assertThat(listTransactions("token-for-dev", "ICICI-XX07")).isEqualTo("No account ICICI-XX07 found for you.");
        assertThat(listTransactions("token-for-dev", "SBI-XX22")).contains(" | ");   // his own still works
    }

    @Test
    void noTokenIs401() throws Exception {
        assertThat(statusOfRawCall(null)).isEqualTo(401);
    }

    @Test
    void wrongAudienceIs401() throws Exception {
        assertThat(statusOfRawCall("Bearer sara-token-for-another-app")).isEqualTo(401);
    }
}
