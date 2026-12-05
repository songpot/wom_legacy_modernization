package com.cat.wom.domain.event;

/**
 * Event Dashboard By System row. "System" is the legacy {@code EVENT_SOURCE}
 * column; that mapping is recorded as an assumption in
 * documentation/10-wom-backend/need-clarification.md (BACKEND-CLR-04).
 */
public record SystemDashboardRow(
        String system,
        long queueCount,
        long processCount,
        long successCount,
        long errorCount) {
}
