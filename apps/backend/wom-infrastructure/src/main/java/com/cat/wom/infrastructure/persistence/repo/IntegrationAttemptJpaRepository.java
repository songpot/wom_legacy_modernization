package com.cat.wom.infrastructure.persistence.repo;

import com.cat.wom.infrastructure.persistence.entity.IntegrationAttemptEntity;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Collection;
import java.util.List;

public interface IntegrationAttemptJpaRepository extends JpaRepository<IntegrationAttemptEntity, Long> {

    long countByOrderStepId(long orderStepId);

    List<IntegrationAttemptEntity> findByOrderStepIdInOrderByStartedAtDesc(Collection<Long> orderStepIds);
}
