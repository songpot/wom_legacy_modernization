package com.cat.wom.application.event;

import com.cat.wom.application.exception.NotFoundException;
import com.cat.wom.application.exception.ValidationException;
import com.cat.wom.application.port.NormalisedEventRepository;
import com.cat.wom.application.port.ReferenceCodeRepository;
import com.cat.wom.application.security.MenuIds;
import com.cat.wom.application.security.PermissionService;
import com.cat.wom.domain.event.EventClass;
import com.cat.wom.domain.event.EventDashboardRow;
import com.cat.wom.domain.event.EventSearchCriteria;
import com.cat.wom.domain.event.EventSummaryRow;
import com.cat.wom.domain.event.NormalisedEvent;
import com.cat.wom.domain.event.SummaryCriteria;
import com.cat.wom.domain.event.SystemDashboardRow;
import com.cat.wom.domain.security.Permission;
import com.cat.wom.domain.shared.PageRequest;
import com.cat.wom.domain.shared.PageResult;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Comparator;
import java.util.List;
import java.util.Map;

/**
 * Read-only Event Info queries. Event Detail must stay read-only (approved scope),
 * so this service exposes no mutation.
 */
@Service
@Transactional(readOnly = true)
public class EventQueryService {

    /** REFERENCE_CODE type 60038 = GSM_NE_TYPE, the label source of Event Type. */
    public static final long EVENT_TYPE_REFERENCE_TYPE_ID = 60038L;

    /** Legacy SY query constant (legacy/php/cat_rtc_om/check_change_sim_ws.php). */
    public static final long SY_EVENT_TYPE_CODE = 144L;

    private final NormalisedEventRepository events;
    private final ReferenceCodeRepository referenceCodes;
    private final PermissionService permissions;

    public EventQueryService(NormalisedEventRepository events, ReferenceCodeRepository referenceCodes,
                             PermissionService permissions) {
        this.events = events;
        this.referenceCodes = referenceCodes;
        this.permissions = permissions;
    }

    public PageResult<NormalisedEvent> search(EventSearchCriteria criteria, PageRequest page) {
        permissions.require(MenuIds.EVENT_INFO, Permission.VIEW);
        return events.search(criteria, page);
    }

    public NormalisedEvent detail(long normalisedEventId) {
        permissions.require(MenuIds.EVENT_INFO, Permission.VIEW);
        return events.findById(normalisedEventId)
                .orElseThrow(() -> new NotFoundException("Normalised event", normalisedEventId));
    }

    /**
     * Event History. The legacy query behind this grid is not part of the approved
     * source, so the POC returns child events (parent id = requested id) ordered by
     * id; see BACKEND-CLR-03.
     */
    public List<NormalisedEvent> history(long normalisedEventId) {
        permissions.require(MenuIds.EVENT_INFO, Permission.VIEW);
        return events.findChildren(normalisedEventId);
    }

    public List<EventSummaryView> summary(SummaryCriteria criteria) {
        permissions.require(MenuIds.EVENT_SUMMARY, Permission.VIEW);
        Map<Long, String> labels = referenceCodes.labels(EVENT_TYPE_REFERENCE_TYPE_ID);
        return events.summarise(criteria).stream()
                .map(row -> new EventSummaryView(
                        row.eventClassCode(),
                        EventClass.labelOf(row.eventClassCode()),
                        row.eventTypeCode(),
                        label(labels, row.eventTypeCode(), row.eventTypeLabel()),
                        row.total()))
                .toList();
    }

    public List<EventDashboardView> dashboard(SummaryCriteria criteria) {
        permissions.require(MenuIds.EVENT_DASHBOARD, Permission.VIEW);
        Map<Long, String> labels = referenceCodes.labels(EVENT_TYPE_REFERENCE_TYPE_ID);
        return events.dashboard(criteria).stream()
                .map(row -> new EventDashboardView(
                        row.eventTypeCode(),
                        label(labels, row.eventTypeCode(), row.eventTypeLabel()),
                        row.queueCount(),
                        row.processCount(),
                        row.successCount(),
                        row.errorCount()))
                .toList();
    }

    public List<SystemDashboardView> dashboardBySystem(SummaryCriteria criteria) {
        permissions.require(MenuIds.EVENT_DASHBOARD_BY_SYSTEM, Permission.VIEW);
        return events.dashboardBySystem(criteria).stream()
                .map(row -> new SystemDashboardView(
                        row.system(), row.queueCount(), row.processCount(), row.successCount(), row.errorCount()))
                .toList();
    }

    public NormalisedEvent syInfo(String aPartyId) {
        permissions.require(MenuIds.SY_INFO, Permission.VIEW);
        if (aPartyId == null || aPartyId.isBlank()) {
            throw new ValidationException("aPartyId is required", Map.of("aPartyId", "aPartyId is required"));
        }
        return events.findLatestSuccessfulSyEvent(aPartyId.trim())
                .orElseThrow(() -> new NotFoundException("SY event for party", aPartyId.trim()));
    }

    public List<EventTypeOption> eventTypes() {
        permissions.require(MenuIds.EVENT_INFO, Permission.VIEW);
        return referenceCodes.labels(EVENT_TYPE_REFERENCE_TYPE_ID).entrySet().stream()
                .sorted(Map.Entry.comparingByKey(Comparator.naturalOrder()))
                .map(entry -> new EventTypeOption(entry.getKey(), entry.getValue()))
                .toList();
    }

    private static String label(Map<Long, String> labels, Long code, String fallback) {
        if (code == null) {
            return fallback;
        }
        return labels.getOrDefault(code, fallback);
    }

    public record EventSummaryView(Long eventClassCode, String eventClassLabel, Long eventTypeCode,
                                   String eventTypeLabel, long total) {
    }

    public record EventDashboardView(Long eventTypeCode, String eventTypeLabel,
                                     long queue, long process, long success, long error) {
    }

    public record SystemDashboardView(String system, long queue, long process, long success, long error) {
    }

    public record EventTypeOption(long code, String label) {
    }
}
