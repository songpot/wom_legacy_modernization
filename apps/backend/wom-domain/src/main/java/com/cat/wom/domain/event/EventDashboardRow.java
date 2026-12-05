package com.cat.wom.domain.event;

/**
 * One dashboard row: the four legacy classes for a single event type.
 * {@code process}/{@code queue} are zero in the approved SIT dump (it contains only
 * class 0 and 1); they are still returned so the UI grid keeps its shape.
 */
public record EventDashboardRow(
        Long eventTypeCode,
        String eventTypeLabel,
        long queueCount,
        long processCount,
        long successCount,
        long errorCount) {
}
