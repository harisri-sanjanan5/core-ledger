package com.aurenor.ledger.application;

import com.aurenor.ledger.domain.AccountPosting;
import com.aurenor.ledger.domain.Hold;
import com.aurenor.ledger.domain.JournalEntry;
import com.aurenor.ledger.domain.LedgerAccount;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

/** Port: persistence for accounts, journal entries and holds. */
public interface LedgerStore {

    Optional<LedgerAccount> findAccount(String accountNumber);

    List<LedgerAccount> findAccountsByCustomer(String customerId);

    List<LedgerAccount> allAccounts();

    Optional<JournalEntry> findEntryByExternalReference(String externalReference);

    JournalEntry saveEntry(JournalEntry entry);

    /** Postings to one account in booking order (booking date, then creation time, then line). */
    List<AccountPosting> postingsFor(String accountNumber);

    Hold saveHold(Hold hold);

    Optional<Hold> findHold(UUID id);

    List<Hold> holdsFor(String accountNumber);
}
