package com.aurenor.ledger.domain;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

/**
 * An amount reserved against an account's available balance (card authorisation, cheque hold, legal hold).
 * A hold reduces available balance until it is released, or until it expires.
 */
public record Hold(UUID id, String accountNumber, BigDecimal amount, String currency, String reason,
                   Instant createdAt, Instant expiresAt, Status status) {

    public enum Status { ACTIVE, RELEASED }

    public Hold release() {
        return new Hold(id, accountNumber, amount, currency, reason, createdAt, expiresAt, Status.RELEASED);
    }
}
