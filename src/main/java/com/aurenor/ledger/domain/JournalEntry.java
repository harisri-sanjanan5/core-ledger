package com.aurenor.ledger.domain;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.UUID;

/**
 * An immutable, balanced set of postings. Entries are never updated or deleted; corrections are new
 * reversing entries. The external reference makes posting idempotent for upstream systems.
 */
public record JournalEntry(
        UUID id,
        String externalReference,
        LocalDate bookingDate,
        LocalDate valueDate,
        String description,
        List<Posting> postings,
        String createdBy,
        Instant createdAt) {

    public JournalEntry {
        Objects.requireNonNull(id, "id");
        Objects.requireNonNull(externalReference, "externalReference");
        Objects.requireNonNull(bookingDate, "bookingDate");
        valueDate = valueDate == null ? bookingDate : valueDate;
        postings = List.copyOf(postings);
        validate(postings);
    }

    private static void validate(List<Posting> postings) {
        if (postings.size() < 2) {
            throw new LedgerException(LedgerException.Code.INVALID_ENTRY, "A journal entry needs at least two postings");
        }
        Map<String, BigDecimal> netByCurrency = new HashMap<>();
        for (Posting p : postings) {
            if (p.amount().signum() <= 0) {
                throw new LedgerException(LedgerException.Code.INVALID_ENTRY, "Posting amounts must be positive");
            }
            if (p.amount().stripTrailingZeros().scale() > 2) {
                throw new LedgerException(LedgerException.Code.INVALID_ENTRY, "Posting amounts have at most two decimals");
            }
            BigDecimal signed = p.side() == Side.DEBIT ? p.amount() : p.amount().negate();
            netByCurrency.merge(p.currency(), signed, BigDecimal::add);
        }
        netByCurrency.forEach((currency, net) -> {
            if (net.signum() != 0) {
                throw new LedgerException(LedgerException.Code.UNBALANCED,
                        "Debits and credits differ by " + net.abs().toPlainString() + " " + currency);
            }
        });
    }

    /** True when another entry carries the same accounting content (used for idempotent retries). */
    public boolean sameContentAs(JournalEntry other) {
        return bookingDate.equals(other.bookingDate)
                && normalised(postings).equals(normalised(other.postings));
    }

    private static List<String> normalised(List<Posting> postings) {
        return postings.stream()
                .map(p -> p.accountNumber() + "|" + p.side() + "|" + p.amount().stripTrailingZeros().toPlainString()
                        + "|" + p.currency())
                .sorted()
                .toList();
    }
}
