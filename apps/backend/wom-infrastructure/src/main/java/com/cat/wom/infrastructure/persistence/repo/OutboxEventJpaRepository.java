package com.cat.wom.infrastructure.persistence.repo;

import com.cat.wom.infrastructure.persistence.entity.OutboxEventEntity;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.Instant;
import java.util.List;

public interface OutboxEventJpaRepository extends JpaRepository<OutboxEventEntity, Long> {

    /**
     * Claims due rows for one dispatcher. {@code FOR UPDATE SKIP LOCKED} makes two
     * workers skip each other's rows instead of delivering the same event twice.
     */
    @Query(value = """
            select * from integration.outbox_events
            where status = 'PENDING' and next_attempt_at <= :now
            order by event_id
            for update skip locked
            limit :limit
            """, nativeQuery = true)
    List<OutboxEventEntity> lockDue(@Param("now") Instant now, @Param("limit") int limit);

    long countByStatus(String status);
}
