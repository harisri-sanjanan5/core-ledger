package com.aurenor.ledger.adapter.web;

import com.aurenor.ledger.adapter.web.ApiModels.AccountView;
import com.aurenor.ledger.adapter.web.ApiModels.HoldRequest;
import com.aurenor.ledger.adapter.web.ApiModels.HoldView;
import com.aurenor.ledger.adapter.web.ApiModels.JournalEntryRequest;
import com.aurenor.ledger.adapter.web.ApiModels.JournalEntryView;
import com.aurenor.ledger.adapter.web.ApiModels.PostingLine;
import com.aurenor.ledger.adapter.web.ApiModels.TransactionView;
import com.aurenor.ledger.application.LedgerService;
import com.aurenor.ledger.application.LedgerViews;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/api/v1")
@Tag(name = "Ledger", description = "Accounts, balances, transactions, journal entries and holds")
public class LedgerController {

    private final LedgerService ledger;
    private final LedgerOperations operations;

    public LedgerController(LedgerService ledger, LedgerOperations operations) {
        this.ledger = ledger;
        this.operations = operations;
    }

    @Operation(summary = "A customer's accounts with ledger and available balances")
    @GetMapping("/accounts")
    public List<AccountView> accounts(@RequestParam String customerId) {
        return ledger.customerBalances(customerId).stream().map(AccountView::from).toList();
    }

    @Operation(summary = "One account with balances")
    @GetMapping("/accounts/{accountNumber}")
    public AccountView account(@PathVariable String accountNumber) {
        return AccountView.from(ledger.balance(accountNumber));
    }

    @Operation(summary = "Account transactions, newest first, with running balance")
    @GetMapping("/accounts/{accountNumber}/transactions")
    public List<TransactionView> transactions(@PathVariable String accountNumber) {
        return ledger.statement(accountNumber).stream().map(TransactionView::from).toList();
    }

    @Operation(summary = "Post a balanced journal entry (idempotent on externalReference)")
    @PostMapping("/journal-entries")
    public ResponseEntity<JournalEntryView> post(@Valid @RequestBody JournalEntryRequest request,
                                                 @RequestHeader(value = "X-Caller", required = false) String caller) {
        LedgerService.PostingResult result = operations.post(request.externalReference(), request.bookingDate(),
                request.description(), request.postings().stream().map(PostingLine::toDomain).toList(),
                caller == null ? "api" : caller);
        return ResponseEntity.status(result.duplicate() ? HttpStatus.OK : HttpStatus.CREATED)
                .body(JournalEntryView.from(result.entry(), result.duplicate()));
    }

    @Operation(summary = "Holds on an account")
    @GetMapping("/accounts/{accountNumber}/holds")
    public List<HoldView> holds(@PathVariable String accountNumber) {
        return ledger.holds(accountNumber).stream().map(HoldView::from).toList();
    }

    @Operation(summary = "Place a hold against the available balance")
    @PostMapping("/accounts/{accountNumber}/holds")
    public ResponseEntity<HoldView> placeHold(@PathVariable String accountNumber, @Valid @RequestBody HoldRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(HoldView.from(
                operations.placeHold(accountNumber, request.amount(), request.reason(), request.expiresAt())));
    }

    @Operation(summary = "Release a hold")
    @DeleteMapping("/holds/{id}")
    public HoldView releaseHold(@PathVariable UUID id) {
        return HoldView.from(operations.releaseHold(id));
    }

    @Operation(summary = "Trial balance across the whole ledger")
    @GetMapping("/trial-balance")
    public LedgerViews.TrialBalance trialBalance() {
        return ledger.trialBalance();
    }
}
