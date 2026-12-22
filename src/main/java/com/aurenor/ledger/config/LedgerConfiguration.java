package com.aurenor.ledger.config;

import com.aurenor.ledger.application.LedgerService;
import com.aurenor.ledger.application.LedgerStore;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import java.time.Clock;

/** Wires the framework-free ledger core into Spring. */
@Configuration
public class LedgerConfiguration {

    @Bean
    Clock clock() {
        return Clock.systemUTC();
    }

    @Bean
    LedgerService ledgerService(LedgerStore store, Clock clock) {
        return new LedgerService(store, clock);
    }
}
