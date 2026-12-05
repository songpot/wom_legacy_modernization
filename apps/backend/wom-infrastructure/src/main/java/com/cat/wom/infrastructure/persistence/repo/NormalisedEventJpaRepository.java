package com.cat.wom.infrastructure.persistence.repo;

import com.cat.wom.infrastructure.persistence.entity.NormalisedEventEntity;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

public interface NormalisedEventJpaRepository
        extends JpaRepository<NormalisedEventEntity, Long>, JpaSpecificationExecutor<NormalisedEventEntity> {

    List<NormalisedEventEntity> findByParentNormalisedEventIdOrderByNormalisedEventIdAsc(long parentNormalisedEventId);

    /**
     * SY lookup. Written as an explicit query: the derived name {@code findByAPartyId...}
     * does not resolve on this entity (the attribute is {@code aPartyId}).
     */
    @Query("""
            select e from NormalisedEventEntity e
            where e.aPartyId = :aPartyId
              and e.eventTypeCode = :eventTypeCode
              and e.errorMessageId = :errorMessageId
            order by e.normalisedEventId desc
            """)
    List<NormalisedEventEntity> findLatestSyEvent(@Param("aPartyId") String aPartyId,
                                                  @Param("eventTypeCode") long eventTypeCode,
                                                  @Param("errorMessageId") long errorMessageId,
                                                  org.springframework.data.domain.Pageable pageable);

    /**
     * The BLOB column is intentionally not mapped to the entity (it would be
     * selected by every list query). Native SQL keeps it out of the entity while
     * still answering the detail screen's "has attachment" flag.
     *
     * <p>The nullable text filters are passed as empty strings (never null): PostgreSQL
     * cannot infer the type of a null bind inside lower(concat(...)) and fails with
     * "function lower(bytea) does not exist".
     */
    @Query(value = "select (general_20 is not null) from event.normalised_event where normalised_event_id = :id",
            nativeQuery = true)
    Boolean findAttachmentFlag(@Param("id") long id);

    @Query("""
            select e.eventClassCode, e.eventTypeCode, count(e)
            from NormalisedEventEntity e
            where (:externalFileRecordNr = '' or lower(e.externalFileRecordNr) like lower(concat('%', :externalFileRecordNr, '%')))
              and (:aPartyId = '' or lower(e.aPartyId) like lower(concat('%', :aPartyId, '%')))
              and e.chargeStartDate >= :fromDate
              and e.chargeStartDate <= :toDate
              and (:eventSource = '' or e.eventSource = :eventSource)
              and (:eventClassCode = -999 or e.eventClassCode = :eventClassCode)
              and (:eventTypeCode = -999 or e.eventTypeCode = :eventTypeCode)
            group by e.eventClassCode, e.eventTypeCode
            order by e.eventTypeCode
            """)
    List<Object[]> summarise(@Param("externalFileRecordNr") String externalFileRecordNr,
                             @Param("aPartyId") String aPartyId,
                             @Param("fromDate") LocalDateTime fromDate,
                             @Param("toDate") LocalDateTime toDate,
                             @Param("eventSource") String eventSource,
                             @Param("eventClassCode") Long eventClassCode,
                             @Param("eventTypeCode") Long eventTypeCode);

    @Query("""
            select e.eventTypeCode, e.eventClassCode, count(e)
            from NormalisedEventEntity e
            where e.chargeStartDate >= :fromDate
              and e.chargeStartDate <= :toDate
              and (:eventClassCode = -999 or e.eventClassCode = :eventClassCode)
              and (:system = '' or e.eventSource = :system)
            group by e.eventTypeCode, e.eventClassCode
            order by e.eventTypeCode
            """)
    List<Object[]> dashboard(@Param("fromDate") LocalDateTime fromDate,
                             @Param("toDate") LocalDateTime toDate,
                             @Param("eventClassCode") Long eventClassCode,
                             @Param("system") String system);

    @Query("""
            select e.eventSource, e.eventClassCode, count(e)
            from NormalisedEventEntity e
            where e.chargeStartDate >= :fromDate
              and e.chargeStartDate <= :toDate
            group by e.eventSource, e.eventClassCode
            order by e.eventSource
            """)
    List<Object[]> dashboardBySystem(@Param("fromDate") LocalDateTime fromDate,
                                     @Param("toDate") LocalDateTime toDate);
}
