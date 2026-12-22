package com.aurenor.ledger.adapter.persistence;

import com.aurenor.ledger.domain.JournalEntry;
import com.aurenor.ledger.domain.Posting;
import com.aurenor.ledger.domain.Side;
import jakarta.persistence.CascadeType;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.Id;
import jakarta.persistence.OneToMany;
import jakarta.persistence.OrderBy;
import jakarta.persistence.Table;

import java.time.Instant;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

/** Insert-only. The application never updates or deletes journal entries. */
@Entity
@Table(name = "journal_entry")
public class JournalEntryEntity {

    @Id
    private UUID id;

    @Column(name = "external_reference", nullable = false, unique = true)
    private String externalReference;

    @Column(name = "booking_date", nullable = false)
    private LocalDate bookingDate;

    @Column(name = "value_date", nullable = false)
    private LocalDate valueDate;

    @Column(nullable = false)
    private String description;

    @Column(name = "created_by", nullable = false)
    private String createdBy;

    @Column(name = "created_at", nullable = false)
    private Instant createdAt;

    @OneToMany(mappedBy = "entry", cascade = CascadeType.ALL, fetch = FetchType.EAGER)
    @OrderBy("lineNo ASC")
    private List<PostingEntity> postings = new ArrayList<>();

    protected JournalEntryEntity() {
    }

    static JournalEntryEntity from(JournalEntry entry) {
        JournalEntryEntity e = new JournalEntryEntity();
        e.id = entry.id();
        e.externalReference = entry.externalReference();
        e.bookingDate = entry.bookingDate();
        e.valueDate = entry.valueDate();
        e.description = entry.description() == null ? "" : entry.description();
        e.createdBy = entry.createdBy() == null ? "unknown" : entry.createdBy();
        e.createdAt = entry.createdAt();
        int line = 1;
        for (Posting p : entry.postings()) {
            e.postings.add(new PostingEntity(e, line++, p.accountNumber(), p.side().name(), p.amount(), p.currency()));
        }
        return e;
    }

    JournalEntry toDomain() {
        List<Posting> lines = postings.stream()
                .map(p -> new Posting(p.getAccountNumber(), Side.valueOf(p.getSide()), p.getAmount(), p.getCurrency()))
                .toList();
        return new JournalEntry(id, externalReference, bookingDate, valueDate, description, lines, createdBy, createdAt);
    }

    UUID getId() { return id; }
    String getExternalReference() { return externalReference; }
    LocalDate getBookingDate() { return bookingDate; }
    String getDescription() { return description; }
    Instant getCreatedAt() { return createdAt; }
}
