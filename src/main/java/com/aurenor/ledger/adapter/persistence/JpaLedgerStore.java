package com.aurenor.ledger.adapter.persistence;

import com.aurenor.ledger.application.LedgerStore;
import com.aurenor.ledger.domain.AccountPosting;
import com.aurenor.ledger.domain.Hold;
import com.aurenor.ledger.domain.JournalEntry;
import com.aurenor.ledger.domain.LedgerAccount;
import com.aurenor.ledger.domain.Side;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Repository
@Transactional
class JpaLedgerStore implements LedgerStore {

    private final LedgerAccountJpaRepository accounts;
    private final JournalEntryJpaRepository entries;
    private final PostingJpaRepository postings;
    private final HoldJpaRepository holds;

    JpaLedgerStore(LedgerAccountJpaRepository accounts, JournalEntryJpaRepository entries, PostingJpaRepository postings,
                   HoldJpaRepository holds) {
        this.accounts = accounts;
        this.entries = entries;
        this.postings = postings;
        this.holds = holds;
    }

    @Override
    @Transactional(readOnly = true)
    public Optional<LedgerAccount> findAccount(String accountNumber) {
        return accounts.findById(accountNumber).map(LedgerAccountEntity::toDomain);
    }

    @Override
    @Transactional(readOnly = true)
    public List<LedgerAccount> findAccountsByCustomer(String customerId) {
        return accounts.findByCustomerIdOrderByAccountNumber(customerId).stream().map(LedgerAccountEntity::toDomain).toList();
    }

    @Override
    @Transactional(readOnly = true)
    public List<LedgerAccount> allAccounts() {
        return accounts.findAll().stream().map(LedgerAccountEntity::toDomain).toList();
    }

    @Override
    @Transactional(readOnly = true)
    public Optional<JournalEntry> findEntryByExternalReference(String externalReference) {
        return entries.findByExternalReference(externalReference).map(JournalEntryEntity::toDomain);
    }

    @Override
    public JournalEntry saveEntry(JournalEntry entry) {
        entries.save(JournalEntryEntity.from(entry));
        return entry;
    }

    @Override
    @Transactional(readOnly = true)
    public List<AccountPosting> postingsFor(String accountNumber) {
        return postings.findForAccount(accountNumber).stream()
                .map(p -> new AccountPosting(p.getEntry().getId(), p.getEntry().getExternalReference(),
                        p.getEntry().getBookingDate(), p.getEntry().getCreatedAt(), p.getLineNo(),
                        p.getEntry().getDescription(), Side.valueOf(p.getSide()), p.getAmount()))
                .toList();
    }

    @Override
    public Hold saveHold(Hold hold) {
        holds.save(HoldEntity.from(hold));
        return hold;
    }

    @Override
    @Transactional(readOnly = true)
    public Optional<Hold> findHold(UUID id) {
        return holds.findById(id).map(HoldEntity::toDomain);
    }

    @Override
    @Transactional(readOnly = true)
    public List<Hold> holdsFor(String accountNumber) {
        return holds.findByAccountNumberOrderByCreatedAt(accountNumber).stream().map(HoldEntity::toDomain).toList();
    }
}
