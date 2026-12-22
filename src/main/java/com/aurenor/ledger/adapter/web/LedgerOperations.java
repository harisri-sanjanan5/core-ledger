package com.aurenor.ledger.adapter.web;

import com.aurenor.ledger.application.LedgerService;
import com.aurenor.ledger.domain.Hold;
import com.aurenor.ledger.domain.Posting;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Isolation;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

/**
 * Transaction boundary for write use cases. Postings run SERIALIZABLE so that two concurrent debits cannot both
 * pass the available-balance check against the same starting balance.
 */
@Service
public class LedgerOperations {

    private final LedgerService ledger;

    public LedgerOperations(LedgerService ledger) {
        this.ledger = ledger;
    }

    @Transactional(isolation = Isolation.SERIALIZABLE)
    public LedgerService.PostingResult post(String externalReference, LocalDate bookingDate, String description,
                                            List<Posting> postings, String createdBy) {
        return ledger.post(externalReference, bookingDate, description, postings, createdBy);
    }

    @Transactional(isolation = Isolation.SERIALIZABLE)
    public Hold placeHold(String accountNumber, BigDecimal amount, String reason, Instant expiresAt) {
        return ledger.placeHold(accountNumber, amount, reason, expiresAt);
    }

    @Transactional
    public Hold releaseHold(UUID id) {
        return ledger.releaseHold(id);
    }
}
