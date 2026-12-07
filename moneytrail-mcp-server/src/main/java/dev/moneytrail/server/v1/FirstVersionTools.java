package dev.moneytrail.server.v1;

import dev.moneytrail.core.data.TransactionRepository;
import dev.moneytrail.core.domain.Transaction;
import dev.moneytrail.server.security.CurrentUser;
import org.springframework.ai.mcp.annotation.McpTool;
import org.springframework.ai.mcp.annotation.McpToolParam;
import org.springframework.context.annotation.DependsOn;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.stream.Collectors;

/** MoneyTrail's tools: plain Java methods that any AI app can call over MCP. */
@Component
@DependsOn("statementLoader")
public class FirstVersionTools {

    private final TransactionRepository repository;
    private final CurrentUser currentUser;

    public FirstVersionTools(TransactionRepository repository, CurrentUser currentUser) {
        this.repository = repository;
        this.currentUser = currentUser;
    }

    @McpTool(name = "list_transactions", description = "List the signed-in user's transactions for one of their accounts, 50 per page, newest first.")
    public String listTransactions(
            @McpToolParam(description = "Account id, e.g. ICICI-XX07") String accountId,
            @McpToolParam(description = "Page number starting at 0", required = false) Integer page) {
        // The owner comes from the checked token, never from the arguments.
        List<Transaction> rows = repository.pageForAccount(currentUser.get(), accountId, page == null ? 0 : page, 50);
        if (rows.isEmpty()) {
            return "No account " + accountId + " found for you.";   // someone else's account looks like no account at all
        }
        return rows.stream().map(t -> "%s | %s | %s | %s | %d.%02d | %s".formatted(
                        t.txnId(), t.timestamp().toLocalDate(), t.merchant(), t.category(),
                        t.amountMinor() / 100, t.amountMinor() % 100, t.upiNote()))
                .collect(Collectors.joining("\n"));
    }
}
