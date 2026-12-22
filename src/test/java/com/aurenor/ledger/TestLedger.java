package com.aurenor.ledger;

import com.aurenor.ledger.adapter.inmemory.InMemoryLedgerStore;
import com.aurenor.ledger.domain.AccountCategory;
import com.aurenor.ledger.domain.LedgerAccount;

import java.math.BigDecimal;
import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;

/** Synthetic chart of accounts for unit tests. Every name and number is fictional. */
public final class TestLedger {

    public static final String CASH_AT_FED = "1000-100";
    public static final String ACH_CLEARING = "2300-100";
    public static final String FEE_INCOME = "4100-100";
    public static final String INTEREST_EXPENSE = "5100-100";
    public static final String OPERATING = "4001002001";
    public static final String PAYROLL = "4001002101";
    public static final String BLOCKED = "4001003000";
    public static final String CLOSED = "4001002999";
    public static final String EUR_ACCOUNT = "7001004001";
    public static final String CUSTOMER = "CUST-1001";

    public static final Instant NOW = Instant.parse("2026-12-21T15:00:00Z");

    private TestLedger() {
    }

    public static Clock clock() {
        return Clock.fixed(NOW, ZoneOffset.UTC);
    }

    public static InMemoryLedgerStore store() {
        return new InMemoryLedgerStore()
                .add(gl(CASH_AT_FED, "Cash at Federal Reserve", AccountCategory.ASSET))
                .add(gl(ACH_CLEARING, "ACH settlement payable", AccountCategory.LIABILITY))
                .add(gl(FEE_INCOME, "Fee income", AccountCategory.INCOME))
                .add(gl(INTEREST_EXPENSE, "Interest expense on deposits", AccountCategory.EXPENSE))
                .add(customer(OPERATING, "Operating account", LedgerAccount.Status.ACTIVE, "USD"))
                .add(customer(PAYROLL, "Payroll account", LedgerAccount.Status.ACTIVE, "USD"))
                .add(customer(BLOCKED, "Blocked account", LedgerAccount.Status.BLOCKED, "USD"))
                .add(customer(CLOSED, "Closed account", LedgerAccount.Status.CLOSED, "USD"))
                .add(customer(EUR_ACCOUNT, "EUR account", LedgerAccount.Status.ACTIVE, "EUR"));
    }

    private static LedgerAccount gl(String number, String name, AccountCategory category) {
        return new LedgerAccount(number, null, name, "GL", category, "USD", LedgerAccount.Status.ACTIVE, BigDecimal.ZERO, 360);
    }

    private static LedgerAccount customer(String number, String name, LedgerAccount.Status status, String currency) {
        return new LedgerAccount(number, CUSTOMER, name, "DDA1", AccountCategory.LIABILITY, currency, status,
                new BigDecimal("0.0150"), 360);
    }
}
