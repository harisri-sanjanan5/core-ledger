package com.aurenor.ledger.adapter.web;

import com.aurenor.ledger.application.LedgerViews;
import com.aurenor.ledger.domain.Hold;
import com.aurenor.ledger.domain.JournalEntry;
import com.aurenor.ledger.domain.Posting;
import com.aurenor.ledger.domain.Side;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

/**
 * Wire formats. Money is serialised as decimal strings ("1284317.42"), never JSON numbers, so that no
 * consumer parses it into a binary floating-point value.
 */
public final class ApiModels {

    private ApiModels() {
    }

    /** Matches digital-banking-portal's Account type. */
    public record AccountView(String accountNumber, String name, String type, String currency, String ledgerBalance,
                              String availableBalance) {
        static AccountView from(LedgerViews.AccountBalance b) {
            String type = switch (b.account().product()) {
                case "SAV1" -> "SAVINGS";
                case "DDA1" -> "CHECKING";
                default -> b.account().category().name();
            };
            return new AccountView(b.account().accountNumber(), b.account().name(), type, b.account().currency(),
                    b.ledgerBalance().toPlainString(), b.availableBalance().toPlainString());
        }
    }

    /** Matches digital-banking-portal's Transaction type. */
    public record TransactionView(String id, LocalDate bookingDate, String description, String direction, String amount,
                                  String balanceAfter, String reference) {
        static TransactionView from(LedgerViews.StatementLine line) {
            return new TransactionView(line.entryId().toString(), line.bookingDate(), line.description(),
                    line.side().name(), line.amount().toPlainString(), line.balanceAfter().toPlainString(), line.reference());
        }
    }

    public record PostingLine(@NotBlank String accountNumber, @NotNull Side side,
                              @NotNull @Positive BigDecimal amount, @NotBlank @Pattern(regexp = "[A-Z]{3}") String currency) {
        Posting toDomain() {
            return new Posting(accountNumber, side, amount, currency);
        }
    }

    public record JournalEntryRequest(@NotBlank @Size(max = 120) String externalReference,
                                      @NotNull LocalDate bookingDate,
                                      @NotBlank @Size(max = 140) String description,
                                      @NotEmpty @Size(min = 2, max = 50) List<@Valid PostingLine> postings) {
    }

    public record JournalEntryView(UUID id, String externalReference, LocalDate bookingDate, String description,
                                   List<PostingLineView> postings, boolean duplicate) {
        static JournalEntryView from(JournalEntry e, boolean duplicate) {
            return new JournalEntryView(e.id(), e.externalReference(), e.bookingDate(), e.description(),
                    e.postings().stream().map(PostingLineView::from).toList(), duplicate);
        }
    }

    public record PostingLineView(String accountNumber, String side, String amount, String currency) {
        static PostingLineView from(Posting p) {
            return new PostingLineView(p.accountNumber(), p.side().name(), p.amount().toPlainString(), p.currency());
        }
    }

    public record HoldRequest(@NotNull @Positive BigDecimal amount, @NotBlank @Size(max = 140) String reason,
                              Instant expiresAt) {
    }

    public record HoldView(UUID id, String accountNumber, String amount, String currency, String reason,
                           Instant createdAt, Instant expiresAt, String status) {
        static HoldView from(Hold h) {
            return new HoldView(h.id(), h.accountNumber(), h.amount().toPlainString(), h.currency(), h.reason(),
                    h.createdAt(), h.expiresAt(), h.status().name());
        }
    }
}
