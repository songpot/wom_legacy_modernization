package com.cat.wom.credit.application;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.cat.wom.credit.domain.Actor;
import com.cat.wom.credit.domain.AuditAction;
import com.cat.wom.credit.domain.AuditTrail;
import com.cat.wom.credit.domain.CreditAuditEntry;
import com.cat.wom.credit.domain.CreditRecord;
import com.cat.wom.credit.domain.CreditRecordRepository;
import com.cat.wom.credit.domain.CreditSearchCriteria;
import com.cat.wom.credit.domain.CreditStatus;
import com.cat.wom.credit.domain.DataOrigin;
import com.cat.wom.credit.domain.PageResult;
import com.cat.wom.shared.error.ConflictException;
import com.cat.wom.shared.error.NotFoundException;
import java.math.BigDecimal;
import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.ZoneOffset;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

class CreditApplicationServiceTest {

    private static final Clock CLOCK = Clock.fixed(Instant.parse("2026-12-03T10:00:00Z"), ZoneOffset.UTC);
    private static final Actor OPERATOR = new Actor("operator", "POC Operator");

    FakeCreditRepository repository;
    FakeAuditTrail audit;
    CreditApplicationService service;

    @BeforeEach
    void setUp() {
        repository = new FakeCreditRepository();
        audit = new FakeAuditTrail();
        service = new CreditApplicationService(repository, audit, CLOCK);
    }

    @Test
    void createMarksActiveUserOriginAndWritesCreateAudit() {
        CreditRecord created = service.create(createCommand("UNMAPPED_CODE_9", new BigDecimal("-1.25")),
                OPERATOR, "corr-1");

        assertThat(created.status()).isEqualTo(CreditStatus.ACTIVE);
        assertThat(created.dataOrigin()).isEqualTo(DataOrigin.USER);
        assertThat(created.creditLimitType()).isEqualTo("UNMAPPED_CODE_9");
        assertThat(created.autoLimit()).isEqualByComparingTo("-1.25");
        assertThat(created.effectiveStart()).isAfter(created.effectiveEnd());
        assertThat(created.createdBy()).isEqualTo("operator");

        assertThat(audit.entries).hasSize(1);
        CreditAuditEntry entry = audit.entries.getFirst();
        assertThat(entry.action()).isEqualTo(AuditAction.CREATE);
        assertThat(entry.actorId()).isEqualTo("operator");
        assertThat(entry.beforeValues()).isNull();
        assertThat(entry.afterValues()).containsEntry("creditLimitType", "UNMAPPED_CODE_9");
        assertThat(entry.correlationId()).isEqualTo("corr-1");
    }

    @Test
    void updateRejectsStaleVersionWithoutSaving() {
        CreditRecord created = service.create(createCommand("AUTO", new BigDecimal("100.00")), OPERATOR, "c1");
        long savesBefore = repository.saveCount;

        assertThatThrownBy(() -> service.update(created.id(),
                new CreditApplicationService.UpdateCreditCommand(99, created.primaryIdentity(),
                        created.customerName(), "FIX", BigDecimal.TEN, null, null, null, null),
                OPERATOR, "c2"))
                .isInstanceOf(ConflictException.class);

        assertThat(repository.saveCount).isEqualTo(savesBefore);
        assertThat(audit.entries).hasSize(1);
    }

    @Test
    void updateKeepsCreationMetadataAndAuditsBeforeAndAfter() {
        CreditRecord created = service.create(createCommand("AUTO", new BigDecimal("100.00")), OPERATOR, "c1");
        CreditRecord updated = service.update(created.id(),
                new CreditApplicationService.UpdateCreditCommand(created.version(), created.primaryIdentity(),
                        created.customerName(), "FIX", new BigDecimal("250.00"), null, null, null, null),
                OPERATOR, "c2");

        assertThat(updated.creditLimitType()).isEqualTo("FIX");
        assertThat(updated.createdBy()).isEqualTo("operator");
        assertThat(updated.createdAt()).isEqualTo(created.createdAt());
        assertThat(updated.updatedBy()).isEqualTo("operator");
        assertThat(updated.version()).isEqualTo(1);

        CreditAuditEntry entry = audit.entries.getLast();
        assertThat(entry.action()).isEqualTo(AuditAction.UPDATE);
        assertThat(entry.beforeValues()).containsEntry("autoLimit", new BigDecimal("100.00"));
        assertThat(entry.afterValues()).containsEntry("creditLimitType", "FIX");
    }

    @Test
    void deactivateIsSoftAndCannotBeRepeated() {
        CreditRecord created = service.create(createCommand("AUTO", BigDecimal.ONE), OPERATOR, "c1");
        CreditRecord deactivated = service.deactivate(created.id(), OPERATOR, "c2");

        assertThat(deactivated.status()).isEqualTo(CreditStatus.INACTIVE);
        assertThat(repository.records).hasSize(1);
        assertThatThrownBy(() -> service.deactivate(created.id(), OPERATOR, "c3"))
                .isInstanceOf(ConflictException.class);
        assertThat(audit.entries.getLast().action()).isEqualTo(AuditAction.DEACTIVATE);
    }

    @Test
    void unknownRecordIsNotFound() {
        assertThatThrownBy(() -> service.get(999)).isInstanceOf(NotFoundException.class);
    }

    private static CreditApplicationService.CreateCreditCommand createCommand(String type, BigDecimal autoLimit) {
        return new CreditApplicationService.CreateCreditCommand("66000000001", "Customer",
                type, autoLimit, null, null, LocalDate.of(2026, 1, 1), LocalDate.of(2025, 1, 1));
    }

    static final class FakeCreditRepository implements CreditRecordRepository {

        final List<CreditRecord> records = new ArrayList<>();
        long saveCount;

        @Override
        public Optional<CreditRecord> findById(long id) {
            return records.stream().filter(record -> record.id() == id).findFirst();
        }

        @Override
        public PageResult<CreditRecord> search(CreditSearchCriteria criteria) {
            return PageResult.of(records, 0, 20, records.size());
        }

        @Override
        public CreditRecord save(CreditRecord record) {
            saveCount++;
            CreditRecord stored;
            if (record.id() == null) {
                long id = records.size() + 1L;
                stored = new CreditRecord(id, record.primaryIdentity(), record.customerName(),
                        record.creditLimitType(), record.autoLimit(), record.fixLimit(), record.tempLimit(),
                        record.effectiveStart(), record.effectiveEnd(), record.status(), record.dataOrigin(), 0,
                        record.createdBy(), record.createdAt(), record.updatedBy(), record.updatedAt());
                records.add(stored);
            } else {
                int index = -1;
                for (int i = 0; i < records.size(); i++) {
                    if (records.get(i).id() == record.id()) {
                        index = i;
                    }
                }
                stored = new CreditRecord(record.id(), record.primaryIdentity(), record.customerName(),
                        record.creditLimitType(), record.autoLimit(), record.fixLimit(), record.tempLimit(),
                        record.effectiveStart(), record.effectiveEnd(), record.status(), record.dataOrigin(),
                        record.version() + 1, record.createdBy(), record.createdAt(), record.updatedBy(),
                        record.updatedAt());
                records.set(index, stored);
            }
            return stored;
        }

        @Override
        public long count() {
            return records.size();
        }
    }

    static final class FakeAuditTrail implements AuditTrail {

        final List<CreditAuditEntry> entries = new ArrayList<>();

        @Override
        public void append(CreditAuditEntry entry) {
            Map<String, Object> copy = new HashMap<>(entry.afterValues() == null ? Map.of() : entry.afterValues());
            entries.add(new CreditAuditEntry(entry.auditId(), entry.entityType(), entry.entityId(),
                    entry.action(), entry.actorId(), entry.actorName(), entry.beforeValues(), copy,
                    entry.correlationId(), entry.createdAt()));
        }

        @Override
        public List<CreditAuditEntry> findByEntity(String entityType, long entityId) {
            return entries.stream().filter(entry -> entry.entityId() == entityId).toList();
        }
    }
}
