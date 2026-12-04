"use client";

import { EditOutlined } from "@ant-design/icons";
import { Button } from "antd";
import type { TableProps } from "antd";

import { LegacyTable } from "@/components/common/LegacyTable";
import { formatBuddhistDateTime, MISSING_VALUE } from "@/lib/datetime";
import { getEventClassName } from "@/mocks/event-info/event-classes";
import { getEventTypeName } from "@/mocks/event-info/event-types";
import type { EventRecord } from "@/types/event-info";

interface EventResultsTableProps {
  rows: EventRecord[];
  onEdit: (event: EventRecord) => void;
}

type ColumnDef = NonNullable<TableProps<EventRecord>["columns"]>[number];

/** Legacy results grid: nine columns, sortable headers, icon-only Edit action. */
export function EventResultsTable({ rows, onEdit }: EventResultsTableProps) {
  const columns: ColumnDef[] = [
    {
      title: "External File Record Nr",
      dataIndex: "externalFileRecordNr",
      key: "externalFileRecordNr",
      sorter: (left: EventRecord, right: EventRecord) =>
        left.externalFileRecordNr.localeCompare(right.externalFileRecordNr),
      render: (value: string) => <span className="wom-cell-mono">{value}</span>,
    },
    {
      title: "A Party Id",
      dataIndex: "aPartyId",
      key: "aPartyId",
      sorter: (left: EventRecord, right: EventRecord) => left.aPartyId.localeCompare(right.aPartyId),
      render: (value: string) => <span className="wom-cell-mono">{value}</span>,
    },
    {
      title: "B Party Id",
      dataIndex: "bPartyId",
      key: "bPartyId",
      sorter: (left: EventRecord, right: EventRecord) =>
        (left.bPartyId ?? "").localeCompare(right.bPartyId ?? ""),
      render: (value: string | null) =>
        value ? (
          <span className="wom-cell-mono">{value}</span>
        ) : (
          <span className="wom-cell-muted">{MISSING_VALUE}</span>
        ),
    },
    {
      title: "C Party Id",
      dataIndex: "cPartyId",
      key: "cPartyId",
      sorter: (left: EventRecord, right: EventRecord) =>
        (left.cPartyId ?? "").localeCompare(right.cPartyId ?? ""),
      render: (value: string | null) =>
        value ? (
          <span className="wom-cell-mono">{value}</span>
        ) : (
          <span className="wom-cell-muted">{MISSING_VALUE}</span>
        ),
    },
    {
      title: "Event Start Date",
      dataIndex: "eventStartDate",
      key: "eventStartDate",
      sorter: (left: EventRecord, right: EventRecord) =>
        Date.parse(left.eventStartDate) - Date.parse(right.eventStartDate),
      render: (value: string) => formatBuddhistDateTime(value),
    },
    {
      title: "Event Class",
      dataIndex: "eventClassCode",
      key: "eventClassCode",
      sorter: (left: EventRecord, right: EventRecord) =>
        getEventClassName(left.eventClassCode).localeCompare(getEventClassName(right.eventClassCode)),
      render: (code: string) => getEventClassName(code),
    },
    {
      title: "Event Type",
      dataIndex: "eventTypeCode",
      key: "eventTypeCode",
      sorter: (left: EventRecord, right: EventRecord) =>
        getEventTypeName(left.eventTypeCode).localeCompare(getEventTypeName(right.eventTypeCode)),
      render: (code: string) => getEventTypeName(code),
    },
    {
      title: "Charge",
      dataIndex: "charge",
      key: "charge",
      align: "right",
      sorter: (left: EventRecord, right: EventRecord) =>
        (left.charge ?? -1) - (right.charge ?? -1),
      render: (value: number | null) =>
        value === null ? (
          <span className="wom-cell-muted">{MISSING_VALUE}</span>
        ) : (
          <span className="wom-cell-numeric">{value}</span>
        ),
    },
    {
      title: "Edit",
      key: "edit",
      width: 60,
      render: (_value: unknown, record: EventRecord) => (
        <Button
          aria-label={`Edit event ${record.normalisedEventId}`}
          className="wom-edit-button"
          data-testid={`edit-event-${record.normalisedEventId}`}
          icon={<EditOutlined />}
          onClick={() => onEdit(record)}
          size="small"
        />
      ),
    },
  ];

  return (
    <LegacyTable
      columns={columns}
      dataSource={rows}
      emptyText="ไม่พบข้อมูล"
      rowKey="normalisedEventId"
      searchableText={(record) =>
        `${record.externalFileRecordNr} ${record.aPartyId} ${getEventClassName(
          record.eventClassCode,
        )} ${getEventTypeName(record.eventTypeCode)}`
      }
      testId="event-results-table"
    />
  );
}
