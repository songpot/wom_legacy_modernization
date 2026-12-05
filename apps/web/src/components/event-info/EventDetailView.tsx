"use client";

import { DownloadOutlined } from "@ant-design/icons";
import { Input, Select } from "antd";
import type { ReactNode } from "react";

import { LegacyButton } from "@/components/common/LegacyButton";
import { useReferenceData } from "@/components/providers/ReferenceDataProvider";
import { formatBuddhistDateTime } from "@/lib/datetime";
import type { EventHistoryEntry, EventRecord } from "@/types/event-info";

import { EventHistoryTable } from "./EventHistoryTable";

interface EventDetailViewProps {
  event: EventRecord;
  history: EventHistoryEntry[];
  onBack: () => void;
  onExport: () => void;
  /** Placeholder actions; the API audits them and answers 501 by design. */
  onAction: (action: string) => void;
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
 * The approved backend scope keeps Event Detail read-only: the fields render as
 * legacy text boxes but never write back. Only the class-specific placeholder
 * actions are clickable, and the API answers 501 for them.
 */
export function EventDetailView({
  event,
  history,
  onBack,
  onExport,
  onAction,
}: EventDetailViewProps) {
  const { eventClasses, eventTypes, classLabel, typeLabel } = useReferenceData();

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
          <Input readOnly size="small" value={String(event.reprocessedCount)} />
        </FieldRow>
        <FieldRow label="A Party Id">
          <Input readOnly size="small" value={event.aPartyId} />
        </FieldRow>
        <FieldRow label="A Party Network Id">
          <Input readOnly size="small" value={event.aPartyNetworkId ?? ""} />
        </FieldRow>
        <FieldRow label="A Party Name">
          <Input readOnly size="small" value={event.aPartyName ?? ""} />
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
            options={eventClasses.map((item) => ({ value: item.code, label: item.name }))}
            placeholder={classLabel(event.eventClassCode)}
            size="small"
            style={{ width: "100%" }}
            value={event.eventClassCode || undefined}
          />
        </FieldRow>
        <FieldRow label="Event Type Code">
          <Select
            disabled
            options={eventTypes.map((item) => ({ value: String(item.value), label: item.label }))}
            placeholder={typeLabel(event.eventTypeCode)}
            size="small"
            style={{ width: "100%" }}
            value={event.eventTypeCode || undefined}
          />
        </FieldRow>
        <FieldRow label="Event Sub Type Code">
          <Input readOnly size="small" value={event.eventSubTypeCode ?? ""} />
        </FieldRow>
        <FieldRow label="Reply Class Code">
          <Input readOnly size="small" value={event.replyClassCode ?? ""} />
        </FieldRow>
        <FieldRow label="Reply Message">
          <Input readOnly size="small" value={event.replyMessage ?? ""} />
        </FieldRow>
        <FieldRow label="Error Message ID">
          <Input readOnly size="small" value={event.errorMessageId ?? ""} />
        </FieldRow>
        <FieldRow label="Error Message">
          <Input readOnly size="small" value={event.errorMessage ?? ""} />
        </FieldRow>

        <div className="wom-history">
          <EventHistoryTable history={history} />
        </div>
      </div>

      <div className="wom-detail-actions">
        <LegacyButton disabled onClick={() => undefined} testId="detail-save" variant="save">
          Save
        </LegacyButton>
        <LegacyButton onClick={onBack} testId="detail-cancel" variant="cancel">
          Cancel
        </LegacyButton>
        {isErrorClass ? (
          <>
            <LegacyButton
              onClick={() => onAction("ReOrder")}
              testId="detail-reorder"
              variant="danger"
            >
              ReOrder
            </LegacyButton>
            <LegacyButton
              onClick={() => onAction("GoNextStep")}
              testId="detail-go-next-step"
              variant="step"
            >
              Go Next Step
            </LegacyButton>
          </>
        ) : null}
        {isSuccessClass ? (
          <LegacyButton
            onClick={() => onAction("Recallback")}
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
          Event Detail is read-only; the actions above are placeholders.
        </span>
      </div>
    </section>
  );
}
