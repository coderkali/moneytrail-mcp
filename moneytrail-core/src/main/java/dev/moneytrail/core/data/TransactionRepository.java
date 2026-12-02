package dev.moneytrail.core.data;

import dev.moneytrail.core.domain.Category;
import dev.moneytrail.core.domain.Transaction;
import dev.moneytrail.core.domain.TxnType;
import dev.moneytrail.core.domain.UserId;
import org.springframework.jdbc.core.RowMapper;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Repository;

import java.time.LocalDateTime;
import java.util.List;

/**
 * Reads and writes Sara's and Dev's transactions (synthetic data, in an in-memory H2 database).
 */
@Repository
public class TransactionRepository {

    static final RowMapper<Transaction> MAPPER = (rs, i) -> new Transaction(
            rs.getString("txn_id"), rs.getString("account_id"), rs.getString("owner_id"),
            rs.getTimestamp("ts").toLocalDateTime(), rs.getString("upi_note"), rs.getString("merchant"),
            rs.getLong("amount_minor"), rs.getString("currency"),
            TxnType.valueOf(rs.getString("type")), Category.valueOf(rs.getString("category")),
            rs.getLong("version"));

    private final JdbcClient jdbc;

    public TransactionRepository(JdbcClient jdbc) {
        this.jdbc = jdbc;
    }

    public List<Transaction> findForOwnerBetween(UserId owner, LocalDateTime from, LocalDateTime toExclusive) {
        return jdbc.sql("SELECT * FROM transactions WHERE owner_id = :o AND ts >= :f AND ts < :t ORDER BY ts, txn_id")
                .param("o", owner.value()).param("f", from).param("t", toExclusive)
                .query(MAPPER).list();
    }

    /** Rows for one account, newest first, one page at a time. */
    public List<Transaction> pageForAccountUnscoped(String accountId, int page, int size) {
        return jdbc.sql("SELECT * FROM transactions WHERE account_id = :a ORDER BY ts DESC, txn_id LIMIT :l OFFSET :off")
                .param("a", accountId).param("l", size).param("off", page * size).query(MAPPER).list();
    }

    /** Changes the category of one transaction. */
    public int updateCategoryUnscoped(String txnId, Category category) {
        return jdbc.sql("UPDATE transactions SET category = :c, version = version + 1 WHERE txn_id = :id")
                .param("c", category.name()).param("id", txnId).update();
    }

    public void insert(Transaction t) {
        jdbc.sql("""
                INSERT INTO transactions (txn_id, account_id, owner_id, ts, upi_note, merchant, amount_minor, currency, type, category, version)
                VALUES (:id, :a, :o, :ts, :n, :m, :amt, :cur, :type, :cat, :v)""")
                .param("id", t.txnId()).param("a", t.accountId()).param("o", t.ownerId()).param("ts", t.timestamp())
                .param("n", t.upiNote()).param("m", t.merchant()).param("amt", t.amountMinor()).param("cur", t.currency())
                .param("type", t.type().name()).param("cat", t.category().name()).param("v", t.version())
                .update();
    }

    public int count() {
        return jdbc.sql("SELECT COUNT(*) FROM transactions").query(Integer.class).single();
    }
}
