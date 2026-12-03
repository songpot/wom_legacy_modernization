package com.cat.wom.credit.infrastructure;

import com.cat.wom.credit.domain.AuditAction;
import com.cat.wom.credit.domain.AuditTrail;
import com.cat.wom.credit.domain.CreditAuditEntry;
import java.util.List;
import java.util.Map;
import org.springframework.stereotype.Repository;
import tools.jackson.core.type.TypeReference;
import tools.jackson.databind.ObjectMapper;

/**
 * Audit adapter. append() joins the business transaction opened by the application service; a
 * failure rolls the business change back with it.
 */
@Repository
public class JpaAuditTrail implements AuditTrail {

    private static final TypeReference<Map<String, Object>> MAP_TYPE = new TypeReference<>() {
    };

    private final JpaCreditAuditJpaRepository jpa;
    private final ObjectMapper objectMapper;

    public JpaAuditTrail(JpaCreditAuditJpaRepository jpa, ObjectMapper objectMapper) {
        this.jpa = jpa;
        this.objectMapper = objectMapper;
    }

    @Override
    public void append(CreditAuditEntry entry) {
        jpa.saveAndFlush(new CreditAuditEntity(entry.entityType(), entry.entityId(), entry.action().name(),
                entry.actorId(), entry.actorName(), write(entry.beforeValues()), write(entry.afterValues()),
                entry.correlationId(), entry.createdAt()));
    }

    @Override
    public List<CreditAuditEntry> findByEntity(String entityType, long entityId) {
        return jpa.findByEntityTypeAndEntityIdOrderByAuditIdAsc(entityType, entityId).stream()
                .map(entity -> new CreditAuditEntry(entity.getAuditId(), entity.getEntityType(),
                        entity.getEntityId(), AuditAction.valueOf(entity.getAction()), entity.getActorId(),
                        entity.getActorName(), read(entity.getBeforeValues()), read(entity.getAfterValues()),
                        entity.getCorrelationId(), entity.getCreatedAt()))
                .toList();
    }

    private String write(Map<String, Object> values) {
        return values == null ? null : objectMapper.writeValueAsString(values);
    }

    private Map<String, Object> read(String json) {
        return json == null ? null : objectMapper.readValue(json, MAP_TYPE);
    }
}
