"use client";

import { Input, Select, Table } from "antd";
import type { TableProps } from "antd";
import { useMemo, useState, type ReactNode } from "react";

type SortOrder = "ascend" | "descend" | null;

interface LegacyTableProps<T extends object> {
  columns: NonNullable<TableProps<T>["columns"]>;
  dataSource: T[];
  rowKey: TableProps<T>["rowKey"];
  defaultPageSize?: number;
  emptyText?: string;
  testId?: string;
  /** Extra content rendered above the grid, left of the paging controls. */
  headerExtra?: ReactNode;
  scrollY?: number;
  /** Fields the "ค้นหา" quick filter should inspect; defaults to every string/number field. */
  quickFilterKeys?: string[];
  /** Extra searchable text per row (for derived labels such as dictionary names). */
  searchableText?: (row: T) => string;
  /** Tree expansion, used by the Menu screen. */
  expandable?: TableProps<T>["expandable"];
  /** Table component overrides (e.g. the custom expand icon). */
  components?: TableProps<T>["components"];
  /** Overrides the record counter when the grid only holds parent rows. */
  totalCountOverride?: number;
}

const PAGE_SIZE_OPTIONS = [10, 25, 50, 100];

function textOf(value: unknown): string {
  if (value === null || value === undefined) return "";
  if (typeof value === "string" || typeof value === "number") return String(value);
  return "";
}

/**
 * Grid used by every legacy screen: page-size selector, record counter,
 * in-grid quick search, cyan header, alternating rows and Thai paging labels.
 * Sorting and paging are handled locally over the supplied rows.
 */
export function LegacyTable<T extends object>({
  columns,
  dataSource,
  rowKey,
  defaultPageSize = 10,
  emptyText = "ไม่พบข้อมูล",
  testId = "legacy-table",
  headerExtra,
  scrollY,
  quickFilterKeys,
  searchableText,
  expandable,
  components,
  totalCountOverride,
}: LegacyTableProps<T>) {
  const [pageSize, setPageSize] = useState(defaultPageSize);
  const [page, setPage] = useState(1);
  const [keyword, setKeyword] = useState("");
  const [sort, setSort] = useState<{ key?: string; order: SortOrder }>({ order: null });

  const filtered = useMemo(() => {
    const needle = keyword.trim().toLowerCase();
    if (!needle) return dataSource;
    return dataSource.filter((row) => {
      const record = row as Record<string, unknown>;
      const keys = quickFilterKeys ?? Object.keys(record);
      if (searchableText?.(row).toLowerCase().includes(needle)) return true;
      return keys.some((key) => textOf(record[key]).toLowerCase().includes(needle));
    });
  }, [dataSource, keyword, quickFilterKeys, searchableText]);

  const sorted = useMemo(() => {
    if (!sort.key || !sort.order) return filtered;
    const column = columns.find((item) => "key" in item && item.key === sort.key);
    const sorter = column && "sorter" in column ? column.sorter : undefined;
    const direction = sort.order === "ascend" ? 1 : -1;
    const copy = [...filtered];

    if (typeof sorter === "function") {
      copy.sort((left, right) => direction * (sorter as (a: T, b: T) => number)(left, right));
      return copy;
    }

    const field = column && "dataIndex" in column ? column.dataIndex : undefined;
    if (!field || typeof field !== "string") return copy;
    copy.sort((left, right) => {
      const a = textOf((left as Record<string, unknown>)[field]);
      const b = textOf((right as Record<string, unknown>)[field]);
      const numeric = Number(a) - Number(b);
      const result = !Number.isNaN(numeric) && a !== "" && b !== "" ? numeric : a.localeCompare(b, "th");
      return direction * result;
    });
    return copy;
  }, [columns, filtered, sort]);

  const total = totalCountOverride ?? sorted.length;
  const pageCount = Math.max(1, Math.ceil(total / pageSize));
  const currentPage = Math.min(page, pageCount);
  const start = (currentPage - 1) * pageSize;
  const rows = sorted.slice(start, start + pageSize);
  const firstRecord = total === 0 ? 0 : start + 1;
  const lastRecord = start + rows.length;

  const controlledColumns = columns.map((column) => {
    if (!("key" in column) || !column.key) return column;
    return {
      ...column,
      sortOrder: sort.key === column.key ? sort.order : null,
    };
  });

  const pageNumbers = useMemo(() => {
    const numbers: number[] = [];
    const windowSize = 5;
    let first = Math.max(1, currentPage - 2);
    const last = Math.min(pageCount, first + windowSize - 1);
    first = Math.max(1, last - windowSize + 1);
    for (let value = first; value <= last; value += 1) numbers.push(value);
    return numbers;
  }, [currentPage, pageCount]);

  return (
    <>
      <div className="wom-grid-toolbar">
        <div className="wom-grid-toolbar__left">
          <span>แสดงข้อมูล</span>
          <Select
            aria-label="Page size"
            onChange={(value: number) => {
              setPageSize(value);
              setPage(1);
            }}
            options={PAGE_SIZE_OPTIONS.map((size) => ({ value: size, label: String(size) }))}
            size="small"
            style={{ width: 68 }}
            value={pageSize}
          />
          <span>ต่อหน้า จากทั้งหมด {total.toLocaleString("en-US")} รายการ</span>
          {headerExtra}
        </div>
        <div className="wom-grid-toolbar__right wom-quick-search">
          <span className="wom-grid-toolbar__label">ค้นหา:</span>
          <Input
            aria-label="Quick search"
            onChange={(event) => {
              setKeyword(event.target.value);
              setPage(1);
            }}
            size="small"
            value={keyword}
          />
        </div>
      </div>

      <Table<T>
        bordered
        className="wom-grid"
        columns={controlledColumns}
        dataSource={rows}
        {...(expandable ? { expandable } : {})}
        {...(components ? { components } : {})}
        data-testid={testId}
        locale={{ emptyText }}
        onChange={(_pagination, _filters, sorter) => {
          const active = Array.isArray(sorter) ? sorter[0] : sorter;
          setSort({
            key: active?.columnKey ? String(active.columnKey) : active?.field ? String(active.field) : undefined,
            order: (active?.order as SortOrder) ?? null,
          });
          setPage(1);
        }}
        pagination={false}
        rowClassName={(_record, index) => (index % 2 === 1 ? "wom-row-alt" : "")}
        rowKey={rowKey}
        scroll={{ x: "max-content", ...(scrollY ? { y: scrollY } : {}) }}
        size="small"
      />

      <div className="wom-grid-pager">
        <span className="wom-grid-pager__total" data-testid="grid-total-text">
          แสดงข้อมูล {firstRecord} ถึง {lastRecord} จากทั้งหมด {total.toLocaleString("en-US")} รายการ
        </span>
        <span className="wom-grid-pager__controls">
          <button
            className="wom-grid-pager__link"
            disabled={currentPage <= 1}
            onClick={() => setPage(1)}
            type="button"
          >
            หน้าแรก
          </button>
          <button
            className="wom-grid-pager__link"
            disabled={currentPage <= 1}
            onClick={() => setPage(currentPage - 1)}
            type="button"
          >
            ก่อนหน้า
          </button>
          {pageNumbers.map((number) => (
            <button
              aria-current={number === currentPage ? "page" : undefined}
              className={`wom-grid-pager__page${number === currentPage ? " is-active" : ""}`}
              key={number}
              onClick={() => setPage(number)}
              type="button"
            >
              {number}
            </button>
          ))}
          <button
            className="wom-grid-pager__link"
            disabled={currentPage >= pageCount}
            onClick={() => setPage(currentPage + 1)}
            type="button"
          >
            ถัดไป
          </button>
          <button
            className="wom-grid-pager__link"
            disabled={currentPage >= pageCount}
            onClick={() => setPage(pageCount)}
            type="button"
          >
            หน้าสุดท้าย
          </button>
        </span>
      </div>
    </>
  );
}
