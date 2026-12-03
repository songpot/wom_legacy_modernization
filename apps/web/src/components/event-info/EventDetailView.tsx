"use client";

import { DownloadOutlined } from "@ant-design/icons";
import {
  Alert,
  App,
  Button,
  Descriptions,
  Input,
  InputNumber,
  Modal,
  Tag,
  Tooltip,
} from "antd";
import type { DescriptionsProps } from "antd";
import { useEffect, useState } from "react";

import { formatBuddhistDateTime, MISSING_VALUE } from "@/lib/datetime";
import { getEventClassName } from "@/mocks/event-info/event-classes";
import { getEventTypeName } from "@/mocks/event-info/event-types";
import type {
  EventHistoryEntry,
  EventRecord,
  MockEditableEventFields,
} from "@/types/event-info";

import { EventHistoryTable } from "./EventHistoryTable";

interface EventDetailViewProps {
  open: boolean;
  event: EventRecord | null;
  history: EventHistoryEntry[];
  onCancel: () => void;
  onApplyMockChanges: (fields: MockEditableEventFields) => void;
  onExport: () => void;
}

function readEditableFields(event: EventRecord): MockEditableEventFields {
  return {
    reprocessedCount: event.reprocessedCount,
    aPartyName: event.aPartyName,
    replyMessage: event.replyMessage,
    errorMessage: event.errorMessage,
  };
}

function text(value: string | number | null | undefined) {
  if (value === null || value === undefined || value === "") {
    return <span className="wom-cell-muted">{MISSING_VALUE}</span>;
  }
  return <span>{value}</span>;
}

/**
 * Event Detail grouped into the legacy field sections.
 * Four fields are mock-editable; changes never leave the browser session.
 */
export function EventDetailView({
  open,
  event,
  history,
  onCancel,
  onApplyMockChanges,
  onExport,
}: EventDetailViewProps) {
  const { message } = App.useApp();
  const [draft, setDraft] = useState<MockEditableEventFields | null>(null);

  useEffect(() => {
    setDraft(event ? readEditableFields(event) : null);
  }, [event]);

  if (!event || !draft) {
    return null;
  }

  const identityItems: DescriptionsProps["items"] = [
    { key: "normalisedEventId", label: "Normalised Event Id", children: text(event.normalisedEventId) },
    {
      key: "parentNormalisedEventId",
      label: "Parent Normalised Event Id",
      children: text(event.parentNormalisedEventId),
    },
    {
      key: "externalFileRecordNr",
      label: "External File Record Nr",
      children: text(event.externalFileRecordNr),
    },
    {
      key: "originalFileRecordNr",
      label: "Original File Record Nr",
      children: text(event.originalFileRecordNr),
    },
    { key: "fileRecordNr", label: "File Record Nr", children: text(event.fileRecordNr) },
    {
      key: "reprocessedCount",
      label: "Reprocessed Count",
      children: (
        <span className="wom-editable-field">
          <InputNumber
            data-testid="detail-reprocessed-count"
            min={0}
            onChange={(value) =>
              setDraft((current) =>
                current ? { ...current, reprocessedCount: Number(value ?? 0) } : current,
              )
            }
            precision={0}
            size="small"
            style={{ width: 100 }}
            value={draft.reprocessedCount}
          />
          <span className="wom-editable-hint">Mock-editable</span>
        </span>
      ),
    },
  ];

  const partyItems: DescriptionsProps["items"] = [
    { key: "aPartyId", label: "A Party Id", children: text(event.aPartyId) },
    { key: "aPartyNetworkId", label: "A Party Network Id", children: text(event.aPartyNetworkId) },
    {
      key: "aPartyName",
      label: "A Party Name",
      span: 2,
      children: (
        <span className="wom-editable-field">
          <Input
            data-testid="detail-a-party-name"
            onChange={(changeEvent) =>
              setDraft((current) =>
                current ? { ...current, aPartyName: changeEvent.target.value || null } : current,
              )
            }
            size="small"
            value={draft.aPartyName ?? ""}
          />
          <span className="wom-editable-hint">Mock-editable</span>
        </span>
      ),
    },
  ];

  const dateItems: DescriptionsProps["items"] = [
    { key: "eventStartDate", label: "Event Start Date", children: text(formatBuddhistDateTime(event.eventStartDate)) },
    {
      key: "processStartDate",
      label: "Process Start Date",
      children: text(formatBuddhistDateTime(event.processStartDate)),
    },
    { key: "processEndDate", label: "Process End Date", children: text(formatBuddhistDateTime(event.processEndDate)) },
    { key: "replyDate", label: "Reply Date", children: text(formatBuddhistDateTime(event.replyDate)) },
  ];

  const classificationItems: DescriptionsProps["items"] = [
    {
      key: "eventClassCode",
      label: "Event Class Code",
      children: text(`${event.eventClassCode} — ${getEventClassName(event.eventClassCode)}`),
    },
    {
      key: "eventTypeCode",
      label: "Event Type Code",
      children: text(`${event.eventTypeCode} — ${getEventTypeName(event.eventTypeCode)}`),
    },
    { key: "eventSubTypeCode", label: "Event Sub Type Code", children: text(event.eventSubTypeCode) },
    { key: "replyClassCode", label: "Reply Class Code", children: text(event.replyClassCode) },
  ];

  const replyItems: DescriptionsProps["items"] = [
    {
      key: "replyMessage",
      label: "Reply Message",
      span: 2,
      children: (
        <span className="wom-editable-field">
          <Input.TextArea
            autoSize={{ minRows: 1, maxRows: 3 }}
            data-testid="detail-reply-message"
            onChange={(changeEvent) =>
              setDraft((current) =>
                current ? { ...current, replyMessage: changeEvent.target.value || null } : current,
              )
            }
            size="small"
            value={draft.replyMessage ?? ""}
          />
          <span className="wom-editable-hint">Mock-editable</span>
        </span>
      ),
    },
    { key: "errorMessageId", label: "Error Message ID", children: text(event.errorMessageId) },
    {
      key: "errorMessage",
      label: "Error Message",
      span: 1,
      children: (
        <span className="wom-editable-field">
          <Input.TextArea
            autoSize={{ minRows: 1, maxRows: 3 }}
            data-testid="detail-error-message"
            onChange={(changeEvent) =>
              setDraft((current) =>
                current ? { ...current, errorMessage: changeEvent.target.value || null } : current,
              )
            }
            size="small"
            value={draft.errorMessage ?? ""}
          />
          <span className="wom-editable-hint">Mock-editable</span>
        </span>
      ),
    },
  ];

  const handleApply = () => {
    onApplyMockChanges(draft);
    message.success("Mock changes applied to this browser session only.");
  };

  return (
    <Modal
      destroyOnHidden
      footer={
        <div className="wom-detail-footer">
          <span className="wom-detail-footer__spacer" />
          <Button data-testid="detail-cancel" onClick={onCancel} size="small">
            Cancel
          </Button>
          <Button
            data-testid="detail-export"
            icon={<DownloadOutlined />}
            onClick={onExport}
            size="small"
          >
            Export to Excel
          </Button>
          <Button data-testid="detail-apply-mock" onClick={handleApply} size="small" type="primary">
            Apply mock edits
          </Button>
          <Tooltip title="Green action button from the reference screenshot. Label and behaviour are not documented (OQ-01).">
            <Button
              className="wom-button-placeholder"
              data-testid="detail-placeholder-action"
              size="small"
              type="primary"
            >
              Action (label TBC)
            </Button>
          </Tooltip>
        </div>
      }
      mask={{ closable: false }}
      onCancel={onCancel}
      open={open}
      styles={{
        body: { maxHeight: "68vh", overflowY: "auto", paddingRight: 6 },
      }}
      title={
        <span>
          Event Detail — <span className="wom-detail-id">{event.normalisedEventId}</span>{" "}
          <Tag color={event.status === "FAILED" ? "red" : "green"}>{event.status}</Tag>
        </span>
      }
      width={1120}
    >
      <Alert
        className="wom-detail-banner"
        showIcon
        title="UI mockup — mock edits are held in this browser session only. Nothing is saved to a backend."
        style={{ marginBottom: 12 }}
        type="info"
      />

      <div className="wom-detail-summary">
        <span className="wom-detail-id">External File Record Nr: {event.externalFileRecordNr}</span>
        <span className="wom-cell-muted">
          Charge: {event.charge === null ? MISSING_VALUE : event.charge.toFixed(2)}
        </span>
      </div>

      <section className="wom-detail-section">
        <h3 className="wom-detail-section__title">Event Identity</h3>
        <Descriptions bordered column={3} items={identityItems} size="small" />
      </section>

      <section className="wom-detail-section">
        <h3 className="wom-detail-section__title">Party</h3>
        <Descriptions bordered column={2} items={partyItems} size="small" />
      </section>

      <section className="wom-detail-section">
        <h3 className="wom-detail-section__title">Event Dates</h3>
        <Descriptions bordered column={2} items={dateItems} size="small" />
      </section>

      <section className="wom-detail-section">
        <h3 className="wom-detail-section__title">Classification</h3>
        <Descriptions bordered column={2} items={classificationItems} size="small" />
      </section>

      <section className="wom-detail-section">
        <h3 className="wom-detail-section__title">Reply and Error</h3>
        <Descriptions bordered column={2} items={replyItems} size="small" />
      </section>

      <section className="wom-detail-section">
        <h3 className="wom-detail-section__title">Event History</h3>
        <EventHistoryTable history={history} />
      </section>
    </Modal>
  );
}
