package dev.moneytrail.app;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.Map;

/** What the page calls. Every answer comes from a MoneyTrail MCP tool. */
@RestController
public class ToolController {

    record ToolInfo(String name, String description, Object inputSchema) {}
    record ToolCall(String tool, Map<String, Object> arguments, String result, long millis) {}

    private final McpToolClient mcp;

    public ToolController(McpToolClient mcp) {
        this.mcp = mcp;
    }

    @GetMapping("/api/tools")
    public List<ToolInfo> tools() {
        return mcp.listTools().stream().map(t -> new ToolInfo(t.name(), t.description(), t.inputSchema())).toList();
    }

    @GetMapping("/api/transactions")
    public ToolCall transactions(@RequestParam String accountId) {
        Map<String, Object> args = Map.of("accountId", accountId);
        long start = System.currentTimeMillis();
        String result = mcp.callTool("list_transactions", args);
        return new ToolCall("list_transactions", args, result, System.currentTimeMillis() - start);
    }
}
