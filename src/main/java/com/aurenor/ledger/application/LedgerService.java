package com.aurenor.ledger.application;

import com.aurenor.ledger.application.LedgerViews.AccountBalance;
import com.aurenor.ledger.application.LedgerViews.StatementLine;
import com.aurenor.ledger.application.LedgerViews.TrialBalance;
import com.aurenor.ledger.domain.AccountCategory;
import com.aurenor.ledger.domain.AccountPosting;
import com.aurenor.ledger.domain.Hold;
import com.aurenor.ledger.domain.JournalEntry;
import com.aurenor.ledger.domain.LedgerAccount;
import com.aurenor.ledger.domain.LedgerException;
import com.aurenor.ledger.domain.LedgerException.Code;
import com.aurenor.ledger.domain.Posting;
import com.aurenor.ledger.domain.Side;

import java.math.BigDecimal;
import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Collections;
import java.util.EnumMap;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;

/**
 * Posts journal entries and answers balance questions.
 *
 * Rules enforced on every posting:
 *   - entries balance per currency (in {@link JournalEntry});
 *   - every account exists, is in the posting currency, and is not closed;
 *   - blocked accounts accept credits only;
 *   - a customer account may not be debited below its available balance (no overdrafts);
 *   - the same external reference is posted once; a retry with different content is refused.
 */
public class LedgerService {

    private final LedgerStore store;
    private final Clock clock;

    public LedgerService(LedgerStore store, Clock clock) {
        this.store = store;
        this.clock = clock;
    }

    public record PostingResult(JournalEntry entry, boolean duplicate) {
    }

    public PostingResult post(String externalReference, LocalDate bookingDate, String description,
                              List<Posting> postings, String createdBy) {
        JournalEntry entry = new JournalEntry(UUID.randomUUID(), externalReference, bookingDate, bookingDate,
                description, postings, createdBy, clock.instant());

        Optional<JournalEntry> existing = store.findEntryByExternalReference(externalReference);
        if (existing.isPresent()) {
            if (!existing.get().sameContentAs(entry)) {
                throw new LedgerException(Code.IDEMPOTENCY_CONFLICT,
                        "External reference " + externalReference + " was already posted with different content");
            }
            return new PostingResult(existing.get(), true);
        }

        Map<String, LedgerAccount> accounts = new HashMap<>();
        for (Posting posting : entry.postings()) {
            LedgerAccount account = accounts.computeIfAbsent(posting.accountNumber(), this::requireAccount);
            if (!account.currency().equals(posting.currency())) {
                throw new LedgerException(Code.CURRENCY_MISMATCH,
                        "Account " + account.accountNumber() + " is in " + account.currency() + ", not " + posting.currency());
            }
            if (account.status() == LedgerAccount.Status.CLOSED
                    || (account.status() == LedgerAccount.Status.BLOCKED && posting.side() == Side.DEBIT)) {
                throw new LedgerException(Code.ACCOUNT_NOT_ACTIVE,
                        "Account " + account.accountNumber() + " is " + account.status().name().toLowerCase());
            }
        }
        checkFunds(entry, accounts);
        return new PostingResult(store.saveEntry(entry), false);
    }

    private void checkFunds(JournalEntry entry, Map<String, LedgerAccount> accounts) {
        Map<String, BigDecimal> netChange = new HashMap<>();
        for (Posting p : entry.postings()) {
            LedgerAccount account = accounts.get(p.accountNumber());
            if (account.isCustomerAccount()) {
                netChange.merge(p.accountNumber(), account.signedAmount(p.side(), p.amount()), BigDecimal::add);
            }
        }
        for (Map.Entry<String, BigDecimal> change : netChange.entrySet()) {
            if (change.getValue().signum() < 0) {
                BigDecimal available = balance(change.getKey()).availableBalance();
                if (available.add(change.getValue()).signum() < 0) {
                    throw new LedgerException(Code.INSUFFICIENT_FUNDS,
                            "Insufficient available balance in " + change.getKey());
                }
            }
        }
    }

    public AccountBalance balance(String accountNumber) {
        LedgerAccount account = requireAccount(accountNumber);
        BigDecimal ledger = BigDecimal.ZERO;
        for (AccountPosting p : store.postingsFor(accountNumber)) {
            ledger = ledger.add(account.signedAmount(p.side(), p.amount()));
        }
        BigDecimal held = store.holdsFor(accountNumber).stream()
                .filter(h -> h.status() == Hold.Status.ACTIVE)
                .map(Hold::amount)
                .reduce(BigDecimal.ZERO, BigDecimal::add);
        return new AccountBalance(account, scale(ledger), scale(ledger.subtract(held)));
    }

    public List<AccountBalance> customerBalances(String customerId) {
        return store.findAccountsByCustomer(customerId).stream().map(a -> balance(a.accountNumber())).toList();
    }

    /** Statement lines, newest first, each with the running balance after it. */
    public List<StatementLine> statement(String accountNumber) {
        LedgerAccount account = requireAccount(accountNumber);
        List<StatementLine> lines = new ArrayList<>();
        BigDecimal running = BigDecimal.ZERO;
        for (AccountPosting p : store.postingsFor(accountNumber)) {
            running = running.add(account.signedAmount(p.side(), p.amount()));
            Side customerSide = p.side() == account.category().normalSide() ? Side.CREDIT : Side.DEBIT;
            lines.add(new StatementLine(p.entryId(), p.bookingDate(), p.description(), customerSide, scale(p.amount()),
                    scale(running), p.externalReference()));
        }
        Collections.reverse(lines);
        return lines;
    }

    public Hold placeHold(String accountNumber, BigDecimal amount, String reason, Instant expiresAt) {
        LedgerAccount account = requireAccount(accountNumber);
        if (amount.signum() <= 0 || amount.stripTrailingZeros().scale() > 2) {
            throw new LedgerException(Code.INVALID_ENTRY, "Hold amount must be positive with at most two decimals");
        }
        if (balance(accountNumber).availableBalance().compareTo(amount) < 0) {
            throw new LedgerException(Code.INSUFFICIENT_FUNDS, "Insufficient available balance in " + accountNumber);
        }
        return store.saveHold(new Hold(UUID.randomUUID(), accountNumber, scale(amount), account.currency(), reason,
                clock.instant(), expiresAt, Hold.Status.ACTIVE));
    }

    public Hold releaseHold(UUID holdId) {
        Hold hold = store.findHold(holdId)
                .orElseThrow(() -> new LedgerException(Code.UNKNOWN_HOLD, "Hold " + holdId + " not found"));
        return hold.status() == Hold.Status.RELEASED ? hold : store.saveHold(hold.release());
    }

    public List<Hold> holds(String accountNumber) {
        requireAccount(accountNumber);
        return store.holdsFor(accountNumber);
    }

    public TrialBalance trialBalance() {
        Map<AccountCategory, BigDecimal> byCategory = new EnumMap<>(AccountCategory.class);
        BigDecimal debits = BigDecimal.ZERO;
        BigDecimal credits = BigDecimal.ZERO;
        for (LedgerAccount account : store.allAccounts()) {
            BigDecimal balance = balance(account.accountNumber()).ledgerBalance();
            byCategory.merge(account.category(), balance, BigDecimal::add);
            if (account.category().normalSide() == Side.DEBIT) {
                debits = debits.add(balance);
            } else {
                credits = credits.add(balance);
            }
        }
        return new TrialBalance(LocalDate.now(clock), byCategory, scale(debits), scale(credits));
    }

    private LedgerAccount requireAccount(String accountNumber) {
        return store.findAccount(accountNumber)
                .orElseThrow(() -> new LedgerException(Code.UNKNOWN_ACCOUNT, "Account " + accountNumber + " not found"));
    }

    private static BigDecimal scale(BigDecimal value) {
        return value.setScale(2);
    }
}
