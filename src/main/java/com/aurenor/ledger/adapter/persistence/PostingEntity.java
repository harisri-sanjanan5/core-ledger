package com.aurenor.ledger.adapter.persistence;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;

import java.math.BigDecimal;

@Entity
@Table(name = "posting")
public class PostingEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "entry_id", nullable = false)
    private JournalEntryEntity entry;

    @Column(name = "line_no", nullable = false)
    private int lineNo;

    @Column(name = "account_number", nullable = false)
    private String accountNumber;

    @Column(nullable = false)
    private String side;

    @Column(nullable = false, precision = 19, scale = 2)
    private BigDecimal amount;

    @Column(nullable = false)
    private String currency;

    protected PostingEntity() {
    }

    PostingEntity(JournalEntryEntity entry, int lineNo, String accountNumber, String side, BigDecimal amount,
                  String currency) {
        this.entry = entry;
        this.lineNo = lineNo;
        this.accountNumber = accountNumber;
        this.side = side;
        this.amount = amount;
        this.currency = currency;
    }

    JournalEntryEntity getEntry() { return entry; }
    int getLineNo() { return lineNo; }
    String getAccountNumber() { return accountNumber; }
    String getSide() { return side; }
    BigDecimal getAmount() { return amount; }
    String getCurrency() { return currency; }
}
