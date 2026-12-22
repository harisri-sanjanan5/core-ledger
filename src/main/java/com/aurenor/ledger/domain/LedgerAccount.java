package com.aurenor.ledger.domain;

import java.math.BigDecimal;
import java.util.Objects;

/**
 * An account in the ledger: either a customer deposit account or an internal general-ledger account.
 *
 * @param customerId     owning customer, or null for internal GL accounts
 * @param product        product code (DDA1 business checking, SAV1 business savings, GL for internal accounts)
 * @param interestRate   annual credit-interest rate as a decimal fraction (0.0425 = 4.25%); zero if none
 * @param dayCountBasis  360 or 365, per the product terms
 */
public record LedgerAccount(
        String accountNumber,
        String customerId,
        String name,
        String product,
        AccountCategory category,
        String currency,
        Status status,
        BigDecimal interestRate,
        int dayCountBasis) {

    public enum Status { ACTIVE, BLOCKED, CLOSED }

    public LedgerAccount {
        Objects.requireNonNull(accountNumber, "accountNumber");
        Objects.requireNonNull(category, "category");
        Objects.requireNonNull(currency, "currency");
        Objects.requireNonNull(status, "status");
        interestRate = interestRate == null ? BigDecimal.ZERO : interestRate;
    }

    public boolean isCustomerAccount() {
        return customerId != null;
    }

    /** Signed contribution of a posting to this account's balance. */
    public BigDecimal signedAmount(Side side, BigDecimal amount) {
        return side == category.normalSide() ? amount : amount.negate();
    }
}
