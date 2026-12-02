package dev.moneytrail.core.domain;

import java.time.LocalDateTime;

public record Transaction(
        String txnId,
        String accountId,
        String ownerId,
        LocalDateTime timestamp,
        String upiNote,
        String merchant,
        long amountMinor,
        String currency,
        TxnType type,
        Category category,
        long version) {
}
