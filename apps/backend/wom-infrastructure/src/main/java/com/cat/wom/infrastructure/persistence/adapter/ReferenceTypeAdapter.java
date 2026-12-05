package com.cat.wom.infrastructure.persistence.adapter;

import com.cat.wom.application.port.ReferenceTypeRepository;
import com.cat.wom.domain.basedata.ReferenceType;
import com.cat.wom.domain.shared.PageRequest;
import com.cat.wom.domain.shared.PageResult;
import com.cat.wom.infrastructure.persistence.entity.ReferenceTypeEntity;
import com.cat.wom.infrastructure.persistence.repo.ReferenceTypeJpaRepository;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Component;

import java.util.Optional;

@Component
public class ReferenceTypeAdapter implements ReferenceTypeRepository {

    private final ReferenceTypeJpaRepository repository;

    public ReferenceTypeAdapter(ReferenceTypeJpaRepository repository) {
        this.repository = repository;
    }

    @Override
    public PageResult<ReferenceType> search(String typeLabel, PageRequest page) {
        Pageable pageable = Pageable.ofSize(page.size()).withPage(page.page());
        Page<ReferenceTypeEntity> result = repository.search(typeLabel == null ? "" : typeLabel, pageable);
        return new PageResult<>(result.getContent().stream().map(ReferenceTypeAdapter::toDomain).toList(),
                result.getTotalElements(), page.page(), page.size());
    }

    @Override
    public Optional<ReferenceType> findById(long typeId) {
        return repository.findById(typeId).map(ReferenceTypeAdapter::toDomain);
    }

    @Override
    public boolean existsByLabel(String typeLabel) {
        return repository.existsByTypeLabelIgnoreCase(typeLabel);
    }

    @Override
    public long nextTypeId() {
        return repository.nextTypeId();
    }

    @Override
    public ReferenceType save(ReferenceType referenceType) {
        ReferenceTypeEntity entity = repository.findById(referenceType.typeId())
                .orElseGet(() -> ReferenceTypeEntity.of(referenceType.typeId(), referenceType.typeLabel(),
                        referenceType.abbreviation(), referenceType.description(), referenceType.lastModified()));
        entity.apply(referenceType.typeLabel(), referenceType.abbreviation(), referenceType.description(),
                referenceType.lastModified());
        return toDomain(repository.save(entity));
    }

    @Override
    public void delete(long typeId) {
        repository.deleteById(typeId);
    }

    private static ReferenceType toDomain(ReferenceTypeEntity entity) {
        return new ReferenceType(entity.getTypeId(), entity.getTypeLabel(), entity.getAbbreviation(),
                entity.getDescription(), entity.getLastModified(), entity.getVersion());
    }
}
