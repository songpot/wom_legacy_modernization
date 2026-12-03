package com.cat.wom.credit.domain;

import java.util.Optional;

public interface CreditRecordRepository {

    Optional<CreditRecord> findById(long id);

    PageResult<CreditRecord> search(CreditSearchCriteria criteria);

    CreditRecord save(CreditRecord record);

    long count();
}
