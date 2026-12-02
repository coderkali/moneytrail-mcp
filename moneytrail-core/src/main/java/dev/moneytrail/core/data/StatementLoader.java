package dev.moneytrail.core.data;

import dev.moneytrail.core.domain.Category;
import dev.moneytrail.core.domain.Transaction;
import dev.moneytrail.core.domain.TxnType;
import org.springframework.beans.factory.InitializingBean;
import org.springframework.core.io.ClassPathResource;
import org.springframework.stereotype.Component;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

/**
 * Loads the synthetic statement (data/statement.csv) into the database once, at startup.
 * Runs while the bean is created (not as an ApplicationRunner): the MCP stdio server starts
 * accepting requests during context refresh, and a request must never see a half-empty database.
 * Tool beans declare @DependsOn("statementLoader").
 */
@Component("statementLoader")
public class StatementLoader implements InitializingBean {

    private final TransactionRepository repository;

    public StatementLoader(TransactionRepository repository) {
        this.repository = repository;
    }

    @Override
    public void afterPropertiesSet() throws IOException {
        if (repository.count() > 0) return;
        var resource = new ClassPathResource("data/statement.csv");
        try (var reader = new BufferedReader(new InputStreamReader(resource.getInputStream(), StandardCharsets.UTF_8))) {
            reader.lines().skip(1).map(StatementLoader::parse).forEach(repository::insert);
        }
    }

    static Transaction parse(String line) {
        List<String> f = splitCsv(line);
        return new Transaction(f.get(0), f.get(1), f.get(2), LocalDateTime.parse(f.get(3)), f.get(4), f.get(5),
                Long.parseLong(f.get(6)), f.get(7), TxnType.valueOf(f.get(8)), Category.valueOf(f.get(9)), 0);
    }

    /** Minimal CSV split: supports double-quoted fields (the UPI note). */
    static List<String> splitCsv(String line) {
        List<String> out = new ArrayList<>();
        StringBuilder cur = new StringBuilder();
        boolean quoted = false;
        for (char c : line.toCharArray()) {
            if (c == '"') quoted = !quoted;
            else if (c == ',' && !quoted) { out.add(cur.toString()); cur.setLength(0); }
            else cur.append(c);
        }
        out.add(cur.toString());
        return out;
    }
}
