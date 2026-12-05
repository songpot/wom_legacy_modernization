package com.cat.wom.application.basedata;

import com.cat.wom.application.audit.AuditService;
import com.cat.wom.application.exception.NotFoundException;
import com.cat.wom.application.port.ReferenceCodeRepository;
import com.cat.wom.application.port.ReferenceTypeRepository;
import com.cat.wom.application.security.MenuIds;
import com.cat.wom.application.security.PermissionService;
import com.cat.wom.domain.audit.AuditAction;
import com.cat.wom.domain.audit.AuditOutcome;
import com.cat.wom.domain.basedata.ReferenceCode;
import com.cat.wom.domain.security.Permission;
import com.cat.wom.domain.shared.PageRequest;
import com.cat.wom.domain.shared.PageResult;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;

@Service
public class ReferenceCodeService {

    private final ReferenceCodeRepository codes;
    private final ReferenceTypeRepository types;
    private final PermissionService permissions;
    private final AuditService audit;

    public ReferenceCodeService(ReferenceCodeRepository codes, ReferenceTypeRepository types,
                                PermissionService permissions, AuditService audit) {
        this.codes = codes;
        this.types = types;
        this.permissions = permissions;
        this.audit = audit;
    }

    @Transactional(readOnly = true)
    public PageResult<ReferenceCode> search(Long referenceTypeId, String label, PageRequest page) {
        permissions.require(MenuIds.REFERENCE_CODE, Permission.VIEW);
        return codes.search(referenceTypeId, label, page);
    }

    @Transactional(readOnly = true)
    public List<ReferenceCode> listByType(long referenceTypeId) {
        permissions.require(MenuIds.REFERENCE_CODE, Permission.VIEW);
        return codes.findByType(referenceTypeId);
    }

    @Transactional(readOnly = true)
    public ReferenceCode get(long referenceTypeId, long referenceCode) {
        permissions.require(MenuIds.REFERENCE_CODE, Permission.VIEW);
        return codes.find(referenceTypeId, referenceCode)
                .orElseThrow(() -> new NotFoundException("Reference code", referenceTypeId + "/" + referenceCode));
    }

    @Transactional
    public ReferenceCode create(long referenceTypeId, String fullName, String shortName, String detail,
                                Long childAttributeTypeId, Boolean enabled) {
        permissions.require(MenuIds.REFERENCE_CODE, Permission.INSERT);
        requireType(referenceTypeId);
        long code = codes.nextCode(referenceTypeId);
        ReferenceCode created = new ReferenceCode(
                referenceTypeId,
                code,
                LocalDateTime.now(),
                fullName,
                shortName,
                detail,
                Boolean.FALSE.equals(enabled) ? 0L : 1L,
                null,
                childAttributeTypeId,
                0);
        ReferenceCode saved = codes.save(created);
        audit.record(AuditAction.CREATE, "basedata", "ReferenceCode",
                referenceTypeId + "/" + code, AuditOutcome.SUCCESS, null, describe(saved));
        return saved;
    }

    @Transactional
    public ReferenceCode update(long referenceTypeId, long referenceCode, String fullName, String shortName,
                                String detail, Long childAttributeTypeId, Boolean enabled) {
        permissions.require(MenuIds.REFERENCE_CODE, Permission.UPDATE);
        ReferenceCode current = get(referenceTypeId, referenceCode);
        ReferenceCode updated = new ReferenceCode(
                referenceTypeId,
                referenceCode,
                LocalDateTime.now(),
                fullName,
                shortName,
                detail,
                enabled == null ? current.validIndCode() : (enabled ? 1L : 0L),
                current.childReferenceTypeId(),
                childAttributeTypeId,
                current.version());
        ReferenceCode saved = codes.save(updated);
        audit.record(AuditAction.UPDATE, "basedata", "ReferenceCode",
                referenceTypeId + "/" + referenceCode, AuditOutcome.SUCCESS, describe(current), describe(saved));
        return saved;
    }

    /**
     * Safe POC delete = disable. Hard delete is not offered because the legacy
     * business rule is unconfirmed (BACKEND-CLR-07).
     */
    @Transactional
    public ReferenceCode disable(long referenceTypeId, long referenceCode) {
        permissions.require(MenuIds.REFERENCE_CODE, Permission.DELETE);
        ReferenceCode current = get(referenceTypeId, referenceCode);
        ReferenceCode disabled = new ReferenceCode(
                current.referenceTypeId(), current.referenceCode(), LocalDateTime.now(),
                current.codeLabel(), current.abbreviation(), current.description(),
                0L, current.childReferenceTypeId(), current.childAttributeTypeId(), current.version());
        ReferenceCode saved = codes.save(disabled);
        audit.record(AuditAction.SOFT_DELETE, "basedata", "ReferenceCode",
                referenceTypeId + "/" + referenceCode, AuditOutcome.SUCCESS, describe(current), describe(saved));
        return saved;
    }

    private void requireType(long referenceTypeId) {
        types.findById(referenceTypeId)
                .orElseThrow(() -> new NotFoundException("Reference type", referenceTypeId));
    }

    private static String describe(ReferenceCode code) {
        return "label=" + code.codeLabel() + ", valid=" + code.validIndCode();
    }
}
