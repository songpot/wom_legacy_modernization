"use client";

import { DownloadOutlined } from "@ant-design/icons";
import { DatePicker, Form, Input, Select } from "antd";
import type { Dayjs } from "dayjs";
import { useMemo, useState } from "react";

import { LegacyButton } from "@/components/common/LegacyButton";
import { LegacyPanel } from "@/components/common/LegacyPanel";
import { LegacyTable } from "@/components/common/LegacyTable";
import { EventInfoLayout } from "@/components/layout/EventInfoLayout";
import { DATE_PICKER_FORMAT, isoToPickerValue } from "@/lib/datetime";
import { downloadMockExport } from "@/lib/download";
import { toCriteria } from "@/lib/search-criteria";
import { EVENT_CLASSES, getEventClassName } from "@/mocks/event-info/event-classes";
import { EVENT_TYPES, getEventTypeName } from "@/mocks/event-info/event-types";
import { aggregateSummary, type SummaryRow } from "@/services/event-analytics-service";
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

export default function EventSummaryPage() {
  const [form] = Form.useForm<SummaryFormValues>();
  const [criteria, setCriteria] = useState<EventSearchCriteria>(EMPTY_SEARCH_CRITERIA);
  const [eventSource, setEventSource] = useState("");

  const rows = useMemo(() => aggregateSummary(criteria, eventSource), [criteria, eventSource]);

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
          getEventClassName(row.eventClassCode),
          getEventTypeName(row.eventTypeCode),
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
                  options={EVENT_CLASSES.map((item) => ({ value: item.code, label: item.name }))}
                  placeholder="-- เลือก --"
                />
              </Form.Item>
              <Form.Item label="Event Type Code" name="eventTypeCode">
                <Select
                  allowClear
                  optionFilterProp="label"
                  options={EVENT_TYPES.map((item) => ({ value: item.code, label: item.name }))}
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

      <LegacyPanel meta={`${rows.length} summary rows`} title="Normalised Event Summary">
        <LegacyTable<SummaryRow>
          columns={[
            {
              title: "Event Class",
              dataIndex: "eventClassCode",
              key: "eventClassCode",
              sorter: (left, right) =>
                getEventClassName(left.eventClassCode).localeCompare(
                  getEventClassName(right.eventClassCode),
                ),
              render: (code: string) => getEventClassName(code),
            },
            {
              title: "Event Type",
              dataIndex: "eventTypeCode",
              key: "eventTypeCode",
              sorter: (left, right) =>
                getEventTypeName(left.eventTypeCode).localeCompare(
                  getEventTypeName(right.eventTypeCode),
                ),
              render: (code: string) => getEventTypeName(code),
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
