"use client";

import { DownloadOutlined } from "@ant-design/icons";
import { App, DatePicker, Form, Select } from "antd";
import dayjs, { type Dayjs } from "dayjs";
import { useCallback, useEffect, useState } from "react";

import { LegacyButton } from "@/components/common/LegacyButton";
import { LegacyPanel } from "@/components/common/LegacyPanel";
import { LegacyTable } from "@/components/common/LegacyTable";
import { EventInfoLayout } from "@/components/layout/EventInfoLayout";
import { useReferenceData } from "@/components/providers/ReferenceDataProvider";
import { DATE_PICKER_FORMAT, pickerValueToIso } from "@/lib/datetime";
import { downloadMockExport } from "@/lib/download";
import { toCriteria } from "@/lib/search-criteria";
import { errorMessage, womGet } from "@/lib/wom-api";
import type { DashboardDto } from "@/lib/wom-api";
import { exportRows } from "@/services/event-info-service";
import { EMPTY_SEARCH_CRITERIA, type EventSearchCriteria } from "@/types/event-info";

interface DashboardFormValues {
  fromEventDate?: Dayjs | null;
  toEventDate?: Dayjs | null;
  eventClassCode?: string | null;
  system?: string | null;
}

interface DashboardTypeRow {
  key: string;
  eventTypeCode: string;
  eventTypeLabel: string;
  queue: number;
  process: number;
  success: number;
  error: number;
}

const SYSTEMS = ["WOM", "HLR", "OCS", "SCG", "UDM", "IMS", "PCF"];

export default function EventDashboardPage() {
  const { message } = App.useApp();
  const [form] = Form.useForm<DashboardFormValues>();
  const [criteria, setCriteria] = useState<EventSearchCriteria>(EMPTY_SEARCH_CRITERIA);
  const [system, setSystem] = useState<string | null>(null);
  const [autoRefresh, setAutoRefresh] = useState(false);
  const [tick, setTick] = useState(0);
  const [rows, setRows] = useState<DashboardTypeRow[]>([]);
  const [loading, setLoading] = useState(false);
  const { eventClasses, typeLabel } = useReferenceData();

  useEffect(() => {
    if (!autoRefresh) return;
    const timer = window.setInterval(() => setTick((value) => value + 1), 10_000);
    return () => window.clearInterval(timer);
  }, [autoRefresh]);

  const load = useCallback(async (next: EventSearchCriteria, selectedSystem: string | null) => {
    setLoading(true);
    try {
      const data = await womGet<DashboardDto[]>("events/dashboard", {
        fromEventDate: next.fromEventDate,
        toEventDate: next.toEventDate,
        eventClassCode: next.eventClassCode,
        system: selectedSystem,
      });
      setRows(
        data.map((row) => ({
          key: String(row.eventTypeCode ?? ""),
          eventTypeCode: row.eventTypeCode === null ? "" : String(row.eventTypeCode),
          eventTypeLabel: row.eventTypeLabel ?? "",
          queue: row.queue,
          process: row.process,
          success: row.success,
          error: row.error,
        })),
      );
    } catch (error) {
      message.error(errorMessage(error));
      setRows([]);
    } finally {
      setLoading(false);
    }
  }, [message]);

  useEffect(() => {
    void load(criteria, system);
  }, [criteria, system, tick, load]);

  const now = dayjs();

  const applyRange = (from: Dayjs) => {
    form.setFieldsValue({ fromEventDate: from, toEventDate: now });
    setCriteria({
      ...criteria,
      fromEventDate: pickerValueToIso(from),
      toEventDate: pickerValueToIso(now),
    });
  };

  const handleSearch = (values: DashboardFormValues) => {
    setCriteria(toCriteria(values));
    setSystem(values.system ?? null);
  };

  const handleReset = () => {
    form.resetFields();
    setCriteria(EMPTY_SEARCH_CRITERIA);
    setSystem(null);
  };

  const handleExport = () => {
    downloadMockExport(
      exportRows(
        "event-dashboard",
        ["Event Type", "Queue", "Process", "Success", "Error"],
        rows.map((row) => [
          row.eventTypeLabel || typeLabel(row.eventTypeCode),
          row.queue,
          row.process,
          row.success,
          row.error,
        ]),
      ),
    );
  };

  const total = rows.reduce(
    (sum, row) => sum + row.queue + row.process + row.success + row.error,
    0,
  );

  return (
    <EventInfoLayout breadcrumb="Event Info / Event Dashboard" title="Event Dashboard Search">
      <section className="wom-panel" data-testid="dashboard-search-panel">
        <div className="wom-section-header">
          <span>Event Dashboard Search</span>
        </div>
        <div className="wom-panel__body">
          <Form form={form} layout="vertical" onFinish={handleSearch} requiredMark={false} size="small">
            <div className="wom-search-grid">
              <Form.Item label="From Event Date" name="fromEventDate">
                <DatePicker
                  allowClear
                  format={DATE_PICKER_FORMAT}
                  showTime={{ format: "HH:mm:ss" }}
                  style={{ width: "100%" }}
                />
              </Form.Item>
              <Form.Item label="To Event Date" name="toEventDate">
                <DatePicker
                  allowClear
                  format={DATE_PICKER_FORMAT}
                  showTime={{ format: "HH:mm:ss" }}
                  style={{ width: "100%" }}
                />
              </Form.Item>
              <Form.Item label="Event Class Code" name="eventClassCode">
                <Select
                  allowClear
                  options={eventClasses.map((item) => ({ value: item.code, label: item.name }))}
                  placeholder="-- เลือก --"
                />
              </Form.Item>
              <Form.Item label="System" name="system">
                <Select
                  allowClear
                  options={SYSTEMS.map((value) => ({ value, label: value }))}
                  placeholder="-- เลือก --"
                />
              </Form.Item>
            </div>
            <div className="wom-form-actions">
              <LegacyButton htmlType="submit" testId="dashboard-search-button" variant="dashboard">
                Search
              </LegacyButton>
              <LegacyButton
                onClick={() => applyRange(now.subtract(3, "hour"))}
                testId="last-3-hours-button"
                variant="hours"
              >
                Last 3 Hours
              </LegacyButton>
              <LegacyButton
                onClick={() => applyRange(now.subtract(1, "day").startOf("day"))}
                testId="previous-day-button"
                variant="day"
              >
                Previous Day
              </LegacyButton>
              <LegacyButton
                onClick={() => applyRange(now.subtract(1, "week"))}
                testId="last-week-button"
                variant="week"
              >
                Last Week
              </LegacyButton>
              <LegacyButton onClick={handleReset} testId="dashboard-reset-button" variant="prev">
                Reset
              </LegacyButton>
              <LegacyButton
                onClick={() => setAutoRefresh((value) => !value)}
                testId="auto-refresh-button"
                variant="refresh"
              >
                {autoRefresh ? "Stop Refresh" : "Auto Refresh"}
              </LegacyButton>
              <LegacyButton
                icon={<DownloadOutlined />}
                onClick={handleExport}
                testId="dashboard-export-button"
                variant="export"
              >
                export to Excel
              </LegacyButton>
            </div>
          </Form>
        </div>
      </section>

      <LegacyPanel
        meta={`${rows.length} event types · ${total.toLocaleString("en-US")} events${
          loading ? " · กำลังโหลด…" : ""
        }`}
        title="Event Dashboard"
      >
        <LegacyTable<DashboardTypeRow>
          columns={[
            {
              title: "Event Type",
              dataIndex: "eventTypeCode",
              key: "eventTypeCode",
              sorter: (left, right) =>
                (left.eventTypeLabel || typeLabel(left.eventTypeCode)).localeCompare(
                  right.eventTypeLabel || typeLabel(right.eventTypeCode),
                ),
              render: (_code: string, row) => row.eventTypeLabel || typeLabel(row.eventTypeCode),
            },
            { title: "Queue", dataIndex: "queue", key: "queue", align: "right", sorter: (a, b) => a.queue - b.queue },
            { title: "Process", dataIndex: "process", key: "process", align: "right", sorter: (a, b) => a.process - b.process },
            {
              title: "Success",
              dataIndex: "success",
              key: "success",
              align: "right",
              sorter: (a, b) => a.success - b.success,
              render: (value: number) => value.toLocaleString("en-US"),
            },
            {
              title: "Error",
              dataIndex: "error",
              key: "error",
              align: "right",
              sorter: (a, b) => a.error - b.error,
              render: (value: number) => value.toLocaleString("en-US"),
            },
          ]}
          dataSource={rows}
          rowKey="key"
          testId="event-dashboard-table"
        />
      </LegacyPanel>
    </EventInfoLayout>
  );
}
