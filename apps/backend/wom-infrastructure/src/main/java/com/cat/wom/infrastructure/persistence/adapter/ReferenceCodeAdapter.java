package com.cat.wom.infrastructure.persistence.adapter;

import com.cat.wom.application.port.ReferenceCodeRepository;
import com.cat.wom.domain.basedata.ReferenceCode;
import com.cat.wom.domain.shared.PageRequest;
import com.cat.wom.domain.shared.PageResult;
import com.cat.wom.infrastructure.persistence.entity.ReferenceCodeEntity;
import com.cat.wom.infrastructure.persistence.repo.ReferenceCodeJpaRepository;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Component;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

@Component
public class ReferenceCodeAdapter implements ReferenceCodeRepository {

    private final ReferenceCodeJpaRepository repository;

    public ReferenceCodeAdapter(ReferenceCodeJpaRepository repository) {
        this.repository = repository;
    }

    @Override
    public PageResult<ReferenceCode> search(Long referenceTypeId, String codeLabel, PageRequest page) {
        Pageable pageable = Pageable.ofSize(page.size()).withPage(page.page());
        Page<ReferenceCodeEntity> result = repository.search(referenceTypeId == null ? -1L : referenceTypeId,
                codeLabel == null ? "" : codeLabel, pageable);
        return new PageResult<>(result.getContent().stream().map(ReferenceCodeAdapter::toDomain).toList(),
                result.getTotalElements(), page.page(), page.size());
    }

    @Override
    public Optional<ReferenceCode> find(long referenceTypeId, long referenceCode) {
        return repository.findById(new ReferenceCodeEntity.Key(referenceTypeId, referenceCode))
                .map(ReferenceCodeAdapter::toDomain);
    }

    @Override
    public List<ReferenceCode> findByType(long referenceTypeId) {
        return repository.findByReferenceTypeIdOrderByReferenceCodeAsc(referenceTypeId).stream()
                .map(ReferenceCodeAdapter::toDomain)
                .toList();
    }

    @Override
    public ReferenceCode save(ReferenceCode referenceCode) {
        ReferenceCodeEntity.Key key = new ReferenceCodeEntity.Key(referenceCode.referenceTypeId(),
                referenceCode.referenceCode());
        ReferenceCodeEntity entity = repository.findById(key)
                .orElseGet(() -> ReferenceCodeEntity.of(referenceCode.referenceTypeId(), referenceCode.referenceCode(),
                        referenceCode.codeLabel(), referenceCode.abbreviation(), referenceCode.description(),
                        referenceCode.validIndCode(), referenceCode.childReferenceTypeId(),
                        referenceCode.childAttributeTypeId(), referenceCode.lastModified()));
        entity.apply(referenceCode.codeLabel(), referenceCode.abbreviation(), referenceCode.description(),
                referenceCode.validIndCode(), referenceCode.childReferenceTypeId(),
                referenceCode.childAttributeTypeId(), referenceCode.lastModified());
        return toDomain(repository.save(entity));
    }

    @Override
    public Map<Long, String> labels(long referenceTypeId) {
        Map<Long, String> labels = new LinkedHashMap<>();
        repository.findByReferenceTypeIdOrderByReferenceCodeAsc(referenceTypeId)
                .forEach(entity -> labels.put(entity.getReferenceCode(), entity.getCodeLabel()));
        return labels;
    }

    @Override
    public long nextCode(long referenceTypeId) {
        return repository.nextCode(referenceTypeId);
    }

    @Override
    public long countByType(long referenceTypeId) {
        return repository.countByReferenceTypeId(referenceTypeId);
    }

    private static ReferenceCode toDomain(ReferenceCodeEntity entity) {
        return new ReferenceCode(entity.getReferenceTypeId(), entity.getReferenceCode(), entity.getLastModified(),
                entity.getCodeLabel(), entity.getAbbreviation(), entity.getDescription(), entity.getValidIndCode(),
                entity.getChildReferenceTypeId(), entity.getChildAttributeTypeId(), entity.getVersion());
    }
}
