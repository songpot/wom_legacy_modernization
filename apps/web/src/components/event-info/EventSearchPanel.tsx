"use client";

import { Button, DatePicker, Form, Input, Select, Space } from "antd";
import type { Dayjs } from "dayjs";
import { useEffect } from "react";

import { DATE_PICKER_FORMAT, isoToPickerValue, pickerValueToIso } from "@/lib/datetime";
import { EVENT_CLASSES } from "@/mocks/event-info/event-classes";
import { EVENT_TYPES } from "@/mocks/event-info/event-types";
import type { EventSearchCriteria } from "@/types/event-info";

interface EventSearchPanelProps {
  criteria: EventSearchCriteria;
  onSearch: (criteria: EventSearchCriteria) => void;
  onReset: () => void;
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
 * Event Search panel: the eight legacy search fields with Search / Reset.
 * Labels and field order follow the reference screenshot.
 */
export function EventSearchPanel({ criteria, onSearch, onReset }: EventSearchPanelProps) {
  const [form] = Form.useForm<EventSearchFormValues>();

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
        <Form
          form={form}
          layout="vertical"
          onFinish={handleFinish}
          requiredMark={false}
          size="small"
        >
          <div className="wom-search-grid">
            <Form.Item label="Normalised Event Id" name="normalisedEventId">
              <Input allowClear placeholder="Exact or partial id" />
            </Form.Item>

            <Form.Item label="Parent Normalised Event Id" name="parentNormalisedEventId">
              <Input allowClear placeholder="Exact or partial id" />
            </Form.Item>

            <Form.Item label="External File Record Nr" name="externalFileRecordNr">
              <Input allowClear placeholder="Exact or partial number" />
            </Form.Item>

            <Form.Item label="A Party Id" name="aPartyId">
              <Input allowClear placeholder="Exact or partial party id" />
            </Form.Item>

            <Form.Item label="From Event Date" name="fromEventDate">
              <DatePicker
                allowClear
                format={DATE_PICKER_FORMAT}
                placeholder="DD/MM/BBBB HH:mm"
                showTime={{ format: "HH:mm" }}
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
                placeholder="DD/MM/BBBB HH:mm"
                showTime={{ format: "HH:mm" }}
                style={{ width: "100%" }}
              />
            </Form.Item>

            <Form.Item label="Event Class Code" name="eventClassCode">
              <Select
                allowClear
                options={EVENT_CLASSES.map((item) => ({
                  value: item.code,
                  label: `${item.code} — ${item.name}`,
                }))}
                placeholder="All event classes"
              />
            </Form.Item>

            <Form.Item label="Event Type Code" name="eventTypeCode">
              <Select
                allowClear
                options={EVENT_TYPES.map((item) => ({
                  value: item.code,
                  label: `${item.code} — ${item.name}`,
                }))}
                placeholder="All event types"
              />
            </Form.Item>
          </div>

          <div className="wom-form-actions">
            <Space>
              <Button data-testid="reset-button" htmlType="reset" onClick={handleReset}>
                Reset
              </Button>
              <Button data-testid="search-button" htmlType="submit" type="primary">
                Search
              </Button>
            </Space>
          </div>
        </Form>
      </div>
    </section>
  );
}
