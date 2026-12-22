package com.aurenor.ledger.domain;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.util.UUID;

/** A posting as seen from one account's history, with the entry details it belongs to. */
public record AccountPosting(UUID entryId, String externalReference, LocalDate bookingDate, Instant createdAt,
                             int lineNo, String description, Side side, BigDecimal amount) {
}
