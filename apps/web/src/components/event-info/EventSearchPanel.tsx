"use client";

import { DatePicker, Form, Input, Select } from "antd";
import type { Dayjs } from "dayjs";
import { useEffect } from "react";

import { LegacyButton } from "@/components/common/LegacyButton";
import { useReferenceData } from "@/components/providers/ReferenceDataProvider";
import { DATE_PICKER_FORMAT, isoToPickerValue, pickerValueToIso } from "@/lib/datetime";
import type { EventSearchCriteria } from "@/types/event-info";

interface EventSearchPanelProps {
  criteria: EventSearchCriteria;
  onSearch: (criteria: EventSearchCriteria) => void;
  onReset: () => void;
  onExport: () => void;
  exportDisabled: boolean;
}

interface EventSearchFormValues {
  normalisedEventId?: string;
  parentNormalisedEventId?: string;
  externalFileRecordNr?: string;
  aPartyId?: string;
  fromEventDate?: Dayjs | null;
  toEventDate?: Dayjs | null;
  eventClassCode?: string | null;
  eventTypeCode?: string | null;
}

function toFormValues(criteria: EventSearchCriteria): EventSearchFormValues {
  return {
    normalisedEventId: criteria.normalisedEventId || undefined,
    parentNormalisedEventId: criteria.parentNormalisedEventId || undefined,
    externalFileRecordNr: criteria.externalFileRecordNr || undefined,
    aPartyId: criteria.aPartyId || undefined,
    fromEventDate: isoToPickerValue(criteria.fromEventDate),
    toEventDate: isoToPickerValue(criteria.toEventDate),
    eventClassCode: criteria.eventClassCode,
    eventTypeCode: criteria.eventTypeCode,
  };
}

/**
 * Event Search panel: the eight legacy fields plus the legacy action row
 * (Search, Reset, export to Excel). Lot navigation is no longer part of the
 * search panel — the screen keeps the legacy "Lot 1" results bar only.
 */
export function EventSearchPanel({
  criteria,
  onSearch,
  onReset,
  onExport,
  exportDisabled,
}: EventSearchPanelProps) {
  const [form] = Form.useForm<EventSearchFormValues>();
  const { eventClasses, eventTypes } = useReferenceData();

  useEffect(() => {
    form.setFieldsValue(toFormValues(criteria));
  }, [criteria, form]);

  const handleFinish = (values: EventSearchFormValues) => {
    onSearch({
      normalisedEventId: values.normalisedEventId?.trim() ?? "",
      parentNormalisedEventId: values.parentNormalisedEventId?.trim() ?? "",
      externalFileRecordNr: values.externalFileRecordNr?.trim() ?? "",
      aPartyId: values.aPartyId?.trim() ?? "",
      fromEventDate: pickerValueToIso(values.fromEventDate),
      toEventDate: pickerValueToIso(values.toEventDate),
      eventClassCode: values.eventClassCode ?? null,
      eventTypeCode: values.eventTypeCode ?? null,
    });
  };

  const handleReset = () => {
    form.resetFields();
    form.setFieldsValue(toFormValues(criteria));
    onReset();
  };

  return (
    <section aria-label="Event Search" className="wom-panel" data-testid="event-search-panel">
      <div className="wom-section-header">
        <span>Event Search</span>
      </div>
      <div className="wom-panel__body">
        <Form form={form} layout="vertical" onFinish={handleFinish} requiredMark={false} size="small">
          <div className="wom-search-grid">
            <Form.Item label="Normalised Event Id" name="normalisedEventId">
              <Input allowClear />
            </Form.Item>

            <Form.Item label="Parent Normalised Event Id" name="parentNormalisedEventId">
              <Input allowClear />
            </Form.Item>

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
                onChange={() => {
                  void form.validateFields(["toEventDate"]);
                }}
              />
            </Form.Item>

            <Form.Item
              dependencies={["fromEventDate"]}
              label="To Event Date"
              name="toEventDate"
              rules={[
                ({ getFieldValue }) => ({
                  validator(_rule, value: Dayjs | null) {
                    const from = getFieldValue("fromEventDate") as Dayjs | null;
                    if (from && value && value.isBefore(from)) {
                      return Promise.reject(
                        new Error("To Event Date must be on or after From Event Date"),
                      );
                    }
                    return Promise.resolve();
                  },
                }),
              ]}
            >
              <DatePicker
                allowClear
                format={DATE_PICKER_FORMAT}
                placeholder="DD/MM/BBBB HH:mm:ss"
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

            <Form.Item label="Event Type Code" name="eventTypeCode">
              <Select
                allowClear
                options={eventTypes.map((item) => ({ value: String(item.value), label: item.label }))}
                placeholder="-- เลือก --"
                showSearch
                optionFilterProp="label"
              />
            </Form.Item>
          </div>

          <div className="wom-form-actions">
            <LegacyButton htmlType="submit" testId="search-button" variant="search">
              Search
            </LegacyButton>
            <LegacyButton onClick={handleReset} testId="reset-button" variant="reset">
              Reset
            </LegacyButton>
            <LegacyButton
              disabled={exportDisabled}
              onClick={onExport}
              testId="export-results-button"
              variant="export"
            >
              export to Excel
            </LegacyButton>
          </div>
        </Form>
      </div>
    </section>
  );
}
