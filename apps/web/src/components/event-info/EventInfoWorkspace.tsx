"use client";

import { useMemo, useState } from "react";

import { EventInfoLayout } from "@/components/layout/EventInfoLayout";
import { downloadMockExport } from "@/lib/download";
import {
  EMPTY_SEARCH_CRITERIA,
  type EventRecord,
  type EventSearchCriteria,
  type EventSortField,
  type EventSortOrder,
  type MockEditableEventFields,
} from "@/types/event-info";
import {
  exportEventDetail,
  exportEvents,
  filterEvents,
  getEventById,
  getEventHistory,
  LOT_SIZE,
  searchEvents,
  updateMockEvent,
} from "@/services/event-info-service";

import { EventDetailView } from "./EventDetailView";
import { EventExportAction } from "./EventExportAction";
import { EventResultsTable, type EventTableChange } from "./EventResultsTable";
import { EventSearchPanel } from "./EventSearchPanel";
import { LotNavigator } from "./LotNavigator";

/**
 * Event Info > Event workspace.
 * All state lives in the browser; the service is a local mock adapter.
 */
export function EventInfoWorkspace() {
  const [criteria, setCriteria] = useState<EventSearchCriteria>(EMPTY_SEARCH_CRITERIA);
  const [lot, setLot] = useState(1);
  const [page, setPage] = useState(1);
  const [pageSize, setPageSize] = useState(25);
  const [sortField, setSortField] = useState<EventSortField | null>(null);
  const [sortOrder, setSortOrder] = useState<EventSortOrder | null>(null);
  const [detailEventId, setDetailEventId] = useState<string | null>(null);
  const [revision, setRevision] = useState(0);

  const result = useMemo(
    () =>
      searchEvents(criteria, {
        lot,
        page,
        pageSize,
        sortField,
        sortOrder,
      }),
    [criteria, lot, page, pageSize, sortField, sortOrder, revision],
  );

  const lotRowCount = Math.max(0, Math.min(LOT_SIZE, result.total - (result.lot - 1) * LOT_SIZE));

  const detailEvent = detailEventId ? getEventById(detailEventId) : null;
  const detailHistory = detailEventId ? getEventHistory(detailEventId) : [];

  const handleSearch = (nextCriteria: EventSearchCriteria) => {
    setCriteria(nextCriteria);
    setLot(1);
    setPage(1);
  };

  const handleReset = () => {
    setCriteria(EMPTY_SEARCH_CRITERIA);
    setSortField(null);
    setSortOrder(null);
    setLot(1);
    setPage(1);
  };

  const handleTableChange = (change: EventTableChange) => {
    const sortChanged =
      change.sortField !== sortField || (change.sortOrder ?? null) !== (sortOrder ?? null);
    const pageSizeChanged = change.pageSize !== pageSize;

    setSortField(change.sortField);
    setSortOrder(change.sortOrder);
    setPageSize(change.pageSize);
    setPage(sortChanged || pageSizeChanged ? 1 : change.page);
  };

  const handleEdit = (event: EventRecord) => {
    setDetailEventId(event.normalisedEventId);
  };

  const handleApplyMockChanges = (fields: MockEditableEventFields) => {
    if (!detailEventId) {
      return;
    }
    updateMockEvent(detailEventId, fields);
    setRevision((current) => current + 1);
  };

  const handleExportResults = () => {
    const rows = filterEvents(criteria, sortField, sortOrder);
    downloadMockExport(exportEvents(rows));
  };

  const handleExportDetail = () => {
    if (!detailEvent) {
      return;
    }
    downloadMockExport(exportEventDetail(detailEvent, getEventHistory(detailEvent.normalisedEventId)));
  };

  return (
    <EventInfoLayout breadcrumb="Event Info / Event" title="Event Search">
      <EventSearchPanel
        criteria={criteria}
        onReset={handleReset}
        onSearch={handleSearch}
      />

      <section aria-label="Event Search Results" className="wom-panel">
        <div className="wom-section-header">
          <span>Event Search Results</span>
          <span className="wom-section-header__meta">
            Synthetic mock data · Total records:{" "}
            <strong data-testid="total-records-header">{result.total}</strong>
          </span>
        </div>

        <div className="wom-panel__body">
          <div className="wom-results-toolbar">
            <LotNavigator
              firstIndex={result.firstIndex}
              lastIndex={result.lastIndex}
              lot={result.lot}
              lotCount={result.lotCount}
              lotRowCount={lotRowCount}
              onNext={() => {
                setLot((current) => current + 1);
                setPage(1);
              }}
              onPrevious={() => {
                setLot((current) => Math.max(1, current - 1));
                setPage(1);
              }}
              total={result.total}
            />
            <EventExportAction
              disabled={result.total === 0}
              onExport={handleExportResults}
              testId="export-results-button"
            />
          </div>

          <EventResultsTable
            lotRowCount={lotRowCount}
            onEdit={handleEdit}
            onTableChange={handleTableChange}
            page={page}
            pageSize={pageSize}
            rows={result.rows}
            sortField={sortField}
            sortOrder={sortOrder}
          />
        </div>
      </section>

      <EventDetailView
        event={detailEvent}
        history={detailHistory}
        onApplyMockChanges={handleApplyMockChanges}
        onCancel={() => setDetailEventId(null)}
        onExport={handleExportDetail}
        open={detailEvent !== null}
      />
    </EventInfoLayout>
  );
}
