package com.cat.wom.infrastructure.persistence.repo;

import com.cat.wom.infrastructure.persistence.entity.IntegrationAttemptEntity;
import org.springframework.data.jpa.repository.JpaRepository;

public interface IntegrationAttemptJpaRepository extends JpaRepository<IntegrationAttemptEntity, Long> {

    long countByOrderStepId(long orderStepId);
}
