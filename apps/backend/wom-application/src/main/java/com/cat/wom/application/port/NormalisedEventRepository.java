package com.cat.wom.application.port;

import com.cat.wom.domain.event.EventDashboardRow;
import com.cat.wom.domain.event.EventSearchCriteria;
import com.cat.wom.domain.event.EventSummaryRow;
import com.cat.wom.domain.event.NormalisedEvent;
import com.cat.wom.domain.event.SummaryCriteria;
import com.cat.wom.domain.event.SystemDashboardRow;
import com.cat.wom.domain.shared.PageRequest;
import com.cat.wom.domain.shared.PageResult;

import java.util.List;
import java.util.Optional;

public interface NormalisedEventRepository {

    PageResult<NormalisedEvent> search(EventSearchCriteria criteria, PageRequest page);

    Optional<NormalisedEvent> findById(long normalisedEventId);

    /** Children of an event, oldest first (Event History grid). */
    List<NormalisedEvent> findChildren(long parentNormalisedEventId);

    List<EventSummaryRow> summarise(SummaryCriteria criteria);

    List<EventDashboardRow> dashboard(SummaryCriteria criteria);

    List<SystemDashboardRow> dashboardBySystem(SummaryCriteria criteria);

    /** Latest successful SY event (EVENT_TYPE_CODE 144, ERROR_MESSAGE_ID 0) for a party. */
    Optional<NormalisedEvent> findLatestSuccessfulSyEvent(String aPartyId);
}
