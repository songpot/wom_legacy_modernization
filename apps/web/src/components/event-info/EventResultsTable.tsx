"use client";

import { Button, Table } from "antd";
import type { TableProps } from "antd";

import { formatBuddhistDateTime, MISSING_VALUE } from "@/lib/datetime";
import { getEventClassName } from "@/mocks/event-info/event-classes";
import { getEventTypeName } from "@/mocks/event-info/event-types";
import { PAGE_SIZE_OPTIONS } from "@/services/event-info-service";
import type {
  EventRecord,
  EventSortField,
  EventSortOrder,
} from "@/types/event-info";

export interface EventTableChange {
  page: number;
  pageSize: number;
  sortField: EventSortField | null;
  sortOrder: EventSortOrder | null;
}

interface EventResultsTableProps {
  rows: EventRecord[];
  /** Rows available in the current lot (pagination is scoped to the lot). */
  lotRowCount: number;
  page: number;
  pageSize: number;
  sortField: EventSortField | null;
  sortOrder: EventSortOrder | null;
  onTableChange: (change: EventTableChange) => void;
  onEdit: (event: EventRecord) => void;
}

type ColumnDef = NonNullable<TableProps<EventRecord>["columns"]>[number];

/** Compact legacy-style results grid with sorting, paging and a row Edit action. */
export function EventResultsTable({
  rows,
  lotRowCount,
  page,
  pageSize,
  sortField,
  sortOrder,
  onTableChange,
  onEdit,
}: EventResultsTableProps) {
  const columns: ColumnDef[] = [
    {
      title: "External File Record Nr",
      dataIndex: "externalFileRecordNr",
      key: "externalFileRecordNr",
      width: 165,
      sorter: true,
      sortOrder: sortField === "externalFileRecordNr" ? sortOrder : null,
      render: (value: string) => <span className="wom-cell-mono">{value}</span>,
    },
    {
      title: "A Party Id",
      dataIndex: "aPartyId",
      key: "aPartyId",
      width: 130,
      sorter: true,
      sortOrder: sortField === "aPartyId" ? sortOrder : null,
      render: (value: string) => <span className="wom-cell-mono">{value}</span>,
    },
    {
      title: "B Party Id",
      dataIndex: "bPartyId",
      key: "bPartyId",
      width: 130,
      sorter: true,
      sortOrder: sortField === "bPartyId" ? sortOrder : null,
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
      width: 130,
      sorter: true,
      sortOrder: sortField === "cPartyId" ? sortOrder : null,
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
      width: 145,
      sorter: true,
      sortOrder: sortField === "eventStartDate" ? sortOrder : null,
      render: (value: string) => (
        <span className="wom-cell-numeric">{formatBuddhistDateTime(value)}</span>
      ),
    },
    {
      title: "Event Class",
      dataIndex: "eventClassCode",
      key: "eventClassCode",
      width: 125,
      sorter: true,
      sortOrder: sortField === "eventClassCode" ? sortOrder : null,
      render: (code: string) => (
        <span title={`Event Class Code: ${code}`}>{getEventClassName(code)}</span>
      ),
    },
    {
      title: "Event Type",
      dataIndex: "eventTypeCode",
      key: "eventTypeCode",
      width: 125,
      sorter: true,
      sortOrder: sortField === "eventTypeCode" ? sortOrder : null,
      render: (code: string) => (
        <span title={`Event Type Code: ${code}`}>{getEventTypeName(code)}</span>
      ),
    },
    {
      title: "Charge",
      dataIndex: "charge",
      key: "charge",
      width: 105,
      align: "right",
      sorter: true,
      sortOrder: sortField === "charge" ? sortOrder : null,
      render: (value: number | null) =>
        value === null ? (
          <span className="wom-cell-muted">{MISSING_VALUE}</span>
        ) : (
          <span className="wom-cell-numeric">{value.toFixed(2)}</span>
        ),
    },
    {
      title: "Edit",
      key: "edit",
      width: 80,
      fixed: "right",
      render: (_value: unknown, record: EventRecord) => (
        <Button
          aria-label={`Edit event ${record.normalisedEventId}`}
          data-testid={`edit-event-${record.normalisedEventId}`}
          onClick={() => onEdit(record)}
          size="small"
          type="link"
        >
          Edit
        </Button>
      ),
    },
  ];

  const handleChange: TableProps<EventRecord>["onChange"] = (
    pagination,
    _filters,
    sorter,
  ) => {
    const activeSorter = Array.isArray(sorter) ? sorter[0] : sorter;
    const nextField = (activeSorter?.field as EventSortField | undefined) ?? null;
    const nextOrder = activeSorter?.order ?? null;

    onTableChange({
      page: pagination.current ?? 1,
      pageSize: pagination.pageSize ?? pageSize,
      sortField: nextField,
      sortOrder: nextOrder,
    });
  };

  return (
    <Table<EventRecord>
      bordered
      className="wom-table"
      columns={columns}
      dataSource={rows}
      data-testid="event-results-table"
      locale={{ emptyText: "No events match the search criteria." }}
      onChange={handleChange}
      pagination={{
        current: page,
        pageSize,
        total: lotRowCount,
        showSizeChanger: true,
        pageSizeOptions: PAGE_SIZE_OPTIONS.map((size) => String(size)),
        showTotal: (totalInLot, range) =>
          `${range[0]}–${range[1]} of ${totalInLot} in lot`,
        size: "small",
      }}
      rowClassName={(_record, index) => (index % 2 === 1 ? "wom-row-alt" : "")}
      rowKey="normalisedEventId"
      scroll={{ x: 1130 }}
      size="small"
    />
  );
}
