package com.cat.wom.application.basedata;

import com.cat.wom.application.audit.AuditService;
import com.cat.wom.application.exception.ConflictException;
import com.cat.wom.application.exception.NotFoundException;
import com.cat.wom.application.port.ReferenceCodeRepository;
import com.cat.wom.application.port.ReferenceTypeRepository;
import com.cat.wom.application.security.MenuIds;
import com.cat.wom.application.security.PermissionService;
import com.cat.wom.domain.audit.AuditAction;
import com.cat.wom.domain.audit.AuditOutcome;
import com.cat.wom.domain.basedata.ReferenceType;
import com.cat.wom.domain.security.Permission;
import com.cat.wom.domain.shared.PageRequest;
import com.cat.wom.domain.shared.PageResult;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;

@Service
public class ReferenceTypeService {

    private final ReferenceTypeRepository types;
    private final ReferenceCodeRepository codes;
    private final PermissionService permissions;
    private final AuditService audit;

    public ReferenceTypeService(ReferenceTypeRepository types, ReferenceCodeRepository codes,
                                PermissionService permissions, AuditService audit) {
        this.types = types;
        this.codes = codes;
        this.permissions = permissions;
        this.audit = audit;
    }

    @Transactional(readOnly = true)
    public PageResult<ReferenceType> search(String label, PageRequest page) {
        permissions.require(MenuIds.REFERENCE_TYPE, Permission.VIEW);
        return types.search(label, page);
    }

    @Transactional(readOnly = true)
    public ReferenceType get(long typeId) {
        permissions.require(MenuIds.REFERENCE_TYPE, Permission.VIEW);
        return types.findById(typeId).orElseThrow(() -> new NotFoundException("Reference type", typeId));
    }

    @Transactional
    public ReferenceType create(String label, String abbreviation, String description) {
        permissions.require(MenuIds.REFERENCE_TYPE, Permission.INSERT);
        String trimmed = label == null ? null : label.trim();
        if (trimmed != null && types.existsByLabel(trimmed)) {
            throw new ConflictException("reference type label already exists: " + trimmed);
        }
        ReferenceType created = ReferenceType.create(types.nextTypeId(), label, abbreviation, description);
        ReferenceType saved = types.save(created);
        audit.record(AuditAction.CREATE, "basedata", "ReferenceType", saved.typeId(),
                AuditOutcome.SUCCESS, null, describe(saved));
        return saved;
    }

    @Transactional
    public ReferenceType update(long typeId, String label, String abbreviation, String description) {
        permissions.require(MenuIds.REFERENCE_TYPE, Permission.UPDATE);
        ReferenceType current = types.findById(typeId)
                .orElseThrow(() -> new NotFoundException("Reference type", typeId));
        String trimmed = label == null ? null : label.trim();
        if (trimmed != null && !trimmed.equals(current.typeLabel()) && types.existsByLabel(trimmed)) {
            throw new ConflictException("reference type label already exists: " + trimmed);
        }
        ReferenceType updated = new ReferenceType(typeId, label, abbreviation, description,
                LocalDateTime.now(), current.version());
        ReferenceType saved = types.save(updated);
        audit.record(AuditAction.UPDATE, "basedata", "ReferenceType", typeId,
                AuditOutcome.SUCCESS, describe(current), describe(saved));
        return saved;
    }

    /**
     * POC-only delete: refused while reference codes still point at the type, so the
     * legacy data relationship is never broken silently.
     */
    @Transactional
    public void delete(long typeId) {
        permissions.require(MenuIds.REFERENCE_TYPE, Permission.DELETE);
        ReferenceType current = types.findById(typeId)
                .orElseThrow(() -> new NotFoundException("Reference type", typeId));
        long attached = codes.countByType(typeId);
        if (attached > 0) {
            throw new ConflictException("reference type " + typeId + " still owns " + attached + " reference code(s)");
        }
        types.delete(typeId);
        audit.record(AuditAction.SOFT_DELETE, "basedata", "ReferenceType", typeId,
                AuditOutcome.SUCCESS, describe(current), "deleted");
    }

    private static String describe(ReferenceType type) {
        return "label=" + type.typeLabel() + ", abbreviation=" + type.abbreviation();
    }
}
