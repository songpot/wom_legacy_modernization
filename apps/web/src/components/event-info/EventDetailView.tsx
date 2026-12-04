"use client";

import { DownloadOutlined } from "@ant-design/icons";
import { App, Input, InputNumber, Select } from "antd";
import type { ReactNode } from "react";
import { useState } from "react";

import { LegacyButton } from "@/components/common/LegacyButton";
import { formatBuddhistDateTime } from "@/lib/datetime";
import { EVENT_CLASSES } from "@/mocks/event-info/event-classes";
import { EVENT_TYPES } from "@/mocks/event-info/event-types";
import type {
  EventHistoryEntry,
  EventRecord,
  MockEditableEventFields,
} from "@/types/event-info";

import { EventHistoryTable } from "./EventHistoryTable";

interface EventDetailViewProps {
  event: EventRecord;
  history: EventHistoryEntry[];
  onBack: () => void;
  onExport: () => void;
  onPersistMockEdits: (patch: Partial<MockEditableEventFields>) => void;
}

function FieldRow({ label, children }: { label: string; children: ReactNode }) {
  return (
    <div className="wom-detail-row">
      <span className="wom-detail-row__label">{label}</span>
      <span className="wom-detail-row__value">{children}</span>
    </div>
  );
}

/**
 * Legacy Event Detail screen (full page, as in the reference screenshots).
 *
 * All fields render as legacy text boxes. Only Reprocessed Count, A Party Name,
 * Reply Message and Error Message are mock-editable; the rest are read-only
 * because no update rules were confirmed (OQ-07).
 */
export function EventDetailView({
  event,
  history,
  onBack,
  onExport,
  onPersistMockEdits,
}: EventDetailViewProps) {
  const { message } = App.useApp();
  const [draft, setDraft] = useState<MockEditableEventFields>({
    reprocessedCount: event.reprocessedCount,
    aPartyName: event.aPartyName,
    replyMessage: event.replyMessage,
    errorMessage: event.errorMessage,
  });

  const updateDraft = (patch: Partial<MockEditableEventFields>) => {
    const next = { ...draft, ...patch };
    setDraft(next);
    onPersistMockEdits(patch);
  };

  // Legacy shows class-specific actions on the detail footer (Error: ReOrder +
  // Go Next Step, Success: Recallback). Their real behaviour is undocumented.
  const isErrorClass = event.eventClassCode === "1";
  const isSuccessClass = event.eventClassCode === "0";

  return (
    <section className="wom-detail" data-testid="event-detail">
      <div className="wom-section-header">
        <span>Event Detail</span>
        <span className="wom-section-header__meta">{event.normalisedEventId}</span>
      </div>

      <div className="wom-detail__body">
        <FieldRow label="Normalised Event Id">
          <Input readOnly size="small" value={event.normalisedEventId} />
        </FieldRow>
        <FieldRow label="Parent Normalised Event Id">
          <Input readOnly size="small" value={event.parentNormalisedEventId ?? ""} />
        </FieldRow>
        <FieldRow label="External File Record Nr">
          <Input readOnly size="small" value={event.externalFileRecordNr} />
        </FieldRow>
        <FieldRow label="Original File Record Nr">
          <Input readOnly size="small" value={event.originalFileRecordNr ?? ""} />
        </FieldRow>
        <FieldRow label="File Record Nr">
          <Input readOnly size="small" value={event.fileRecordNr} />
        </FieldRow>
        <FieldRow label="Reprocessed Count">
          <InputNumber
            data-testid="detail-reprocessed-count"
            min={0}
            onChange={(value) => updateDraft({ reprocessedCount: Number(value ?? 0) })}
            precision={0}
            size="small"
            style={{ width: "100%" }}
            value={draft.reprocessedCount}
          />
        </FieldRow>
        <FieldRow label="A Party Id">
          <Input readOnly size="small" value={event.aPartyId} />
        </FieldRow>
        <FieldRow label="A Party Network Id">
          <Input readOnly size="small" value={event.aPartyNetworkId ?? ""} />
        </FieldRow>
        <FieldRow label="A Party Name">
          <Input
            data-testid="detail-a-party-name"
            onChange={(changeEvent) => updateDraft({ aPartyName: changeEvent.target.value || null })}
            size="small"
            value={draft.aPartyName ?? ""}
          />
        </FieldRow>
        <FieldRow label="Event Start Date">
          <Input readOnly size="small" value={formatBuddhistDateTime(event.eventStartDate)} />
        </FieldRow>
        <FieldRow label="Process Start Date">
          <Input readOnly size="small" value={formatBuddhistDateTime(event.processStartDate)} />
        </FieldRow>
        <FieldRow label="Process End Date">
          <Input readOnly size="small" value={formatBuddhistDateTime(event.processEndDate)} />
        </FieldRow>
        <FieldRow label="Reply Date">
          <Input readOnly size="small" value={formatBuddhistDateTime(event.replyDate)} />
        </FieldRow>
        <FieldRow label="Event Class Code">
          <Select
            disabled
            options={EVENT_CLASSES.map((item) => ({ value: item.code, label: item.name }))}
            size="small"
            style={{ width: "100%" }}
            value={event.eventClassCode}
          />
        </FieldRow>
        <FieldRow label="Event Type Code">
          <Select
            disabled
            options={EVENT_TYPES.map((item) => ({ value: item.code, label: item.name }))}
            size="small"
            style={{ width: "100%" }}
            value={event.eventTypeCode}
          />
        </FieldRow>
        <FieldRow label="Event Sub Type Code">
          <Input readOnly size="small" value={event.eventSubTypeCode ?? ""} />
        </FieldRow>
        <FieldRow label="Reply Class Code">
          <Select
            disabled
            options={EVENT_CLASSES.map((item) => ({ value: item.code, label: item.name }))}
            size="small"
            style={{ width: "100%" }}
            value={event.replyClassCode ?? undefined}
          />
        </FieldRow>
        <FieldRow label="Reply Message">
          <Input
            data-testid="detail-reply-message"
            onChange={(changeEvent) =>
              updateDraft({ replyMessage: changeEvent.target.value || null })
            }
            size="small"
            value={draft.replyMessage ?? ""}
          />
        </FieldRow>
        <FieldRow label="Error Message ID">
          <Input readOnly size="small" value={event.errorMessageId ?? ""} />
        </FieldRow>
        <FieldRow label="Error Message">
          <Input
            data-testid="detail-error-message"
            onChange={(changeEvent) =>
              updateDraft({ errorMessage: changeEvent.target.value || null })
            }
            size="small"
            value={draft.errorMessage ?? ""}
          />
        </FieldRow>

        <div className="wom-history">
          <EventHistoryTable history={history} />
        </div>
      </div>

      <div className="wom-detail-actions">
        <LegacyButton
          onClick={() => message.success("Mock save — the edits stay in this browser session.")}
          testId="detail-save"
          variant="save"
        >
          Save
        </LegacyButton>
        <LegacyButton onClick={onBack} testId="detail-cancel" variant="cancel">
          Cancel
        </LegacyButton>
        {isErrorClass ? (
          <>
            <LegacyButton
              onClick={() =>
                message.info("ReOrder is a placeholder — the legacy behaviour is not documented (OQ-28).")
              }
              testId="detail-reorder"
              variant="danger"
            >
              ReOrder
            </LegacyButton>
            <LegacyButton
              onClick={() =>
                message.info("Go Next Step is a placeholder — the legacy behaviour is not documented (OQ-28).")
              }
              testId="detail-go-next-step"
              variant="step"
            >
              Go Next Step
            </LegacyButton>
          </>
        ) : null}
        {isSuccessClass ? (
          <LegacyButton
            onClick={() =>
              message.info("Recallback is a placeholder — the legacy behaviour is not documented (OQ-29).")
            }
            testId="detail-recallback"
            variant="step"
          >
            Recallback
          </LegacyButton>
        ) : null}
        <LegacyButton
          icon={<DownloadOutlined />}
          onClick={onExport}
          testId="detail-export"
          variant="export"
        >
          export to Excel
        </LegacyButton>
        <span className="wom-detail-actions__note">
          Mock editing — changes stay in this browser session only.
        </span>
      </div>
    </section>
  );
}
