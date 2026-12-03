package com.cat.wom.credit.infrastructure;

import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;

public interface JpaCreditAuditJpaRepository extends JpaRepository<CreditAuditEntity, Long> {

    List<CreditAuditEntity> findByEntityTypeAndEntityIdOrderByAuditIdAsc(String entityType, long entityId);
}
