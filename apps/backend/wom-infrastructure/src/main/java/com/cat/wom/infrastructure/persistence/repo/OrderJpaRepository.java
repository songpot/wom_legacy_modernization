package com.cat.wom.infrastructure.persistence.repo;

import com.cat.wom.infrastructure.persistence.entity.OrderEntity;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.Optional;

public interface OrderJpaRepository extends JpaRepository<OrderEntity, Long> {

    Optional<OrderEntity> findByIdempotencyKey(String idempotencyKey);

    long countByStatus(String status);

    @Query("""
            select o from OrderEntity o
            where (:correlationId is null or o.correlationId = :correlationId)
              and (:idempotencyKey is null or o.idempotencyKey = :idempotencyKey)
              and (:status is null or o.status = :status)
            """)
    Page<OrderEntity> search(@Param("correlationId") String correlationId,
                             @Param("idempotencyKey") String idempotencyKey,
                             @Param("status") String status,
                             Pageable pageable);
}
