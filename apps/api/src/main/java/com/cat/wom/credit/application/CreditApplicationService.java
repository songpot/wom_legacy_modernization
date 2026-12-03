package com.cat.wom.credit.application;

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
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Credit use cases. Validation is permissive: unconfirmed rules (amount sign, period ordering,
 * credit-type mapping, limit priority) are preserved rather than enforced. See
 * documentation/08-modernization-blueprint/credit-poc/credit-poc-business-rule-register.md.
 */
@Service
public class CreditApplicationService {

    private final CreditRecordRepository creditRecords;
    private final AuditTrail auditTrail;
    private final Clock clock;

    public CreditApplicationService(CreditRecordRepository creditRecords, AuditTrail auditTrail, Clock clock) {
        this.creditRecords = creditRecords;
        this.auditTrail = auditTrail;
        this.clock = clock;
    }

    @Transactional(readOnly = true)
    public PageResult<CreditRecord> search(CreditSearchCriteria criteria) {
        return creditRecords.search(criteria);
    }

    @Transactional(readOnly = true)
    public CreditRecord get(long id) {
        return creditRecords.findById(id)
                .orElseThrow(() -> new NotFoundException("Credit record " + id + " was not found"));
    }

    @Transactional(readOnly = true)
    public List<CreditAuditEntry> auditHistory(long id) {
        get(id);
        return auditTrail.findByEntity(CreditAuditEntry.ENTITY_TYPE, id);
    }

    @Transactional
    public CreditRecord create(CreateCreditCommand command, Actor actor, String correlationId) {
        LocalDateTime now = LocalDateTime.now(clock);
        CreditRecord draft = new CreditRecord(null, command.primaryIdentity(), command.customerName(),
                command.creditLimitType(), command.autoLimit(), command.fixLimit(), command.tempLimit(),
                command.effectiveStart(), command.effectiveEnd(), CreditStatus.ACTIVE, DataOrigin.USER, 0,
                actor.id(), now, null, null);

        CreditRecord saved = creditRecords.save(draft);
        auditTrail.append(new CreditAuditEntry(null, CreditAuditEntry.ENTITY_TYPE, saved.id(), AuditAction.CREATE,
                actor.id(), actor.name(), null, snapshot(saved), correlationId, now));
        return saved;
    }

    @Transactional
    public CreditRecord update(long id, UpdateCreditCommand command, Actor actor, String correlationId) {
        CreditRecord existing = get(id);
        if (existing.version() != command.version()) {
            throw new ConflictException("Credit record was modified by another user. Reload and retry.");
        }

        LocalDateTime now = LocalDateTime.now(clock);
        CreditRecord updated = new CreditRecord(existing.id(), command.primaryIdentity(), command.customerName(),
                command.creditLimitType(), command.autoLimit(), command.fixLimit(), command.tempLimit(),
                command.effectiveStart(), command.effectiveEnd(), existing.status(), existing.dataOrigin(),
                existing.version(), existing.createdBy(), existing.createdAt(), actor.id(), now);

        CreditRecord saved = creditRecords.save(updated);
        auditTrail.append(new CreditAuditEntry(null, CreditAuditEntry.ENTITY_TYPE, saved.id(), AuditAction.UPDATE,
                actor.id(), actor.name(), snapshot(existing), snapshot(saved), correlationId, now));
        return saved;
    }

    @Transactional
    public CreditRecord deactivate(long id, Actor actor, String correlationId) {
        CreditRecord existing = get(id);
        if (existing.status() == CreditStatus.INACTIVE) {
            throw new ConflictException("Credit record is already inactive");
        }

        LocalDateTime now = LocalDateTime.now(clock);
        CreditRecord saved = creditRecords.save(existing.deactivatedBy(actor.id(), now));
        auditTrail.append(new CreditAuditEntry(null, CreditAuditEntry.ENTITY_TYPE, saved.id(),
                AuditAction.DEACTIVATE, actor.id(), actor.name(), snapshot(existing), snapshot(saved),
                correlationId, now));
        return saved;
    }

    static Map<String, Object> snapshot(CreditRecord record) {
        Map<String, Object> values = new LinkedHashMap<>();
        values.put("id", record.id());
        values.put("primaryIdentity", record.primaryIdentity());
        values.put("customerName", record.customerName());
        values.put("creditLimitType", record.creditLimitType());
        values.put("autoLimit", record.autoLimit());
        values.put("fixLimit", record.fixLimit());
        values.put("tempLimit", record.tempLimit());
        values.put("effectiveStart", record.effectiveStart());
        values.put("effectiveEnd", record.effectiveEnd());
        values.put("status", record.status().name());
        values.put("dataOrigin", record.dataOrigin().name());
        values.put("version", record.version());
        return values;
    }

    public record CreateCreditCommand(String primaryIdentity, String customerName, String creditLimitType,
            BigDecimal autoLimit, BigDecimal fixLimit, BigDecimal tempLimit, LocalDate effectiveStart,
            LocalDate effectiveEnd) {
    }

    public record UpdateCreditCommand(int version, String primaryIdentity, String customerName,
            String creditLimitType, BigDecimal autoLimit, BigDecimal fixLimit, BigDecimal tempLimit,
            LocalDate effectiveStart, LocalDate effectiveEnd) {
    }
}
