package com.aurenor.ledger.adapter.inmemory;

import com.aurenor.ledger.application.LedgerStore;
import com.aurenor.ledger.domain.AccountPosting;
import com.aurenor.ledger.domain.Hold;
import com.aurenor.ledger.domain.JournalEntry;
import com.aurenor.ledger.domain.LedgerAccount;
import com.aurenor.ledger.domain.Posting;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.CopyOnWriteArrayList;

/** In-memory store for unit tests. */
public class InMemoryLedgerStore implements LedgerStore {

    private final Map<String, LedgerAccount> accounts = new ConcurrentHashMap<>();
    private final List<JournalEntry> entries = new CopyOnWriteArrayList<>();
    private final Map<UUID, Hold> holds = new ConcurrentHashMap<>();

    public InMemoryLedgerStore add(LedgerAccount account) {
        accounts.put(account.accountNumber(), account);
        return this;
    }

    @Override
    public Optional<LedgerAccount> findAccount(String accountNumber) {
        return Optional.ofNullable(accounts.get(accountNumber));
    }

    @Override
    public List<LedgerAccount> findAccountsByCustomer(String customerId) {
        return accounts.values().stream()
                .filter(a -> Objects.equals(customerId, a.customerId()))
                .sorted(Comparator.comparing(LedgerAccount::accountNumber))
                .toList();
    }

    @Override
    public List<LedgerAccount> allAccounts() {
        return List.copyOf(accounts.values());
    }

    @Override
    public Optional<JournalEntry> findEntryByExternalReference(String externalReference) {
        return entries.stream().filter(e -> e.externalReference().equals(externalReference)).findFirst();
    }

    @Override
    public JournalEntry saveEntry(JournalEntry entry) {
        entries.add(entry);
        return entry;
    }

    @Override
    public List<AccountPosting> postingsFor(String accountNumber) {
        List<AccountPosting> result = new ArrayList<>();
        for (JournalEntry entry : entries) {
            List<Posting> postings = entry.postings();
            for (int line = 0; line < postings.size(); line++) {
                Posting p = postings.get(line);
                if (p.accountNumber().equals(accountNumber)) {
                    result.add(new AccountPosting(entry.id(), entry.externalReference(), entry.bookingDate(),
                            entry.createdAt(), line + 1, entry.description(), p.side(), p.amount()));
                }
            }
        }
        result.sort(Comparator.comparing(AccountPosting::bookingDate)
                .thenComparing(AccountPosting::createdAt)
                .thenComparing(AccountPosting::lineNo));
        return result;
    }

    @Override
    public Hold saveHold(Hold hold) {
        holds.put(hold.id(), hold);
        return hold;
    }

    @Override
    public Optional<Hold> findHold(UUID id) {
        return Optional.ofNullable(holds.get(id));
    }

    @Override
    public List<Hold> holdsFor(String accountNumber) {
        return holds.values().stream()
                .filter(h -> h.accountNumber().equals(accountNumber))
                .sorted(Comparator.comparing(Hold::createdAt))
                .toList();
    }
}
