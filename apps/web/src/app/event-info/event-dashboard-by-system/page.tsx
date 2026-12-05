"use client";

import { DownloadOutlined } from "@ant-design/icons";
import { App, DatePicker, Form } from "antd";
import dayjs, { type Dayjs } from "dayjs";
import { useCallback, useEffect, useState } from "react";

import { LegacyButton } from "@/components/common/LegacyButton";
import { LegacyPanel } from "@/components/common/LegacyPanel";
import { LegacyTable } from "@/components/common/LegacyTable";
import { EventInfoLayout } from "@/components/layout/EventInfoLayout";
import { DATE_PICKER_FORMAT, pickerValueToIso } from "@/lib/datetime";
import { downloadMockExport } from "@/lib/download";
import { toCriteria } from "@/lib/search-criteria";
import { errorMessage, womGet } from "@/lib/wom-api";
import type { SystemDashboardDto } from "@/lib/wom-api";
import { exportRows } from "@/services/event-info-service";
import { EMPTY_SEARCH_CRITERIA, type EventSearchCriteria } from "@/types/event-info";

interface BySystemFormValues {
  fromEventDate?: Dayjs | null;
  toEventDate?: Dayjs | null;
}

interface DashboardSystemRow {
  key: string;
  system: string;
  queue: number;
  process: number;
  success: number;
  error: number;
}

export default function EventDashboardBySystemPage() {
  const { message } = App.useApp();
  const [form] = Form.useForm<BySystemFormValues>();
  const [criteria, setCriteria] = useState<EventSearchCriteria>(EMPTY_SEARCH_CRITERIA);
  const [rows, setRows] = useState<DashboardSystemRow[]>([]);
  const [loading, setLoading] = useState(false);

  const load = useCallback(async (next: EventSearchCriteria) => {
    setLoading(true);
    try {
      const data = await womGet<SystemDashboardDto[]>("events/dashboard-by-system", {
        fromEventDate: next.fromEventDate,
        toEventDate: next.toEventDate,
      });
      setRows(
        data.map((row) => ({
          key: row.system,
          system: row.system,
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
    void load(criteria);
  }, [criteria, load]);

  const to = dayjs();

  const applyRange = (from: Dayjs) => {
    form.setFieldsValue({ fromEventDate: from, toEventDate: to });
    setCriteria({
      ...criteria,
      fromEventDate: pickerValueToIso(from),
      toEventDate: pickerValueToIso(to),
    });
  };

  const handleSearch = (values: BySystemFormValues) => {
    setCriteria(toCriteria(values));
  };

  const handleExport = () => {
    downloadMockExport(
      exportRows(
        "event-dashboard-by-system",
        ["System", "Queue", "Process", "Success", "Error"],
        rows.map((row) => [row.system, row.queue, row.process, row.success, row.error]),
      ),
    );
  };

  const total = rows.reduce(
    (sum, row) => sum + row.queue + row.process + row.success + row.error,
    0,
  );

  return (
    <EventInfoLayout
      breadcrumb="Event Info / Event Dashboard By System"
      title="Event Dashboard By System Search"
    >
      <section className="wom-panel" data-testid="by-system-search-panel">
        <div className="wom-section-header">
          <span>Event Dashboard By System Search</span>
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
            </div>
            <div className="wom-form-actions">
              <LegacyButton htmlType="submit" testId="by-system-search-button" variant="dashboard">
                Search
              </LegacyButton>
              <LegacyButton
                onClick={() => applyRange(to.subtract(3, "hour"))}
                testId="by-system-last-3-hours"
                variant="hours"
              >
                Last 3 Hours
              </LegacyButton>
              <LegacyButton
                onClick={() => applyRange(to.subtract(1, "day").startOf("day"))}
                testId="by-system-previous-day"
                variant="day"
              >
                Previous Day
              </LegacyButton>
              <LegacyButton
                onClick={() => applyRange(to.subtract(1, "week"))}
                testId="by-system-last-week"
                variant="week"
              >
                Last Week
              </LegacyButton>
              <LegacyButton
                onClick={() => {
                  form.resetFields();
                  setCriteria(EMPTY_SEARCH_CRITERIA);
                }}
                testId="by-system-reset-button"
                variant="prev"
              >
                Reset
              </LegacyButton>
              <LegacyButton
                icon={<DownloadOutlined />}
                onClick={handleExport}
                testId="by-system-export-button"
                variant="export"
              >
                export to Excel
              </LegacyButton>
            </div>
          </Form>
        </div>
      </section>

      <LegacyPanel
        meta={`${rows.length} systems · ${total.toLocaleString("en-US")} events${
          loading ? " · กำลังโหลด…" : ""
        }`}
        title="Event Dashboard By System"
      >
        <LegacyTable<DashboardSystemRow>
          columns={[
            { title: "System", dataIndex: "system", key: "system", sorter: (a, b) => a.system.localeCompare(b.system) },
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
          testId="by-system-table"
        />
      </LegacyPanel>
    </EventInfoLayout>
  );
}
