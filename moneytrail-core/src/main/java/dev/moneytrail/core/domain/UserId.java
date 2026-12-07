package dev.moneytrail.core.domain;

import java.util.Objects;

/**
 * A user the server has VERIFIED, from a checked login token.
 * Never build one from a tool argument, or from anything else the caller sends.
 */
public record UserId(String value) {
    public UserId {
        Objects.requireNonNull(value, "user id");
        if (!value.matches("[a-z][a-z0-9_-]{1,31}")) throw new IllegalArgumentException("invalid user id");
    }
}
