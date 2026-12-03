"use client";

import { Table } from "antd";
import type { TableProps } from "antd";

import { formatBuddhistDateTime, MISSING_VALUE } from "@/lib/datetime";
import { getEventClassName } from "@/mocks/event-info/event-classes";
import { getEventTypeName } from "@/mocks/event-info/event-types";
import type { EventHistoryEntry } from "@/types/event-info";

interface EventHistoryTableProps {
  history: EventHistoryEntry[];
}

type ColumnDef = NonNullable<TableProps<EventHistoryEntry>["columns"]>[number];

/** Read-only Event History grid (Id, Event Start Date, Event Class, Event Type, Error Message). */
export function EventHistoryTable({ history }: EventHistoryTableProps) {
  const columns: ColumnDef[] = [
    {
      title: "Id",
      dataIndex: "id",
      key: "id",
      width: 220,
      render: (value: string) => <span className="wom-cell-mono">{value}</span>,
    },
    {
      title: "Event Start Date",
      dataIndex: "eventStartDate",
      key: "eventStartDate",
      width: 150,
      render: (value: string) => formatBuddhistDateTime(value),
    },
    {
      title: "Event Class",
      dataIndex: "eventClassCode",
      key: "eventClassCode",
      width: 130,
      render: (code: string) => getEventClassName(code),
    },
    {
      title: "Event Type",
      dataIndex: "eventTypeCode",
      key: "eventTypeCode",
      width: 130,
      render: (code: string) => getEventTypeName(code),
    },
    {
      title: "Error Message",
      dataIndex: "errorMessage",
      key: "errorMessage",
      render: (value: string | null) =>
        value ? (
          <span className="wom-status-failed">{value}</span>
        ) : (
          <span className="wom-cell-muted">{MISSING_VALUE}</span>
        ),
    },
  ];

  return (
    <Table<EventHistoryEntry>
      bordered
      className="wom-table"
      columns={columns}
      dataSource={history}
      data-testid="event-history-table"
      locale={{ emptyText: "No Event History records for this event." }}
      pagination={false}
      rowKey="id"
      scroll={{ x: 900 }}
      size="small"
    />
  );
}
