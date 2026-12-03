package com.cat.wom.credit.infrastructure;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;

public interface JpaCreditRecordJpaRepository
        extends JpaRepository<CreditRecordEntity, Long>, JpaSpecificationExecutor<CreditRecordEntity> {
}
