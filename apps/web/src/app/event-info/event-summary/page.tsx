"use client";

import { DownloadOutlined } from "@ant-design/icons";
import { App, DatePicker, Form, Input, Select } from "antd";
import type { Dayjs } from "dayjs";
import { useCallback, useEffect, useState } from "react";

import { LegacyButton } from "@/components/common/LegacyButton";
import { LegacyPanel } from "@/components/common/LegacyPanel";
import { LegacyTable } from "@/components/common/LegacyTable";
import { EventInfoLayout } from "@/components/layout/EventInfoLayout";
import { useReferenceData } from "@/components/providers/ReferenceDataProvider";
import { DATE_PICKER_FORMAT } from "@/lib/datetime";
import { downloadMockExport } from "@/lib/download";
import { toCriteria } from "@/lib/search-criteria";
import { errorMessage, womGet } from "@/lib/wom-api";
import type { SummaryDto } from "@/lib/wom-api";
import { exportRows } from "@/services/event-info-service";
import { EMPTY_SEARCH_CRITERIA, type EventSearchCriteria } from "@/types/event-info";

interface SummaryFormValues {
  externalFileRecordNr?: string;
  aPartyId?: string;
  fromEventDate?: Dayjs | null;
  toEventDate?: Dayjs | null;
  eventSource?: string;
  eventClassCode?: string | null;
  eventTypeCode?: string | null;
}

interface SummaryRow {
  key: string;
  eventClassCode: string;
  eventClassLabel: string;
  eventTypeCode: string;
  eventTypeLabel: string;
  total: number;
}

function toRows(rows: SummaryDto[]): SummaryRow[] {
  return rows.map((row) => ({
    key: `${row.eventClassCode}-${row.eventTypeCode}`,
    eventClassCode: row.eventClassCode === null ? "" : String(row.eventClassCode),
    eventClassLabel: row.eventClassLabel ?? "",
    eventTypeCode: row.eventTypeCode === null ? "" : String(row.eventTypeCode),
    eventTypeLabel: row.eventTypeLabel ?? "",
    total: row.total,
  }));
}

export default function EventSummaryPage() {
  const { message } = App.useApp();
  const [form] = Form.useForm<SummaryFormValues>();
  const [criteria, setCriteria] = useState<EventSearchCriteria>(EMPTY_SEARCH_CRITERIA);
  const [eventSource, setEventSource] = useState("");
  const [rows, setRows] = useState<SummaryRow[]>([]);
  const [loading, setLoading] = useState(false);
  const { eventClasses, eventTypes, classLabel, typeLabel } = useReferenceData();

  const load = useCallback(async (next: EventSearchCriteria, source: string) => {
    setLoading(true);
    try {
      const data = await womGet<SummaryDto[]>("events/summary", {
        externalFileRecordNr: next.externalFileRecordNr,
        aPartyId: next.aPartyId,
        fromEventDate: next.fromEventDate,
        toEventDate: next.toEventDate,
        eventSource: source,
        eventClassCode: next.eventClassCode,
        eventTypeCode: next.eventTypeCode,
      });
      setRows(toRows(data));
    } catch (error) {
      message.error(errorMessage(error));
      setRows([]);
    } finally {
      setLoading(false);
    }
  }, [message]);

  useEffect(() => {
    void load(criteria, eventSource);
  }, [criteria, eventSource, load]);

  const handleSearch = (values: SummaryFormValues) => {
    setCriteria(toCriteria(values));
    setEventSource(values.eventSource?.trim() ?? "");
  };

  const handleReset = () => {
    form.resetFields();
    setCriteria(EMPTY_SEARCH_CRITERIA);
    setEventSource("");
  };

  const handleExport = () => {
    downloadMockExport(
      exportRows(
        "event-summary",
        ["Event Class", "Event Type", "Total"],
        rows.map((row) => [
          row.eventClassLabel || classLabel(row.eventClassCode),
          row.eventTypeLabel || typeLabel(row.eventTypeCode),
          row.total,
        ]),
      ),
    );
  };

  return (
    <EventInfoLayout breadcrumb="Event Info / Event Summary" title="Normalised Event Summary Search">
      <section className="wom-panel" data-testid="summary-search-panel">
        <div className="wom-section-header">
          <span>Normalised Event Summary Search</span>
        </div>
        <div className="wom-panel__body">
          <Form form={form} layout="vertical" onFinish={handleSearch} requiredMark={false} size="small">
            <div className="wom-search-grid">
              <Form.Item label="External File Record Nr" name="externalFileRecordNr">
                <Input allowClear />
              </Form.Item>
              <Form.Item label="A Party Id" name="aPartyId">
                <Input allowClear />
              </Form.Item>
              <Form.Item label="From Event Date" name="fromEventDate">
                <DatePicker
                  allowClear
                  format={DATE_PICKER_FORMAT}
                  placeholder="DD/MM/BBBB HH:mm:ss"
                  showTime={{ format: "HH:mm:ss" }}
                  style={{ width: "100%" }}
                />
              </Form.Item>
              <Form.Item label="To Event Date" name="toEventDate">
                <DatePicker
                  allowClear
                  format={DATE_PICKER_FORMAT}
                  placeholder="DD/MM/BBBB HH:mm:ss"
                  showTime={{ format: "HH:mm:ss" }}
                  style={{ width: "100%" }}
                />
              </Form.Item>
              <Form.Item label="Event Source" name="eventSource">
                <Input allowClear placeholder="WOM / HLR / OCS / SCG" />
              </Form.Item>
              <Form.Item label="Event Class Code" name="eventClassCode">
                <Select
                  allowClear
                  options={eventClasses.map((item) => ({ value: item.code, label: item.name }))}
                  placeholder="-- เลือก --"
                />
              </Form.Item>
              <Form.Item label="Event Type Code" name="eventTypeCode">
                <Select
                  allowClear
                  optionFilterProp="label"
                  options={eventTypes.map((item) => ({ value: String(item.value), label: item.label }))}
                  placeholder="-- เลือก --"
                  showSearch
                />
              </Form.Item>
            </div>
            <div className="wom-form-actions">
              <LegacyButton htmlType="submit" testId="summary-search-button" variant="search">
                Search
              </LegacyButton>
              <LegacyButton onClick={handleReset} testId="summary-reset-button" variant="reset">
                Reset
              </LegacyButton>
              <LegacyButton
                icon={<DownloadOutlined />}
                onClick={handleExport}
                testId="summary-export-button"
                variant="export"
              >
                export to Excel
              </LegacyButton>
            </div>
          </Form>
        </div>
      </section>

      <LegacyPanel
        meta={`${rows.length} summary rows${loading ? " · กำลังโหลด…" : ""}`}
        title="Normalised Event Summary"
      >
        <LegacyTable<SummaryRow>
          columns={[
            {
              title: "Event Class",
              dataIndex: "eventClassCode",
              key: "eventClassCode",
              sorter: (left, right) =>
                (left.eventClassLabel || classLabel(left.eventClassCode)).localeCompare(
                  right.eventClassLabel || classLabel(right.eventClassCode),
                ),
              render: (_code: string, row) => row.eventClassLabel || classLabel(row.eventClassCode),
            },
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
            {
              title: "Total",
              dataIndex: "total",
              key: "total",
              align: "right",
              sorter: (left, right) => left.total - right.total,
              render: (value: number) => value.toLocaleString("en-US"),
            },
          ]}
          dataSource={rows}
          rowKey="key"
          testId="event-summary-table"
        />
      </LegacyPanel>
    </EventInfoLayout>
  );
}
