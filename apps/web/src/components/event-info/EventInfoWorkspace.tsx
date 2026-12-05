"use client";

import { App } from "antd";
import { useCallback, useEffect, useState } from "react";

import { LegacyPanel } from "@/components/common/LegacyPanel";
import { EventInfoLayout } from "@/components/layout/EventInfoLayout";
import { downloadMockExport } from "@/lib/download";
import { toEventRecord, toEventRecordFromDetail, toHistoryEntry } from "@/lib/mappers";
import { errorMessage, womGet, womPost } from "@/lib/wom-api";
import type { EventDetailDto, EventHistoryDto, EventRowDto, Page } from "@/lib/wom-api";
import {
  EMPTY_SEARCH_CRITERIA,
  type EventHistoryEntry,
  type EventRecord,
  type EventSearchCriteria,
} from "@/types/event-info";
import {
  exportEventDetail,
  exportEvents,
  LOT_SIZE,
} from "@/services/event-info-service";

import { EventDetailView } from "./EventDetailView";
import { EventResultsTable } from "./EventResultsTable";
import { EventSearchPanel } from "./EventSearchPanel";

/**
 * Event Info > Event workspace: search, results grid and the full-page Event
 * Detail, all served by the WOM backend.
 *
 * The legacy screen loads "Lot 1" (the first {@link LOT_SIZE} matching rows); the
 * grid pages inside that lot exactly as before.
 */
export function EventInfoWorkspace() {
  const { message } = App.useApp();
  const [criteria, setCriteria] = useState<EventSearchCriteria>(EMPTY_SEARCH_CRITERIA);
  const [rows, setRows] = useState<EventRecord[]>([]);
  const [total, setTotal] = useState(0);
  const [loading, setLoading] = useState(false);
  const [searchError, setSearchError] = useState<string | null>(null);
  const [detailEventId, setDetailEventId] = useState<string | null>(null);
  const [detailEvent, setDetailEvent] = useState<EventRecord | null>(null);
  const [detailHistory, setDetailHistory] = useState<EventHistoryEntry[]>([]);
  const [detailLoading, setDetailLoading] = useState(false);

  const loadEvents = useCallback(async (next: EventSearchCriteria) => {
    setLoading(true);
    setSearchError(null);
    try {
      const page = await womGet<Page<EventRowDto>>("events", {
        normalisedEventId: next.normalisedEventId,
        parentNormalisedEventId: next.parentNormalisedEventId,
        externalFileRecordNr: next.externalFileRecordNr,
        aPartyId: next.aPartyId,
        fromEventDate: next.fromEventDate,
        toEventDate: next.toEventDate,
        eventClassCode: next.eventClassCode,
        eventTypeCode: next.eventTypeCode,
        page: 0,
        size: LOT_SIZE,
      });
      setRows(page.items.map(toEventRecord));
      setTotal(page.total);
    } catch (error) {
      setRows([]);
      setTotal(0);
      setSearchError(errorMessage(error));
    } finally {
      setLoading(false);
    }
  }, []);

  useEffect(() => {
    void loadEvents(criteria);
  }, [criteria, loadEvents]);

  useEffect(() => {
    if (!detailEventId) {
      setDetailEvent(null);
      setDetailHistory([]);
      return;
    }
    let cancelled = false;
    setDetailLoading(true);
    Promise.all([
      womGet<EventDetailDto>(`events/${detailEventId}`),
      womGet<EventHistoryDto[]>(`events/${detailEventId}/history`),
    ])
      .then(([detail, history]) => {
        if (cancelled) return;
        setDetailEvent(toEventRecordFromDetail(detail));
        setDetailHistory(history.map(toHistoryEntry));
      })
      .catch((error: unknown) => {
        if (cancelled) return;
        message.error(errorMessage(error));
        setDetailEventId(null);
      })
      .finally(() => {
        if (!cancelled) setDetailLoading(false);
      });
    return () => {
      cancelled = true;
    };
  }, [detailEventId, message]);

  const handleSearch = (next: EventSearchCriteria) => {
    setCriteria(next);
    setDetailEventId(null);
  };

  const handleReset = () => {
    setCriteria(EMPTY_SEARCH_CRITERIA);
    setDetailEventId(null);
  };

  const handleExportResults = () => {
    downloadMockExport(exportEvents(rows));
  };

  const handleExportDetail = () => {
    if (!detailEvent) return;
    downloadMockExport(exportEventDetail(detailEvent, detailHistory));
  };

  /** ReOrder / Go Next Step / Recallback / SY Fix stay placeholders in the API. */
  const handleAction = async (action: string) => {
    if (!detailEventId) return;
    try {
      await womPost(`events/${detailEventId}/actions`, { action });
    } catch {
      message.info(`${action} is a placeholder — the backend does not process it in this phase.`);
    }
  };

  return (
    <EventInfoLayout breadcrumb="Event Info / Event" title="Event Search">
      {detailEvent ? (
        <EventDetailView
          event={detailEvent}
          history={detailHistory}
          onAction={handleAction}
          onBack={() => setDetailEventId(null)}
          onExport={handleExportDetail}
        />
      ) : detailLoading && detailEventId ? (
        <LegacyPanel title="Event Detail">
          <p className="wom-lot-summary">กำลังโหลดข้อมูล…</p>
        </LegacyPanel>
      ) : (
        <>
          <EventSearchPanel
            criteria={criteria}
            exportDisabled={rows.length === 0}
            onExport={handleExportResults}
            onReset={handleReset}
            onSearch={handleSearch}
          />

          <LegacyPanel
            meta={`${total.toLocaleString("en-US")} records match · lot 1 (${rows.length} loaded)`}
            testId="event-results-panel"
            title="Lot 1"
          >
            {searchError ? (
              <p className="wom-lot-summary" data-testid="event-search-error">
                {searchError}
              </p>
            ) : null}
            <EventResultsTable
              loading={loading}
              onEdit={(record: EventRecord) => setDetailEventId(record.normalisedEventId)}
              rows={rows}
            />
          </LegacyPanel>
        </>
      )}
    </EventInfoLayout>
  );
}
