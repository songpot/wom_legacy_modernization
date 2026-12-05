package com.cat.wom.api.event;

import com.cat.wom.api.web.PageResponse;
import com.cat.wom.application.event.EventActionService;
import com.cat.wom.application.event.EventQueryService;
import com.cat.wom.domain.event.EventSearchCriteria;
import com.cat.wom.domain.event.NormalisedEvent;
import com.cat.wom.domain.event.SummaryCriteria;
import com.cat.wom.domain.shared.PageRequest;
import com.cat.wom.domain.shared.PageResult;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

/** UI API for Event Info (contract: api-specification.md, /api/ui/v1/events). */
@RestController
@RequestMapping("/api/ui/v1/events")
public class EventController {

    private final EventQueryService queries;
    private final EventActionService actions;

    public EventController(EventQueryService queries, EventActionService actions) {
        this.queries = queries;
        this.actions = actions;
    }

    @GetMapping
    public PageResponse<EventRow> search(
            @RequestParam(required = false) String normalisedEventId,
            @RequestParam(required = false) String parentNormalisedEventId,
            @RequestParam(required = false) String externalFileRecordNr,
            @RequestParam(required = false) String aPartyId,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) LocalDateTime fromEventDate,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) LocalDateTime toEventDate,
            @RequestParam(required = false) Long eventClassCode,
            @RequestParam(required = false) Long eventTypeCode,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "10") int size,
            @RequestParam(required = false) String sort,
            @RequestParam(required = false) String direction) {

        EventSearchCriteria criteria = new EventSearchCriteria(normalisedEventId, parentNormalisedEventId,
                externalFileRecordNr, aPartyId, fromEventDate, toEventDate, eventClassCode, eventTypeCode);
        PageResult<NormalisedEvent> result = queries.search(criteria, PageRequest.of(page, size, sort, direction));
        return new PageResponse<>(result.items().stream().map(EventRow::from).toList(), result.total(),
                result.page(), result.size());
    }

    @GetMapping("/{normalisedEventId}")
    public EventDetail detail(@PathVariable long normalisedEventId) {
        return EventDetail.from(queries.detail(normalisedEventId));
    }

    @GetMapping("/{normalisedEventId}/history")
    public List<EventHistoryRow> history(@PathVariable long normalisedEventId) {
        List<NormalisedEvent> children = queries.history(normalisedEventId);
        return java.util.stream.IntStream.range(0, children.size())
                .mapToObj(index -> EventHistoryRow.from(index, children.get(index)))
                .toList();
    }

    @GetMapping("/summary")
    public List<SummaryRow> summary(
            @RequestParam(required = false) String externalFileRecordNr,
            @RequestParam(required = false) String aPartyId,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) LocalDateTime fromEventDate,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) LocalDateTime toEventDate,
            @RequestParam(required = false) String eventSource,
            @RequestParam(required = false) Long eventClassCode,
            @RequestParam(required = false) Long eventTypeCode) {
        return queries.summary(new SummaryCriteria(externalFileRecordNr, aPartyId, fromEventDate, toEventDate,
                        eventSource, eventClassCode, eventTypeCode, null))
                .stream()
                .map(row -> new SummaryRow(row.eventClassCode(), row.eventClassLabel(), row.eventTypeCode(),
                        row.eventTypeLabel(), row.total()))
                .toList();
    }

    @GetMapping("/dashboard")
    public List<DashboardRow> dashboard(
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) LocalDateTime fromEventDate,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) LocalDateTime toEventDate,
            @RequestParam(required = false) Long eventClassCode,
            @RequestParam(required = false) String system) {
        return queries.dashboard(new SummaryCriteria(null, null, fromEventDate, toEventDate, null, eventClassCode,
                        null, system))
                .stream()
                .map(row -> new DashboardRow(row.eventTypeCode(), row.eventTypeLabel(), row.queue(), row.process(),
                        row.success(), row.error()))
                .toList();
    }

    @GetMapping("/dashboard-by-system")
    public List<SystemDashboardRow> dashboardBySystem(
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) LocalDateTime fromEventDate,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) LocalDateTime toEventDate) {
        return queries.dashboardBySystem(new SummaryCriteria(null, null, fromEventDate, toEventDate, null, null,
                        null, null))
                .stream()
                .map(row -> new SystemDashboardRow(row.system(), row.queue(), row.process(), row.success(),
                        row.error()))
                .toList();
    }

    /** Legacy SY lookup: latest successful EVENT_TYPE_CODE 144 event for the party. */
    @GetMapping("/sy-info")
    public EventDetail syInfo(@RequestParam String aPartyId) {
        return EventDetail.from(queries.syInfo(aPartyId));
    }

    @GetMapping("/types")
    public List<TypeOption> types() {
        return queries.eventTypes().stream().map(option -> new TypeOption(option.code(), option.label())).toList();
    }

    /**
     * ReOrder / Go Next Step / Recallback / SY Fix. Always answers 501: the approved
     * scope forbids real processing for these actions.
     */
    @PostMapping("/{normalisedEventId}/actions")
    public void requestAction(@PathVariable long normalisedEventId, @Valid @RequestBody ActionRequest request) {
        actions.requestPlaceholderAction(normalisedEventId, request.action());
    }

    public record ActionRequest(@NotBlank String action) {
    }

    public record EventRow(long normalisedEventId, String externalFileRecordNr, String aPartyId, String bPartyId,
                           String cPartyId, LocalDateTime eventStartDate, Long eventClassCode, String eventClass,
                           Long eventTypeCode, BigDecimal charge) {
        static EventRow from(NormalisedEvent event) {
            return new EventRow(event.normalisedEventId(), event.externalFileRecordNr(), event.aPartyId(),
                    event.bPartyId(), event.cPartyId(), event.chargeStartDate(), event.eventClassCode(),
                    event.eventClass() == null ? null : event.eventClass().label(), event.eventTypeCode(),
                    event.charge());
        }
    }

    public record EventDetail(long normalisedEventId, Long parentNormalisedEventId, String externalFileRecordNr,
                              Long originalFileRecordNr, BigDecimal fileRecordNr, Long reprocessedCount,
                              String aPartyId, String aPartyNetworkId, String aPartyName, String bPartyId,
                              String bPartyNetworkId, String cPartyId, LocalDateTime eventStartDate,
                              LocalDateTime processStartDate, LocalDateTime processEndDate,
                              LocalDateTime replyDate, Long eventClassCode, String eventClass, Long eventTypeCode,
                              Long eventSubTypeCode, Long replyClassCode, String replyMessage, Long errorMessageId,
                              String errorMessage, String eventSource, BigDecimal charge, boolean readOnly,
                              boolean attachmentPresent) {
        static EventDetail from(NormalisedEvent event) {
            return new EventDetail(event.normalisedEventId(), event.parentNormalisedEventId(),
                    event.externalFileRecordNr(), event.originalFileRecordNr(), event.fileRecordNr(),
                    event.reprocessedCount(), event.aPartyId(), event.aPartyNetworkId(), event.aPartyName(),
                    event.bPartyId(), event.bPartyNetworkId(), event.cPartyId(), event.chargeStartDate(),
                    event.periodStartDate(), event.periodEndDate(),
                    // Reply Date has no verified legacy source column (BACKEND-CLR-05): return null rather than guess.
                    null,
                    event.eventClassCode(), event.eventClass() == null ? null : event.eventClass().label(),
                    event.eventTypeCode(), event.eventSubTypeCode(), null, null,
                    event.errorMessageId(), event.errorMessage(), event.eventSource(), event.charge(),
                    event.detailReadOnly(), event.attachmentPresent());
        }
    }

    public record EventHistoryRow(int id, LocalDateTime eventStartDate, Long eventClassCode, String eventClass,
                                  Long eventTypeCode, String eventType, String errorMessage) {
        static EventHistoryRow from(int index, NormalisedEvent event) {
            return new EventHistoryRow(index, event.chargeStartDate(), event.eventClassCode(),
                    event.eventClass() == null ? null : event.eventClass().label(), event.eventTypeCode(), null,
                    event.errorMessage());
        }
    }

    public record SummaryRow(Long eventClassCode, String eventClassLabel, Long eventTypeCode, String eventTypeLabel,
                             long total) {
    }

    public record DashboardRow(Long eventTypeCode, String eventTypeLabel, long queue, long process, long success,
                               long error) {
    }

    public record SystemDashboardRow(String system, long queue, long process, long success, long error) {
    }

    public record TypeOption(long value, String label) {
    }
}
