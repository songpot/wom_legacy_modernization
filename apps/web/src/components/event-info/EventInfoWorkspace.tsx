"use client";

import { useMemo, useState } from "react";

import { LegacyPanel } from "@/components/common/LegacyPanel";
import { EventInfoLayout } from "@/components/layout/EventInfoLayout";
import { downloadMockExport } from "@/lib/download";
import {
  EMPTY_SEARCH_CRITERIA,
  type EventRecord,
  type EventSearchCriteria,
  type MockEditableEventFields,
} from "@/types/event-info";
import {
  exportEventDetail,
  exportEvents,
  filterEvents,
  getEventById,
  getEventHistory,
  LOT_SIZE,
  updateMockEvent,
} from "@/services/event-info-service";

import { EventDetailView } from "./EventDetailView";
import { EventResultsTable } from "./EventResultsTable";
import { EventSearchPanel } from "./EventSearchPanel";

/**
 * Event Info > Event workspace: search, lot navigation, results grid and the
 * full-page Event Detail, all over local mock data.
 */
export function EventInfoWorkspace() {
  const [criteria, setCriteria] = useState<EventSearchCriteria>(EMPTY_SEARCH_CRITERIA);
  const [detailEventId, setDetailEventId] = useState<string | null>(null);
  const [revision, setRevision] = useState(0);

  const filtered = useMemo(() => filterEvents(criteria), [criteria, revision]);
  const total = filtered.length;
  // The legacy search result bar still says "Lot 1"; the lot buttons were removed
  // from the screen, so only the first lot is ever loaded.
  const lotRows = filtered.slice(0, LOT_SIZE);

  const detailEvent = detailEventId ? getEventById(detailEventId) : null;
  const detailHistory = detailEventId ? getEventHistory(detailEventId) : [];

  const handleSearch = (next: EventSearchCriteria) => {
    setCriteria(next);
    setDetailEventId(null);
  };

  const handleReset = () => {
    setCriteria(EMPTY_SEARCH_CRITERIA);
    setDetailEventId(null);
  };

  const handleExportResults = () => {
    downloadMockExport(exportEvents(filterEvents(criteria)));
  };

  const handleExportDetail = () => {
    if (!detailEvent) return;
    downloadMockExport(
      exportEventDetail(detailEvent, getEventHistory(detailEvent.normalisedEventId)),
    );
  };

  const handleMockEdit = (patch: Partial<MockEditableEventFields>) => {
    if (!detailEventId) return;
    updateMockEvent(detailEventId, patch);
    setRevision((current) => current + 1);
  };

  return (
    <EventInfoLayout breadcrumb="Event Info / Event" title="Event Search">
      {detailEvent ? (
        <EventDetailView
          event={detailEvent}
          key={detailEvent.normalisedEventId}
          history={detailHistory}
          onBack={() => setDetailEventId(null)}
          onExport={handleExportDetail}
          onPersistMockEdits={handleMockEdit}
        />
      ) : (
        <>
          <EventSearchPanel
            criteria={criteria}
            exportDisabled={total === 0}
            onExport={handleExportResults}
            onReset={handleReset}
            onSearch={handleSearch}
          />

          <LegacyPanel
            meta={`Synthetic mock data · ${total.toLocaleString("en-US")} records`}
            testId="event-results-panel"
            title="Lot 1"
          >
            <EventResultsTable
              onEdit={(record: EventRecord) => setDetailEventId(record.normalisedEventId)}
              rows={lotRows}
            />
          </LegacyPanel>
        </>
      )}
    </EventInfoLayout>
  );
}
