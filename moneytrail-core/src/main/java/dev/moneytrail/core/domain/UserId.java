package dev.moneytrail.core.domain;

import java.util.Objects;

/**
 * A user the server has VERIFIED (from a token, or the configured local stdio user).
 * Never build one from a tool argument or from client _meta.
 */
public record UserId(String value) {
    public UserId {
        Objects.requireNonNull(value, "user id");
        if (!value.matches("[a-z][a-z0-9_-]{1,31}")) throw new IllegalArgumentException("invalid user id");
    }
}
