-- MoneyTrail schema (synthetic data only)
CREATE TABLE IF NOT EXISTS transactions (
    txn_id        VARCHAR(16)  PRIMARY KEY,
    account_id    VARCHAR(32)  NOT NULL,
    owner_id      VARCHAR(32)  NOT NULL,
    ts            TIMESTAMP    NOT NULL,
    upi_note      VARCHAR(512) NOT NULL,
    merchant      VARCHAR(64)  NOT NULL,
    amount_minor  BIGINT       NOT NULL,   -- paise, never double
    currency      CHAR(3)      NOT NULL,
    type          VARCHAR(8)   NOT NULL,   -- DEBIT | REFUND | CREDIT
    category      VARCHAR(32)  NOT NULL,
    version       BIGINT       NOT NULL DEFAULT 0
);
CREATE INDEX IF NOT EXISTS ix_txn_owner_ts ON transactions(owner_id, ts);
