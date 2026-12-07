package dev.moneytrail.app;

import io.modelcontextprotocol.client.McpClient;
import io.modelcontextprotocol.client.McpSyncClient;
import io.modelcontextprotocol.client.transport.HttpClientStreamableHttpTransport;
import io.modelcontextprotocol.spec.McpSchema;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import java.net.http.HttpRequest;
import java.time.Duration;
import java.util.List;
import java.util.Map;

/**
 * Our app's MCP CLIENT. It speaks MCP to the MoneyTrail server, the same way an AI app would:
 * connect, ask "what tools do you have?", and call a tool with arguments. No AI involved.
 */
@Component
public class McpToolClient {

    private final String server;

    public McpToolClient(@Value("${moneytrail.mcp-server}") String server) {
        this.server = server;
    }

    /** tools/list: what the server offers (name, description, input schema). */
    public List<McpSchema.Tool> listTools(String accessToken) {
        try (McpSyncClient mcp = connect(accessToken)) {
            return mcp.listTools().tools();
        }
    }

    /** tools/call: run one tool with these arguments, and return its text result. */
    public String callTool(String accessToken, String tool, Map<String, Object> args) {
        try (McpSyncClient mcp = connect(accessToken)) {
            McpSchema.CallToolResult result = mcp.callTool(new McpSchema.CallToolRequest(tool, args));
            return ((McpSchema.TextContent) result.content().get(0)).text();
        }
    }

    private McpSyncClient connect(String accessToken) {
        // Ep 2: every MCP request carries the signed-in person's own token. Not one shared token for everyone.
        var request = HttpRequest.newBuilder().header("Authorization", "Bearer " + accessToken);
        var transport = HttpClientStreamableHttpTransport.builder(server).requestBuilder(request).build();   // POST http://127.0.0.1:8090/mcp
        McpSyncClient mcp = McpClient.sync(transport).requestTimeout(Duration.ofSeconds(10)).build();
        mcp.initialize();                                                           // the MCP handshake
        return mcp;
    }
}
