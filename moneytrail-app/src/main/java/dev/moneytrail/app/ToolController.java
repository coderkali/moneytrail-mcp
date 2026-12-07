package dev.moneytrail.app;

import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.client.OAuth2AuthorizedClient;
import org.springframework.security.oauth2.client.annotation.RegisteredOAuth2AuthorizedClient;
import org.springframework.security.oauth2.core.oidc.user.OidcUser;
import org.springframework.security.web.csrf.CsrfToken;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.Map;

/** What the page calls. Every answer comes from a MoneyTrail MCP tool, called as the signed-in person. */
@RestController
public class ToolController {

    record Me(String name, String csrf) {}
    record ToolInfo(String name, String description, Object inputSchema) {}
    record ToolCall(String tool, Map<String, Object> arguments, String sent, String result, long millis) {}

    private final McpToolClient mcp;

    public ToolController(McpToolClient mcp) {
        this.mcp = mcp;
    }

    @GetMapping("/api/me")
    public Me me(@AuthenticationPrincipal OidcUser user, CsrfToken csrf) {
        return new Me(user.getSubject(), csrf.getToken());   // csrf: lets the page's Sign out button POST /logout
    }

    @GetMapping("/api/tools")
    public List<ToolInfo> tools(@RegisteredOAuth2AuthorizedClient("moneytrail") OAuth2AuthorizedClient login) {
        return mcp.listTools(login.getAccessToken().getTokenValue()).stream()
                .map(t -> new ToolInfo(t.name(), t.description(), t.inputSchema())).toList();
    }

    @GetMapping("/api/transactions")
    public ToolCall transactions(@RequestParam String accountId,
                                 @RegisteredOAuth2AuthorizedClient("moneytrail") OAuth2AuthorizedClient login) {
        Map<String, Object> args = Map.of("accountId", accountId);   // no user id: the server reads it from the token
        long start = System.currentTimeMillis();
        String result = mcp.callTool(login.getAccessToken().getTokenValue(), "list_transactions", args);
        // The page shows whose token went along, never the token itself.
        return new ToolCall("list_transactions", args, "a token for " + login.getPrincipalName(), result, System.currentTimeMillis() - start);
    }
}
