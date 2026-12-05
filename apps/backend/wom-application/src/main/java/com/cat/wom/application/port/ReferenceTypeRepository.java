package com.cat.wom.application.port;

import com.cat.wom.domain.basedata.ReferenceType;
import com.cat.wom.domain.shared.PageRequest;
import com.cat.wom.domain.shared.PageResult;

import java.util.Optional;

public interface ReferenceTypeRepository {

    PageResult<ReferenceType> search(String typeLabel, PageRequest page);

    Optional<ReferenceType> findById(long typeId);

    boolean existsByLabel(String typeLabel);

    long nextTypeId();

    ReferenceType save(ReferenceType referenceType);

    void delete(long typeId);
}
