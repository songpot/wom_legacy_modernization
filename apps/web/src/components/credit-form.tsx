"use client";

import { Alert, Button, Card, DatePicker, Form, Input, InputNumber, Space } from "antd";
import dayjs, { type Dayjs } from "dayjs";
import type { CreditInput, CreditRecord } from "@/lib/types";

interface FormValues {
  primaryIdentity: string;
  customerName?: string;
  creditLimitType?: string;
  autoLimit?: number | null;
  fixLimit?: number | null;
  tempLimit?: number | null;
  effectiveStart?: Dayjs | null;
  effectiveEnd?: Dayjs | null;
}

interface Props {
  initial?: CreditRecord;
  submitting: boolean;
  submitLabel: string;
  onSubmit: (input: CreditInput) => Promise<void>;
  onCancel: () => void;
}

export default function CreditForm({ initial, submitting, submitLabel, onSubmit, onCancel }: Props) {
  const [form] = Form.useForm<FormValues>();

  async function finish(values: FormValues) {
    const optionalText = (value?: string) => (value === undefined || value === "" ? null : value);
    await onSubmit({
      primaryIdentity: values.primaryIdentity,
      customerName: optionalText(values.customerName),
      creditLimitType: optionalText(values.creditLimitType),
      autoLimit: values.autoLimit ?? null,
      fixLimit: values.fixLimit ?? null,
      tempLimit: values.tempLimit ?? null,
      effectiveStart: values.effectiveStart ? values.effectiveStart.format("YYYY-MM-DD") : null,
      effectiveEnd: values.effectiveEnd ? values.effectiveEnd.format("YYYY-MM-DD") : null,
    });
  }

  return (
    <Card>
      <Alert
        type="info"
        showIcon
        style={{ marginBottom: 20 }}
        message="Business rules are not enforced in this POC"
        description={
          "Credit type codes, amount signs, limit priority and effective-period ordering are unconfirmed " +
          "(CLR-002, CLR-003, CLR-064). Values are stored exactly as entered; only column length and " +
          "2-decimal precision are validated."
        }
      />
      <Form<FormValues>
        form={form}
        layout="vertical"
        onFinish={finish}
        initialValues={{
          primaryIdentity: initial?.primaryIdentity,
          customerName: initial?.customerName ?? undefined,
          creditLimitType: initial?.creditLimitType ?? undefined,
          autoLimit: initial?.autoLimit ?? undefined,
          fixLimit: initial?.fixLimit ?? undefined,
          tempLimit: initial?.tempLimit ?? undefined,
          effectiveStart: initial?.effectiveStart ? dayjs(initial.effectiveStart) : undefined,
          effectiveEnd: initial?.effectiveEnd ? dayjs(initial.effectiveEnd) : undefined,
        }}
      >
        <Form.Item
          label="Primary identity"
          name="primaryIdentity"
          rules={[
            { required: true, message: "Primary identity is required" },
            { max: 50, message: "Maximum 50 characters" },
          ]}
        >
          <Input data-testid="credit-identity" maxLength={50} />
        </Form.Item>

        <Form.Item label="Customer name" name="customerName" rules={[{ max: 255 }]}>
          <Input data-testid="credit-name" maxLength={255} />
        </Form.Item>

        <Form.Item
          label="Credit limit type (raw value)"
          name="creditLimitType"
          rules={[{ max: 50 }]}
          extra="Stored verbatim. AUTO / FIX / TEMP and numeric legacy codes are not mapped or validated."
        >
          <Input data-testid="credit-type" maxLength={50} placeholder="e.g. AUTO or legacy code" />
        </Form.Item>

        <Space size="large" wrap>
          <Form.Item label="Auto limit" name="autoLimit">
            <InputNumber data-testid="credit-auto-limit" precision={2} style={{ width: 200 }} />
          </Form.Item>
          <Form.Item label="Fix limit" name="fixLimit">
            <InputNumber precision={2} style={{ width: 200 }} />
          </Form.Item>
          <Form.Item label="Temp limit" name="tempLimit">
            <InputNumber precision={2} style={{ width: 200 }} />
          </Form.Item>
        </Space>

        <Space size="large" wrap>
          <Form.Item label="Effective start" name="effectiveStart">
            <DatePicker allowClear />
          </Form.Item>
          <Form.Item label="Effective end" name="effectiveEnd">
            <DatePicker allowClear />
          </Form.Item>
        </Space>

        <Space>
          <Button type="primary" htmlType="submit" loading={submitting} data-testid="credit-save">
            {submitLabel}
          </Button>
          <Button onClick={onCancel}>Cancel</Button>
        </Space>
      </Form>
    </Card>
  );
}
