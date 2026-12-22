package com.aurenor.ledger.adapter.persistence;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

interface LedgerAccountJpaRepository extends JpaRepository<LedgerAccountEntity, String> {
    List<LedgerAccountEntity> findByCustomerIdOrderByAccountNumber(String customerId);
}

interface JournalEntryJpaRepository extends JpaRepository<JournalEntryEntity, UUID> {
    Optional<JournalEntryEntity> findByExternalReference(String externalReference);
}

interface PostingJpaRepository extends JpaRepository<PostingEntity, Long> {
    @Query("select p from PostingEntity p join fetch p.entry e where p.accountNumber = :account "
            + "order by e.bookingDate asc, e.createdAt asc, p.lineNo asc")
    List<PostingEntity> findForAccount(@Param("account") String account);
}

interface HoldJpaRepository extends JpaRepository<HoldEntity, UUID> {
    List<HoldEntity> findByAccountNumberOrderByCreatedAt(String accountNumber);
}
