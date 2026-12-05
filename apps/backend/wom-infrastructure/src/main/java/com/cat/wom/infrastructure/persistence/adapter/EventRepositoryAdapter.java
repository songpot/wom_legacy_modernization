package com.cat.wom.infrastructure.persistence.adapter;

import com.cat.wom.application.port.NormalisedEventRepository;
import com.cat.wom.domain.event.EventDashboardRow;
import com.cat.wom.domain.event.EventSearchCriteria;
import com.cat.wom.domain.event.EventSummaryRow;
import com.cat.wom.domain.event.NormalisedEvent;
import com.cat.wom.domain.event.SummaryCriteria;
import com.cat.wom.domain.event.SystemDashboardRow;
import com.cat.wom.domain.shared.PageRequest;
import com.cat.wom.domain.shared.PageResult;
import com.cat.wom.infrastructure.persistence.entity.NormalisedEventEntity;
import com.cat.wom.infrastructure.persistence.repo.NormalisedEventJpaRepository;
import jakarta.persistence.criteria.Predicate;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Component;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

@Component
public class EventRepositoryAdapter implements NormalisedEventRepository {

    /** Sort keys accepted from the API; anything else is rejected, not passed to JPA. */
    private static final Map<String, String> SORTABLE = Map.of(
            "externalFileRecordNr", "externalFileRecordNr",
            "aPartyId", "aPartyId",
            "bPartyId", "bPartyId",
            "cPartyId", "cPartyId",
            "eventStartDate", "chargeStartDate",
            "eventClass", "eventClassCode",
            "eventType", "eventTypeCode",
            "charge", "charge",
            "normalisedEventId", "normalisedEventId");

    private final NormalisedEventJpaRepository repository;

    public EventRepositoryAdapter(NormalisedEventJpaRepository repository) {
        this.repository = repository;
    }

    @Override
    public PageResult<NormalisedEvent> search(EventSearchCriteria criteria, PageRequest page) {
        Pageable pageable = org.springframework.data.domain.PageRequest.of(
                page.page(), page.size(), sort(page));
        Page<NormalisedEventEntity> result = repository.findAll(specification(criteria), pageable);
        List<NormalisedEvent> items = result.getContent().stream().map(entity -> toDomain(entity, false)).toList();
        return new PageResult<>(items, result.getTotalElements(), page.page(), page.size());
    }

    @Override
    public Optional<NormalisedEvent> findById(long normalisedEventId) {
        return repository.findById(normalisedEventId).map(entity -> {
            Boolean attachment = repository.findAttachmentFlag(normalisedEventId);
            return toDomain(entity, Boolean.TRUE.equals(attachment));
        });
    }

    @Override
    public List<NormalisedEvent> findChildren(long parentNormalisedEventId) {
        return repository.findByParentNormalisedEventIdOrderByNormalisedEventIdAsc(parentNormalisedEventId).stream()
                .map(entity -> toDomain(entity, false))
                .toList();
    }

    @Override
    public List<EventSummaryRow> summarise(SummaryCriteria criteria) {
        return repository
                .summarise(blankIfNull(criteria.externalFileRecordNr()), blankIfNull(criteria.aPartyId()),
                        from(criteria.fromEventDate()), to(criteria.toEventDate()),
                        blankIfNull(criteria.eventSource()),
                        sentinel(criteria.eventClassCode()), sentinel(criteria.eventTypeCode()))
                .stream()
                .map(row -> new EventSummaryRow(
                        toLong(row[0]), toLong(row[1]), null, ((Number) row[2]).longValue()))
                .toList();
    }

    @Override
    public List<EventDashboardRow> dashboard(SummaryCriteria criteria) {
        Map<Long, long[]> counts = new LinkedHashMap<>();
        repository.dashboard(from(criteria.fromEventDate()), to(criteria.toEventDate()),
                        sentinel(criteria.eventClassCode()), blankIfNull(criteria.system()))
                .forEach(row -> {
                    Long typeCode = toLong(row[0]);
                    Long classCode = toLong(row[1]);
                    long count = ((Number) row[2]).longValue();
                    long[] bucket = counts.computeIfAbsent(typeCode, key -> new long[4]);
                    add(bucket, classCode, count);
                });
        return counts.entrySet().stream()
                .map(entry -> new EventDashboardRow(entry.getKey(), null, entry.getValue()[0], entry.getValue()[1],
                        entry.getValue()[2], entry.getValue()[3]))
                .toList();
    }

    @Override
    public List<SystemDashboardRow> dashboardBySystem(SummaryCriteria criteria) {
        Map<String, long[]> counts = new LinkedHashMap<>();
        repository.dashboardBySystem(from(criteria.fromEventDate()), to(criteria.toEventDate())).forEach(row -> {
            String system = row[0] == null ? null : row[0].toString();
            Long classCode = toLong(row[1]);
            long count = ((Number) row[2]).longValue();
            long[] bucket = counts.computeIfAbsent(system, key -> new long[4]);
            add(bucket, classCode, count);
        });
        return counts.entrySet().stream()
                .map(entry -> new SystemDashboardRow(entry.getKey(), entry.getValue()[0], entry.getValue()[1],
                        entry.getValue()[2], entry.getValue()[3]))
                .toList();
    }

    @Override
    public Optional<NormalisedEvent> findLatestSuccessfulSyEvent(String aPartyId) {
        return repository
                .findLatestSyEvent(aPartyId, 144L, 0L, org.springframework.data.domain.PageRequest.of(0, 1))
                .stream()
                .findFirst()
                .map(entity -> toDomain(entity, false));
    }

    private static String blankIfNull(String value) {
        return value == null ? "" : value;
    }

    /**
     * The aggregate queries take no null binds: PostgreSQL cannot infer the type of a
     * null parameter ($n) inside a prepared statement. Optional filters are passed as
     * an open range / sentinel code instead, and the query compares against it.
     */
    private static LocalDateTime from(LocalDateTime value) {
        return value == null ? LocalDateTime.of(1900, 1, 1, 0, 0) : value;
    }

    private static LocalDateTime to(LocalDateTime value) {
        return value == null ? LocalDateTime.of(9999, 12, 31, 23, 59, 59) : value;
    }

    private static long sentinel(Long value) {
        return value == null ? -999L : value;
    }

    private static void add(long[] bucket, Long classCode, long count) {
        if (classCode == null) {
            return;
        }
        switch (classCode.intValue()) {
            case -2 -> bucket[0] += count;
            case -1 -> bucket[1] += count;
            case 0 -> bucket[2] += count;
            case 1 -> bucket[3] += count;
            default -> {
                // unknown class codes stay visible through the summary endpoint
            }
        }
    }

    private static Sort sort(PageRequest page) {
        String property = page.sortField() == null ? null : SORTABLE.get(page.sortField());
        if (property == null) {
            return Sort.by(Sort.Direction.DESC, "normalisedEventId");
        }
        return Sort.by(page.direction() == com.cat.wom.domain.shared.SortDirection.DESC
                ? Sort.Direction.DESC : Sort.Direction.ASC, property);
    }

    /**
     * Renders a numeric id as unpadded text. PostgreSQL has no implicit
     * bigint-to-text cast for LIKE ({@code operator does not exist: bigint ~~ text}),
     * and {@code to_char} exists on both PostgreSQL and Oracle.
     */
    private static jakarta.persistence.criteria.Expression<String> digits(
            jakarta.persistence.criteria.Path<Object> path,
            jakarta.persistence.criteria.CriteriaBuilder builder) {
        return builder.function("to_char", String.class, path, builder.literal("FM999999999999999999"));
    }

    private static Specification<NormalisedEventEntity> specification(EventSearchCriteria criteria) {
        return (root, query, builder) -> {
            List<Predicate> predicates = new ArrayList<>();
            // The legacy screen searches these numeric ids by partial text. A plain
            // `as(String.class)` does not emit a cast on PostgreSQL, so the database
            // receives `bigint ~~ text` and fails; an explicit cast is required.
            if (criteria.normalisedEventId() != null) {
                predicates.add(builder.like(digits(root.get("normalisedEventId"), builder),
                        "%" + criteria.normalisedEventId() + "%"));
            }
            if (criteria.parentNormalisedEventId() != null) {
                predicates.add(builder.like(digits(root.get("parentNormalisedEventId"), builder),
                        "%" + criteria.parentNormalisedEventId() + "%"));
            }
            if (criteria.externalFileRecordNr() != null) {
                predicates.add(builder.like(builder.lower(root.get("externalFileRecordNr")),
                        "%" + criteria.externalFileRecordNr().toLowerCase() + "%"));
            }
            if (criteria.aPartyId() != null) {
                predicates.add(builder.like(builder.lower(root.get("aPartyId")),
                        "%" + criteria.aPartyId().toLowerCase() + "%"));
            }
            if (criteria.fromEventDate() != null) {
                predicates.add(builder.greaterThanOrEqualTo(root.get("chargeStartDate"), criteria.fromEventDate()));
            }
            if (criteria.toEventDate() != null) {
                predicates.add(builder.lessThanOrEqualTo(root.get("chargeStartDate"), criteria.toEventDate()));
            }
            if (criteria.eventClassCode() != null) {
                predicates.add(builder.equal(root.get("eventClassCode"), criteria.eventClassCode()));
            }
            if (criteria.eventTypeCode() != null) {
                predicates.add(builder.equal(root.get("eventTypeCode"), criteria.eventTypeCode()));
            }
            return builder.and(predicates.toArray(Predicate[]::new));
        };
    }

    static Long toLong(Object value) {
        if (value == null) {
            return null;
        }
        if (value instanceof Number number) {
            return number.longValue();
        }
        return Long.valueOf(value.toString());
    }

    private static NormalisedEvent toDomain(NormalisedEventEntity entity, boolean attachmentPresent) {
        return new NormalisedEvent(
                entity.getNormalisedEventId(),
                entity.getLastModified(),
                entity.getNormalisedEventTypeId(),
                entity.getParentNormalisedEventId(),
                entity.getFileRecordNr(),
                entity.getExternalFileRecordNr(),
                entity.getOriginalFileRecordNr(),
                entity.getReprocessedCount(),
                entity.getAPartyId(),
                entity.getAPartyNetworkId(),
                entity.getAPartyName(),
                entity.getBPartyId(),
                entity.getBPartyNetworkId(),
                entity.getCPartyId(),
                entity.getSwitchStartDate(),
                entity.getChargeStartDate(),
                entity.getPeriodStartDate(),
                entity.getPeriodEndDate(),
                entity.getEventSource(),
                entity.getEventClassCode(),
                entity.getEventTypeCode(),
                entity.getEventSubTypeCode(),
                entity.getDuration(),
                entity.getVolume(),
                entity.getPulses(),
                entity.getCharge(),
                entity.getRateBand(),
                entity.getGeneral1(),
                entity.getGeneral19(),
                attachmentPresent,
                entity.getErrorMessageId(),
                entity.getErrorMessage());
    }
}
