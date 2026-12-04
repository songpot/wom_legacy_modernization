"use client";

import type { TableProps } from "antd";

import { LegacyTable } from "@/components/common/LegacyTable";
import { formatBuddhistDateTime, MISSING_VALUE } from "@/lib/datetime";
import { getEventClassName } from "@/mocks/event-info/event-classes";
import { getEventTypeName } from "@/mocks/event-info/event-types";
import type { EventHistoryEntry } from "@/types/event-info";

type ColumnDef = NonNullable<TableProps<EventHistoryEntry>["columns"]>[number];

/** Legacy Event History grid: Id, Event Start Date, Event Class, Event Type, Error Message. */
export function EventHistoryTable({ history }: { history: EventHistoryEntry[] }) {
  const columns: ColumnDef[] = [
    {
      title: "Id",
      dataIndex: "id",
      key: "id",
      width: 60,
      sorter: (left: EventHistoryEntry, right: EventHistoryEntry) =>
        Number(left.id) - Number(right.id),
    },
    {
      title: "Event Start Date",
      dataIndex: "eventStartDate",
      key: "eventStartDate",
      width: 170,
      sorter: (left: EventHistoryEntry, right: EventHistoryEntry) =>
        Date.parse(left.eventStartDate) - Date.parse(right.eventStartDate),
      render: (value: string) => formatBuddhistDateTime(value),
    },
    {
      title: "Event Class",
      dataIndex: "eventClassCode",
      key: "eventClassCode",
      width: 110,
      render: (code: string) => getEventClassName(code),
    },
    {
      title: "Event Type",
      dataIndex: "eventTypeCode",
      key: "eventTypeCode",
      width: 220,
      render: (code: string) => getEventTypeName(code),
    },
    {
      title: "Error Message",
      dataIndex: "errorMessage",
      key: "errorMessage",
      render: (value: string | null) =>
        value ? value : <span className="wom-cell-muted">{MISSING_VALUE}</span>,
    },
  ];

  return (
    <LegacyTable
      columns={columns}
      dataSource={history}
      defaultPageSize={10}
      emptyText="ไม่พบข้อมูล Event History"
      rowKey="id"
      testId="event-history-table"
    />
  );
}
