package com.aurenor.ledger.domain;

import org.junit.jupiter.api.Test;

import java.time.Instant;
import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class JournalEntryTest {

    private static JournalEntry entry(List<Posting> postings) {
        return new JournalEntry(UUID.randomUUID(), "ref-1", LocalDate.of(2026, 12, 21), null, "test", postings, "test",
                Instant.EPOCH);
    }

    @Test
    void balancedEntryIsAccepted() {
        JournalEntry e = entry(List.of(Posting.debit("A", "100.00", "USD"), Posting.credit("B", "100.00", "USD")));
        assertEquals(LocalDate.of(2026, 12, 21), e.valueDate());
    }

    @Test
    void multiLegEntryBalances() {
        entry(List.of(Posting.debit("A", "100.00", "USD"), Posting.credit("B", "99.00", "USD"),
                Posting.credit("FEES", "1.00", "USD")));
    }

    @Test
    void unbalancedEntryIsRefused() {
        LedgerException e = assertThrows(LedgerException.class,
                () -> entry(List.of(Posting.debit("A", "100.00", "USD"), Posting.credit("B", "99.99", "USD"))));
        assertEquals(LedgerException.Code.UNBALANCED, e.code());
    }

    @Test
    void currenciesMustBalanceSeparately() {
        LedgerException e = assertThrows(LedgerException.class,
                () -> entry(List.of(Posting.debit("A", "100.00", "USD"), Posting.credit("B", "100.00", "EUR"))));
        assertEquals(LedgerException.Code.UNBALANCED, e.code());
    }

    @Test
    void singlePostingZeroAndSubCentAmountsAreInvalid() {
        assertEquals(LedgerException.Code.INVALID_ENTRY, assertThrows(LedgerException.class,
                () -> entry(List.of(Posting.debit("A", "1.00", "USD")))).code());
        assertEquals(LedgerException.Code.INVALID_ENTRY, assertThrows(LedgerException.class,
                () -> entry(List.of(Posting.debit("A", "0.00", "USD"), Posting.credit("B", "0.00", "USD")))).code());
        assertEquals(LedgerException.Code.INVALID_ENTRY, assertThrows(LedgerException.class,
                () -> entry(List.of(Posting.debit("A", "1.005", "USD"), Posting.credit("B", "1.005", "USD")))).code());
    }

    @Test
    void sameContentIgnoresPostingOrderAndTrailingZeros() {
        JournalEntry a = entry(List.of(Posting.debit("A", "100.00", "USD"), Posting.credit("B", "100.00", "USD")));
        JournalEntry b = entry(List.of(Posting.credit("B", "100", "USD"), Posting.debit("A", "100.0", "USD")));
        JournalEntry c = entry(List.of(Posting.debit("A", "100.01", "USD"), Posting.credit("B", "100.01", "USD")));
        assertTrue(a.sameContentAs(b));
        assertFalse(a.sameContentAs(c));
    }

    @Test
    void categoryNormalSides() {
        assertEquals(Side.DEBIT, AccountCategory.ASSET.normalSide());
        assertEquals(Side.CREDIT, AccountCategory.LIABILITY.normalSide());
        assertEquals(Side.CREDIT, AccountCategory.INCOME.normalSide());
        assertEquals(Side.DEBIT, AccountCategory.EXPENSE.normalSide());
        assertEquals(Side.CREDIT, Side.DEBIT.opposite());
    }
}
