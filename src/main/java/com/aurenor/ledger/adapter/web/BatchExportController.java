package com.aurenor.ledger.adapter.web;

import com.aurenor.ledger.application.LedgerService;
import com.aurenor.ledger.application.LedgerStore;
import com.aurenor.ledger.application.LedgerViews;
import com.aurenor.ledger.domain.LedgerAccount;
import com.google.common.base.Strings;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.http.MediaType;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.Comparator;

/**
 * Feeds the legacy end-of-day interest batch (legacy/intaccr). Writes the ACCTBAL record layout from the
 * ACCTREC copybook: account X(10), product X(4), balance 9(13)V99, rate 9V9(6), basis 9(3). Implied decimals.
 */
@RestController
@RequestMapping("/api/v1/batch")
@Tag(name = "Batch", description = "Interfaces to end-of-day batch")
public class BatchExportController {

    private final LedgerStore store;
    private final LedgerService ledger;

    public BatchExportController(LedgerStore store, LedgerService ledger) {
        this.store = store;
        this.ledger = ledger;
    }

    @Operation(summary = "ACCTBAL file for the INTACCR interest-accrual batch")
    @GetMapping(path = "/acctbal", produces = MediaType.TEXT_PLAIN_VALUE)
    public String acctbal() {
        StringBuilder file = new StringBuilder();
        store.allAccounts().stream()
                .filter(LedgerAccount::isCustomerAccount)
                .filter(a -> a.status() == LedgerAccount.Status.ACTIVE && a.interestRate().signum() > 0)
                .sorted(Comparator.comparing(LedgerAccount::accountNumber))
                .forEach(account -> {
                    LedgerViews.AccountBalance balance = ledger.balance(account.accountNumber());
                    if (balance.ledgerBalance().signum() > 0) {
                        file.append(record(account, balance.ledgerBalance())).append('\n');
                    }
                });
        return file.toString();
    }

    static String record(LedgerAccount account, BigDecimal balance) {
        return Strings.padEnd(account.accountNumber(), 10, ' ')
                + Strings.padEnd(account.product(), 4, ' ')
                + implied(balance, 2, 15)
                + implied(account.interestRate(), 6, 7)
                + Strings.padStart(Integer.toString(account.dayCountBasis()), 3, '0');
    }

    private static String implied(BigDecimal value, int decimals, int width) {
        String digits = value.setScale(decimals, RoundingMode.UNNECESSARY).movePointRight(decimals).toBigIntegerExact().toString();
        return Strings.padStart(digits, width, '0');
    }
}
