package com.aurenor.ledger.adapter.persistence;

import com.aurenor.ledger.domain.AccountCategory;
import com.aurenor.ledger.domain.LedgerAccount;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

import java.math.BigDecimal;

@Entity
@Table(name = "ledger_account")
public class LedgerAccountEntity {

    @Id
    @Column(name = "account_number")
    private String accountNumber;

    @Column(name = "customer_id")
    private String customerId;

    @Column(nullable = false)
    private String name;

    @Column(nullable = false)
    private String product;

    @Column(nullable = false)
    private String category;

    @Column(nullable = false)
    private String currency;

    @Column(nullable = false)
    private String status;

    @Column(name = "interest_rate", nullable = false, precision = 9, scale = 6)
    private BigDecimal interestRate;

    @Column(name = "day_count_basis", nullable = false)
    private int dayCountBasis;

    protected LedgerAccountEntity() {
    }

    LedgerAccount toDomain() {
        return new LedgerAccount(accountNumber, customerId, name, product, AccountCategory.valueOf(category), currency,
                LedgerAccount.Status.valueOf(status), interestRate, dayCountBasis);
    }
}
