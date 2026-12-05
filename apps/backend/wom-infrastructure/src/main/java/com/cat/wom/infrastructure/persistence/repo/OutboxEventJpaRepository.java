package com.cat.wom.infrastructure.persistence.repo;

import com.cat.wom.infrastructure.persistence.entity.OutboxEventEntity;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.Instant;
import java.util.List;
import java.util.Optional;
import jakarta.persistence.LockModeType;

public interface OutboxEventJpaRepository extends JpaRepository<OutboxEventEntity, Long> {

    /**
     * Claims due rows for one dispatcher. {@code FOR UPDATE SKIP LOCKED} makes two
     * workers skip each other's rows instead of delivering the same event twice.
     * Rows that already used all their attempts are left for the review sweeper.
     */
    @Query(value = """
            select * from integration.outbox_events
            where status = 'PENDING' and next_attempt_at <= :now and attempts < :maxAttempts
            order by event_id
            limit :limit
            for update skip locked
            """, nativeQuery = true)
    List<OutboxEventEntity> lockDue(@Param("now") Instant now, @Param("limit") int limit,
                                   @Param("maxAttempts") int maxAttempts);

    /** Lock the current claim during acknowledgement so reclaim and stale ack serialize. */
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("""
            select event from OutboxEventEntity event
            where event.eventId = :eventId and event.status = 'IN_PROGRESS'
              and event.claimToken = :claimToken and event.leaseUntil > :now
            """)
    Optional<OutboxEventEntity> findOwnedForUpdate(@Param("eventId") long eventId,
                                                    @Param("claimToken") String claimToken,
                                                    @Param("now") Instant now);

    /**
     * Expired leases go back to PENDING. The attempt was already counted at claim
     * time, so a crash cannot retry forever without the bound.
     */
    @Modifying(clearAutomatically = true, flushAutomatically = true)
    @Query(value = """
            update integration.outbox_events
            set status = 'PENDING', worker_id = null, claim_token = null, lease_until = null,
                last_outcome = 'LEASE_EXPIRED', last_error_code = 'LEASE_EXPIRED'
            where status = 'IN_PROGRESS' and lease_until < :now
            """, nativeQuery = true)
    int recoverExpired(@Param("now") Instant now);

    @Modifying(clearAutomatically = true, flushAutomatically = true)
    @Query(value = """
            update integration.outbox_events
            set status = 'REVIEW', worker_id = null, claim_token = null, lease_until = null,
                last_outcome = 'MAX_ATTEMPTS', last_error_code = 'MAX_ATTEMPTS'
            where status = 'PENDING' and attempts >= :maxAttempts
            """, nativeQuery = true)
    int moveExhaustedToReview(@Param("maxAttempts") int maxAttempts);

    long countByStatus(String status);

    @Query(value = """
            select count(*) from integration.outbox_events
            where status = 'IN_PROGRESS' and lease_until < :now
            """, nativeQuery = true)
    long countExpiredLeases(@Param("now") Instant now);

    @Query(value = """
            select status, count(*) from integration.outbox_events group by status
            """, nativeQuery = true)
    List<Object[]> countGroupedByStatus();

    List<OutboxEventEntity> findTop50ByOrderByEventIdDesc();
}
