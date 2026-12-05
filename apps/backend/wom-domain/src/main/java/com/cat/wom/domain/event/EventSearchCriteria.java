package com.cat.wom.domain.event;

import java.time.LocalDateTime;

/**
 * Event search filters, exactly the eight fields of the approved Event Search
 * screen. Text filters are partial, case-insensitive matches (09-wom-ui-mockup
 * field inventory); dates filter on {@code charge_start_date}, which the legacy
 * code exposes as "Event Start Date".
 */
public record EventSearchCriteria(
        String normalisedEventId,
        String parentNormalisedEventId,
        String externalFileRecordNr,
        String aPartyId,
        LocalDateTime fromEventDate,
        LocalDateTime toEventDate,
        Long eventClassCode,
        Long eventTypeCode) {

    public EventSearchCriteria {
        if (fromEventDate != null && toEventDate != null && toEventDate.isBefore(fromEventDate)) {
            throw new IllegalArgumentException("toEventDate must not be before fromEventDate");
        }
        if (eventClassCode != null && eventClassCode != -2 && eventClassCode != -1
                && eventClassCode != 0 && eventClassCode != 1) {
            throw new IllegalArgumentException("eventClassCode must be one of -2, -1, 0, 1");
        }
        normalisedEventId = trimToNull(normalisedEventId);
        parentNormalisedEventId = trimToNull(parentNormalisedEventId);
        externalFileRecordNr = trimToNull(externalFileRecordNr);
        aPartyId = trimToNull(aPartyId);
    }

    public static EventSearchCriteria empty() {
        return new EventSearchCriteria(null, null, null, null, null, null, null, null);
    }

    private static String trimToNull(String value) {
        if (value == null) {
            return null;
        }
        String trimmed = value.trim();
        return trimmed.isEmpty() ? null : trimmed;
    }
}
