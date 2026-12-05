package com.cat.wom.domain.event;

import java.math.BigDecimal;
import java.time.LocalDateTime;

/**
 * Read-only view of a NORMALISED_EVENT row.
 *
 * <p>The record exposes the identifiers and the fields the approved Event Detail
 * and history screens render. Columns that never carry data in the approved SIT
 * dump (ALL NULL there) stay in the database but are not part of the API shape;
 * {@code general_20} is a BLOB and is only exposed as a presence flag.
 */
public record NormalisedEvent(
        long normalisedEventId,
        LocalDateTime lastModified,
        Long normalisedEventTypeId,
        Long parentNormalisedEventId,
        BigDecimal fileRecordNr,
        String externalFileRecordNr,
        Long originalFileRecordNr,
        Long reprocessedCount,
        String aPartyId,
        String aPartyNetworkId,
        String aPartyName,
        String bPartyId,
        String bPartyNetworkId,
        String cPartyId,
        LocalDateTime switchStartDate,
        LocalDateTime chargeStartDate,
        LocalDateTime periodStartDate,
        LocalDateTime periodEndDate,
        String eventSource,
        Long eventClassCode,
        Long eventTypeCode,
        Long eventSubTypeCode,
        BigDecimal duration,
        BigDecimal volume,
        Long pulses,
        BigDecimal charge,
        String rateBand,
        String general1,
        String general19,
        boolean attachmentPresent,
        long errorMessageId,
        String errorMessage) {

    public EventClass eventClass() {
        return eventClassCode == null ? null : EventClass.fromCode(eventClassCode);
    }

    /** Detail screen is read-only; this only tells the UI which footer to show. */
    public boolean detailReadOnly() {
        return true;
    }
}
