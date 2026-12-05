package com.cat.wom.domain.event;

import java.time.LocalDateTime;

/** Filters shared by Event Summary and the two dashboard screens. */
public record SummaryCriteria(
        String externalFileRecordNr,
        String aPartyId,
        LocalDateTime fromEventDate,
        LocalDateTime toEventDate,
        String eventSource,
        Long eventClassCode,
        Long eventTypeCode,
        String system) {

    public SummaryCriteria {
        if (fromEventDate != null && toEventDate != null && toEventDate.isBefore(fromEventDate)) {
            throw new IllegalArgumentException("toEventDate must not be before fromEventDate");
        }
    }

    public static SummaryCriteria empty() {
        return new SummaryCriteria(null, null, null, null, null, null, null, null);
    }
}
