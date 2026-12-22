package com.aurenor.ledger.adapter.web;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;

import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * Boots the service on H2 with Flyway migrations and the synthetic December data. Tests share one database,
 * so tests that post entries use accounts no other test asserts on.
 */
@SpringBootTest
@AutoConfigureMockMvc
class LedgerApiIntegrationTest {

    @Autowired
    private MockMvc mvc;

    private static String entry(String reference, String debit, String credit, String amount) {
        return """
                {"externalReference": "%s", "bookingDate": "2026-12-22", "description": "Integration test",
                 "postings": [
                   {"accountNumber": "%s", "side": "DEBIT", "amount": %s, "currency": "USD"},
                   {"accountNumber": "%s", "side": "CREDIT", "amount": %s, "currency": "USD"}]}
                """.formatted(reference, debit, amount, credit, amount);
    }

    @Test
    void listsCustomerAccountsWithDecimalStringBalances() throws Exception {
        mvc.perform(get("/api/v1/accounts").param("customerId", "CUST-1001"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(3))
                .andExpect(jsonPath("$[0].accountNumber").value("4001002001"))
                .andExpect(jsonPath("$[0].type").value("CHECKING"))
                .andExpect(jsonPath("$[0].ledgerBalance").value("1284317.42"))
                .andExpect(jsonPath("$[2].type").value("SAVINGS"))
                .andExpect(jsonPath("$[2].ledgerBalance").value("250000.00"));
    }

    @Test
    void transactionsAreNewestFirstWithRunningBalance() throws Exception {
        mvc.perform(get("/api/v1/accounts/4001002001/transactions"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(10))
                .andExpect(jsonPath("$[0].description").value("ACH CREDIT HALVERSON GROCERS INV 88412"))
                .andExpect(jsonPath("$[0].direction").value("CREDIT"))
                .andExpect(jsonPath("$[0].balanceAfter").value("1284317.42"))
                .andExpect(jsonPath("$[1].direction").value("DEBIT"))
                .andExpect(jsonPath("$[1].balanceAfter").value("1265867.42"));
    }

    @Test
    void postsBalancedEntryAndIsIdempotent() throws Exception {
        String body = entry("it:ach:0001", "4001002003", "2300-100", "2500.00");
        mvc.perform(post("/api/v1/journal-entries").contentType(MediaType.APPLICATION_JSON).content(body))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.duplicate").value(false));
        mvc.perform(post("/api/v1/journal-entries").contentType(MediaType.APPLICATION_JSON).content(body))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.duplicate").value(true));
        mvc.perform(get("/api/v1/accounts/4001002003"))
                .andExpect(jsonPath("$.ledgerBalance").value("125950.00"));
    }

    @Test
    void refusesOverdraftWithProblemDetail() throws Exception {
        mvc.perform(post("/api/v1/journal-entries").contentType(MediaType.APPLICATION_JSON)
                        .content(entry("it:ach:0002", "4001002004", "2300-100", "999999.00")))
                .andExpect(status().isUnprocessableEntity())
                .andExpect(jsonPath("$.code").value("INSUFFICIENT_FUNDS"));
    }

    @Test
    void refusesUnbalancedEntry() throws Exception {
        String body = """
                {"externalReference": "it:bad:0001", "bookingDate": "2026-12-22", "description": "Unbalanced",
                 "postings": [
                   {"accountNumber": "4001002001", "side": "DEBIT", "amount": 10.00, "currency": "USD"},
                   {"accountNumber": "2300-100", "side": "CREDIT", "amount": 9.99, "currency": "USD"}]}
                """;
        mvc.perform(post("/api/v1/journal-entries").contentType(MediaType.APPLICATION_JSON).content(body))
                .andExpect(status().isUnprocessableEntity())
                .andExpect(jsonPath("$.code").value("UNBALANCED"));
    }

    @Test
    void unknownAccountIs404() throws Exception {
        mvc.perform(get("/api/v1/accounts/0000000000"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.code").value("UNKNOWN_ACCOUNT"));
    }

    @Test
    void trialBalanceIsBalanced() throws Exception {
        mvc.perform(get("/api/v1/trial-balance"))
                .andExpect(status().isOk())
                .andExpect(result -> {
                    String json = result.getResponse().getContentAsString();
                    String debits = json.replaceAll(".*\"totalDebits\":([0-9.]+).*", "$1");
                    String credits = json.replaceAll(".*\"totalCredits\":([0-9.]+).*", "$1");
                    assertTrue(new java.math.BigDecimal(debits).compareTo(new java.math.BigDecimal(credits)) == 0, json);
                });
    }

    @Test
    void exportsAcctbalFileForInterestBatch() throws Exception {
        mvc.perform(get("/api/v1/batch/acctbal"))
                .andExpect(status().isOk())
                .andExpect(result -> {
                    String file = result.getResponse().getContentAsString();
                    assertTrue(file.contains("4001002001DDA10000001284317420005000360"), file);
                    assertTrue(file.contains("4001002201SAV10000000250000000042500365"), file);
                    for (String line : file.split("\n")) {
                        assertTrue(line.length() == 39, "Record length " + line.length() + ": " + line);
                    }
                });
    }
}
