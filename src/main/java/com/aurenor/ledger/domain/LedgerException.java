package com.aurenor.ledger.domain;

/** A posting or query refused by a ledger rule. The code is stable and safe to return to callers. */
public class LedgerException extends RuntimeException {

    public enum Code {
        /** Debits and credits do not net to zero per currency. */
        UNBALANCED,
        /** Fewer than two postings, non-positive amount, or more than two decimal places. */
        INVALID_ENTRY,
        UNKNOWN_ACCOUNT,
        CURRENCY_MISMATCH,
        ACCOUNT_NOT_ACTIVE,
        /** ISO 20022 AM04 InsufficientFunds. */
        INSUFFICIENT_FUNDS,
        /** Same external reference reused with different content. */
        IDEMPOTENCY_CONFLICT,
        UNKNOWN_HOLD
    }

    private final Code code;

    public LedgerException(Code code, String message) {
        super(message);
        this.code = code;
    }

    public Code code() {
        return code;
    }
}
