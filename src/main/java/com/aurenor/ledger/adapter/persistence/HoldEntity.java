package com.aurenor.ledger.adapter.persistence;

import com.aurenor.ledger.domain.Hold;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "account_hold")
public class HoldEntity {

    @Id
    private UUID id;

    @Column(name = "account_number", nullable = false)
    private String accountNumber;

    @Column(nullable = false, precision = 19, scale = 2)
    private BigDecimal amount;

    @Column(nullable = false)
    private String currency;

    @Column(nullable = false)
    private String reason;

    @Column(name = "created_at", nullable = false)
    private Instant createdAt;

    @Column(name = "expires_at")
    private Instant expiresAt;

    @Column(nullable = false)
    private String status;

    protected HoldEntity() {
    }

    static HoldEntity from(Hold hold) {
        HoldEntity e = new HoldEntity();
        e.id = hold.id();
        e.accountNumber = hold.accountNumber();
        e.amount = hold.amount();
        e.currency = hold.currency();
        e.reason = hold.reason();
        e.createdAt = hold.createdAt();
        e.expiresAt = hold.expiresAt();
        e.status = hold.status().name();
        return e;
    }

    Hold toDomain() {
        return new Hold(id, accountNumber, amount, currency, reason, createdAt, expiresAt, Hold.Status.valueOf(status));
    }
}
