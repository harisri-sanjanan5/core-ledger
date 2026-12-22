package com.aurenor.ledger.domain;

import java.math.BigDecimal;
import java.util.Objects;

/** One line of a journal entry: an amount debited or credited to one account. */
public record Posting(String accountNumber, Side side, BigDecimal amount, String currency) {

    public Posting {
        Objects.requireNonNull(accountNumber, "accountNumber");
        Objects.requireNonNull(side, "side");
        Objects.requireNonNull(amount, "amount");
        Objects.requireNonNull(currency, "currency");
    }

    public static Posting debit(String account, String amount, String currency) {
        return new Posting(account, Side.DEBIT, new BigDecimal(amount), currency);
    }

    public static Posting credit(String account, String amount, String currency) {
        return new Posting(account, Side.CREDIT, new BigDecimal(amount), currency);
    }
}
