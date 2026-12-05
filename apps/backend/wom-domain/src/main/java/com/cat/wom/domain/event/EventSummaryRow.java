package com.cat.wom.domain.event;

/** One row of Event Summary: a class/type pair with its total. */
public record EventSummaryRow(Long eventClassCode, Long eventTypeCode, String eventTypeLabel, long total) {
}
