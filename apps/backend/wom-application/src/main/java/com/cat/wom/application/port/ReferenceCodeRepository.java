package com.cat.wom.application.port;

import com.cat.wom.domain.basedata.ReferenceCode;
import com.cat.wom.domain.shared.PageRequest;
import com.cat.wom.domain.shared.PageResult;

import java.util.List;
import java.util.Map;
import java.util.Optional;

public interface ReferenceCodeRepository {

    PageResult<ReferenceCode> search(Long referenceTypeId, String codeLabel, PageRequest page);

    Optional<ReferenceCode> find(long referenceTypeId, long referenceCode);

    List<ReferenceCode> findByType(long referenceTypeId);

    ReferenceCode save(ReferenceCode referenceCode);

    /** Labels for the given codes of a reference type (used by Event Info grids). */
    Map<Long, String> labels(long referenceTypeId);

    long nextCode(long referenceTypeId);

    long countByType(long referenceTypeId);
}
