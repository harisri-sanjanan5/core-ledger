package com.aurenor.ledger.application;

import com.aurenor.ledger.TestLedger;
import com.aurenor.ledger.application.LedgerViews.StatementLine;
import com.aurenor.ledger.domain.AccountCategory;
import com.aurenor.ledger.domain.Hold;
import com.aurenor.ledger.domain.LedgerException;
import com.aurenor.ledger.domain.Posting;
import com.aurenor.ledger.domain.Side;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.util.List;

import static com.aurenor.ledger.TestLedger.ACH_CLEARING;
import static com.aurenor.ledger.TestLedger.BLOCKED;
import static com.aurenor.ledger.TestLedger.CASH_AT_FED;
import static com.aurenor.ledger.TestLedger.CLOSED;
import static com.aurenor.ledger.TestLedger.EUR_ACCOUNT;
import static com.aurenor.ledger.TestLedger.FEE_INCOME;
import static com.aurenor.ledger.TestLedger.OPERATING;
import static com.aurenor.ledger.TestLedger.PAYROLL;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class LedgerServiceTest {

    private static final LocalDate DAY = LocalDate.of(2026, 12, 21);

    private LedgerService ledger;

    @BeforeEach
    void setUp() {
        ledger = new LedgerService(TestLedger.store(), TestLedger.clock());
        ledger.post("open-operating", DAY.minusDays(20), "Opening balance",
                List.of(Posting.debit(CASH_AT_FED, "10000.00", "USD"), Posting.credit(OPERATING, "10000.00", "USD")), "migration");
    }

    private static BigDecimal usd(String value) {
        return new BigDecimal(value);
    }

    @Test
    void creditIncreasesAndDebitDecreasesCustomerBalance() {
        ledger.post("ach-out-1", DAY, "ACH to supplier",
                List.of(Posting.debit(OPERATING, "2500.00", "USD"), Posting.credit(ACH_CLEARING, "2500.00", "USD")), "payments-hub");

        assertEquals(usd("7500.00"), ledger.balance(OPERATING).ledgerBalance());
        assertEquals(usd("2500.00"), ledger.balance(ACH_CLEARING).ledgerBalance());
        assertEquals(usd("10000.00"), ledger.balance(CASH_AT_FED).ledgerBalance());
    }

    @Test
    void overdraftIsRefused() {
        LedgerException e = assertThrows(LedgerException.class, () -> ledger.post("ach-out-2", DAY, "Too much",
                List.of(Posting.debit(OPERATING, "10000.01", "USD"), Posting.credit(ACH_CLEARING, "10000.01", "USD")), "payments-hub"));
        assertEquals(LedgerException.Code.INSUFFICIENT_FUNDS, e.code());
        assertEquals(usd("10000.00"), ledger.balance(OPERATING).ledgerBalance());
    }

    @Test
    void exactAvailableBalanceCanBeSpent() {
        ledger.post("ach-out-3", DAY, "All of it",
                List.of(Posting.debit(OPERATING, "10000.00", "USD"), Posting.credit(ACH_CLEARING, "10000.00", "USD")), "payments-hub");
        assertEquals(usd("0.00"), ledger.balance(OPERATING).ledgerBalance());
    }

    @Test
    void bookTransferBetweenCustomerAccounts() {
        ledger.post("book-1", DAY, "Transfer to payroll",
                List.of(Posting.debit(OPERATING, "4000.00", "USD"), Posting.credit(PAYROLL, "4000.00", "USD")), "portal");
        assertEquals(usd("6000.00"), ledger.balance(OPERATING).ledgerBalance());
        assertEquals(usd("4000.00"), ledger.balance(PAYROLL).ledgerBalance());
    }

    @Test
    void retryWithSameReferenceAndContentIsIdempotent() {
        List<Posting> postings = List.of(Posting.debit(OPERATING, "45.00", "USD"), Posting.credit(FEE_INCOME, "45.00", "USD"));
        LedgerService.PostingResult first = ledger.post("fee-2026-12", DAY, "Monthly fee", postings, "billing");
        LedgerService.PostingResult second = ledger.post("fee-2026-12", DAY, "Monthly fee", postings, "billing");

        assertFalse(first.duplicate());
        assertTrue(second.duplicate());
        assertEquals(first.entry().id(), second.entry().id());
        assertEquals(usd("9955.00"), ledger.balance(OPERATING).ledgerBalance());
    }

    @Test
    void reusedReferenceWithDifferentContentIsRefused() {
        ledger.post("fee-2026-12", DAY, "Monthly fee",
                List.of(Posting.debit(OPERATING, "45.00", "USD"), Posting.credit(FEE_INCOME, "45.00", "USD")), "billing");
        LedgerException e = assertThrows(LedgerException.class, () -> ledger.post("fee-2026-12", DAY, "Monthly fee",
                List.of(Posting.debit(OPERATING, "54.00", "USD"), Posting.credit(FEE_INCOME, "54.00", "USD")), "billing"));
        assertEquals(LedgerException.Code.IDEMPOTENCY_CONFLICT, e.code());
    }

    @Test
    void unknownAccountCurrencyMismatchAndClosedAccountAreRefused() {
        assertEquals(LedgerException.Code.UNKNOWN_ACCOUNT, assertThrows(LedgerException.class, () -> ledger.post("x1", DAY, "x",
                List.of(Posting.debit(OPERATING, "1.00", "USD"), Posting.credit("9999-999", "1.00", "USD")), "t")).code());
        assertEquals(LedgerException.Code.CURRENCY_MISMATCH, assertThrows(LedgerException.class, () -> ledger.post("x2", DAY, "x",
                List.of(Posting.debit(CASH_AT_FED, "1.00", "EUR"), Posting.credit(EUR_ACCOUNT, "1.00", "EUR")), "t")).code());
        assertEquals(LedgerException.Code.ACCOUNT_NOT_ACTIVE, assertThrows(LedgerException.class, () -> ledger.post("x3", DAY, "x",
                List.of(Posting.debit(CASH_AT_FED, "1.00", "USD"), Posting.credit(CLOSED, "1.00", "USD")), "t")).code());
    }

    @Test
    void blockedAccountAcceptsCreditsButNotDebits() {
        ledger.post("in-1", DAY, "Incoming",
                List.of(Posting.debit(CASH_AT_FED, "50.00", "USD"), Posting.credit(BLOCKED, "50.00", "USD")), "t");
        assertEquals(usd("50.00"), ledger.balance(BLOCKED).ledgerBalance());
        assertEquals(LedgerException.Code.ACCOUNT_NOT_ACTIVE, assertThrows(LedgerException.class, () -> ledger.post("out-1", DAY, "x",
                List.of(Posting.debit(BLOCKED, "10.00", "USD"), Posting.credit(ACH_CLEARING, "10.00", "USD")), "t")).code());
    }

    @Test
    void holdsReduceAvailableBalanceUntilReleased() {
        Hold hold = ledger.placeHold(OPERATING, usd("1200.00"), "Card authorisation", TestLedger.NOW.plusSeconds(86_400));
        assertEquals(usd("10000.00"), ledger.balance(OPERATING).ledgerBalance());
        assertEquals(usd("8800.00"), ledger.balance(OPERATING).availableBalance());

        assertThrows(LedgerException.class, () -> ledger.post("ach-out-4", DAY, "Blocked by hold",
                List.of(Posting.debit(OPERATING, "9000.00", "USD"), Posting.credit(ACH_CLEARING, "9000.00", "USD")), "t"));

        ledger.releaseHold(hold.id());
        assertEquals(usd("10000.00"), ledger.balance(OPERATING).availableBalance());
        assertEquals(Hold.Status.RELEASED, ledger.holds(OPERATING).get(0).status());
    }

    @Test
    void holdLargerThanAvailableIsRefused() {
        assertThrows(LedgerException.class,
                () -> ledger.placeHold(OPERATING, usd("10000.01"), "Too big", Instant.parse("2027-01-01T00:00:00Z")));
    }

    @Test
    void statementIsNewestFirstWithRunningBalance() {
        ledger.post("ach-out-5", DAY, "ACH to supplier",
                List.of(Posting.debit(OPERATING, "2500.00", "USD"), Posting.credit(ACH_CLEARING, "2500.00", "USD")), "t");
        ledger.post("in-2", DAY.plusDays(1), "Customer receipt",
                List.of(Posting.debit(CASH_AT_FED, "300.00", "USD"), Posting.credit(OPERATING, "300.00", "USD")), "t");

        List<StatementLine> lines = ledger.statement(OPERATING);

        assertEquals(3, lines.size());
        assertEquals("Customer receipt", lines.get(0).description());
        assertEquals(Side.CREDIT, lines.get(0).side());
        assertEquals(usd("7800.00"), lines.get(0).balanceAfter());
        assertEquals(Side.DEBIT, lines.get(1).side());
        assertEquals(usd("7500.00"), lines.get(1).balanceAfter());
    }

    @Test
    void trialBalanceIsAlwaysInBalance() {
        ledger.post("ach-out-6", DAY, "ACH",
                List.of(Posting.debit(OPERATING, "2500.00", "USD"), Posting.credit(ACH_CLEARING, "2500.00", "USD")), "t");
        ledger.post("fee-1", DAY, "Fee",
                List.of(Posting.debit(OPERATING, "45.00", "USD"), Posting.credit(FEE_INCOME, "45.00", "USD")), "t");

        LedgerViews.TrialBalance tb = ledger.trialBalance();
        assertTrue(tb.isBalanced());
        assertEquals(usd("10000.00"), tb.totalDebits());
        assertEquals(usd("10000.00"), tb.byCategory().get(AccountCategory.ASSET));
    }

    @Test
    void customerBalancesListsOnlyThatCustomersAccounts() {
        assertEquals(5, ledger.customerBalances(TestLedger.CUSTOMER).size());
        assertTrue(ledger.customerBalances("CUST-NOBODY").isEmpty());
    }
}
