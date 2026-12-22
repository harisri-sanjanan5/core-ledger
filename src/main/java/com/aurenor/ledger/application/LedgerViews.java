package com.aurenor.ledger.application;

import com.aurenor.ledger.domain.AccountCategory;
import com.aurenor.ledger.domain.LedgerAccount;
import com.aurenor.ledger.domain.Side;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.Map;
import java.util.UUID;

/** Read models returned by {@link LedgerService}. */
public final class LedgerViews {

    private LedgerViews() {
    }

    public record AccountBalance(LedgerAccount account, BigDecimal ledgerBalance, BigDecimal availableBalance) {
    }

    /** A line on an account statement, from the account holder's point of view. */
    public record StatementLine(UUID entryId, LocalDate bookingDate, String description, Side side, BigDecimal amount,
                                BigDecimal balanceAfter, String reference) {
    }

    /**
     * Sum of debit-side and credit-side balances across the whole ledger. For a ledger in balance,
     * {@code totalDebits == totalCredits}.
     */
    public record TrialBalance(LocalDate asOf, Map<AccountCategory, BigDecimal> byCategory, BigDecimal totalDebits,
                               BigDecimal totalCredits) {
        public boolean isBalanced() {
            return totalDebits.compareTo(totalCredits) == 0;
        }
    }
}
