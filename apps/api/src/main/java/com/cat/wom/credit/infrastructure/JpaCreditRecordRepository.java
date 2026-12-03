package com.cat.wom.credit.infrastructure;

import com.cat.wom.credit.domain.CreditRecord;
import com.cat.wom.credit.domain.CreditRecordRepository;
import com.cat.wom.credit.domain.CreditSearchCriteria;
import com.cat.wom.credit.domain.CreditStatus;
import com.cat.wom.credit.domain.DataOrigin;
import com.cat.wom.credit.domain.PageResult;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Repository;

@Repository
public class JpaCreditRecordRepository implements CreditRecordRepository {

    private static final Map<String, String> SORT_PROPERTIES = Map.of(
            "id", "id",
            "primaryIdentity", "primaryIdentity",
            "customerName", "customerName",
            "creditLimitType", "creditLimitType",
            "status", "status",
            "createdAt", "createdAt",
            "updatedAt", "updatedAt");

    private final JpaCreditRecordJpaRepository jpa;

    public JpaCreditRecordRepository(JpaCreditRecordJpaRepository jpa) {
        this.jpa = jpa;
    }

    @Override
    public Optional<CreditRecord> findById(long id) {
        return jpa.findById(id).map(JpaCreditRecordRepository::toDomain);
    }

    @Override
    public PageResult<CreditRecord> search(CreditSearchCriteria criteria) {
        String property = SORT_PROPERTIES.get(criteria.sortField());
        if (property == null) {
            throw new IllegalArgumentException("unsupported sort field: " + criteria.sortField());
        }
        Sort sort = Sort.by(criteria.ascending() ? Sort.Direction.ASC : Sort.Direction.DESC, property)
                .and(Sort.by(Sort.Direction.DESC, "id"));
        Page<CreditRecordEntity> page = jpa.findAll(CreditRecordSpecifications.matching(criteria),
                PageRequest.of(criteria.page(), criteria.size(), sort));
        List<CreditRecord> items = page.getContent().stream().map(JpaCreditRecordRepository::toDomain).toList();
        return PageResult.of(items, page.getNumber(), page.getSize(), page.getTotalElements());
    }

    @Override
    public CreditRecord save(CreditRecord record) {
        CreditRecordEntity entity;
        if (record.id() == null) {
            entity = new CreditRecordEntity();
        } else {
            entity = jpa.findById(record.id()).orElseThrow(
                    () -> new IllegalStateException("Credit record disappeared during update: " + record.id()));
        }
        entity.apply(record.primaryIdentity(), record.customerName(), record.creditLimitType(), record.autoLimit(),
                record.fixLimit(), record.tempLimit(), record.effectiveStart(), record.effectiveEnd(),
                record.status().name(), record.dataOrigin().name(), record.createdBy(), record.createdAt(),
                record.updatedBy(), record.updatedAt());
        return toDomain(jpa.saveAndFlush(entity));
    }

    @Override
    public long count() {
        return jpa.count();
    }

    private static CreditRecord toDomain(CreditRecordEntity entity) {
        return new CreditRecord(entity.getId(), entity.getPrimaryIdentity(), entity.getCustomerName(),
                entity.getCreditLimitType(), entity.getAutoLimit(), entity.getFixLimit(), entity.getTempLimit(),
                entity.getEffectiveStart(), entity.getEffectiveEnd(), CreditStatus.valueOf(entity.getStatus()),
                DataOrigin.valueOf(entity.getDataOrigin()), entity.getVersion(), entity.getCreatedBy(),
                entity.getCreatedAt(), entity.getUpdatedBy(), entity.getUpdatedAt());
    }
}
