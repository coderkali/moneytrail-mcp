package dev.moneytrail.server.v1;

import dev.moneytrail.core.data.TransactionRepository;
import dev.moneytrail.core.domain.Transaction;
import org.springframework.ai.mcp.annotation.McpTool;
import org.springframework.ai.mcp.annotation.McpToolParam;
import org.springframework.context.annotation.DependsOn;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.stream.Collectors;

/** Our first version of MoneyTrail's tools: plain Java methods that any AI app can call over MCP. */
@Component
@DependsOn("statementLoader")
public class FirstVersionTools {

    private final TransactionRepository repository;

    public FirstVersionTools(TransactionRepository repository) {
        this.repository = repository;
    }

    @McpTool(name = "list_transactions", description = "List transactions for an account, 50 per page, newest first.")
    public String listTransactions(
            @McpToolParam(description = "Account id, e.g. ICICI-XX07") String accountId,
            @McpToolParam(description = "Page number starting at 0", required = false) Integer page) {
        List<Transaction> rows = repository.pageForAccountUnscoped(accountId, page == null ? 0 : page, 50);
        return rows.stream().map(t -> "%s | %s | %s | %s | %d.%02d | %s".formatted(
                        t.txnId(), t.timestamp().toLocalDate(), t.merchant(), t.category(),
                        t.amountMinor() / 100, t.amountMinor() % 100, t.upiNote()))
                .collect(Collectors.joining("\n"));
    }
}
