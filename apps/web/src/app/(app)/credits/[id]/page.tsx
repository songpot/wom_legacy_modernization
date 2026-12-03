"use client";

import { ArrowLeftOutlined, HistoryOutlined } from "@ant-design/icons";
import { Alert, App, Button, Card, Descriptions, Popconfirm, Space, Spin, Tag } from "antd";
import { useParams, useRouter } from "next/navigation";
import { useEffect, useState } from "react";
import { useSession } from "@/components/session";
import { apiFetch, ApiError } from "@/lib/api";
import { amount, dateOnly, display, originLabel, timestampUtc } from "@/lib/format";
import type { CreditRecord } from "@/lib/types";

export default function CreditDetailPage() {
  const params = useParams<{ id: string }>();
  const router = useRouter();
  const { message } = App.useApp();
  const user = useSession();
  const canWrite = user?.role === "OPERATOR";

  const [record, setRecord] = useState<CreditRecord | null>(null);
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState<string | null>(null);

  useEffect(() => {
    apiFetch<CreditRecord>(`/api/credits/${params.id}`)
      .then(setRecord)
      .catch((caught: unknown) =>
        setError(caught instanceof ApiError ? caught.message : "Could not load the credit record"),
      )
      .finally(() => setLoading(false));
  }, [params.id]);

  async function deactivate() {
    if (!record) {
      return;
    }
    try {
      const updated = await apiFetch<CreditRecord>(`/api/credits/${record.id}/deactivate`, { method: "POST" });
      setRecord(updated);
      message.success("Credit record deactivated");
    } catch (caught) {
      message.error(caught instanceof ApiError ? caught.message : "Deactivation failed");
    }
  }

  if (loading) {
    return <Spin size="large" />;
  }

  if (error || !record) {
    return <Alert type="error" showIcon message={error ?? "Credit record was not found"} />;
  }

  return (
    <Space direction="vertical" size="large" style={{ width: "100%" }} data-testid="credit-detail">
      <div className="page-header">
        <Space>
          <Button icon={<ArrowLeftOutlined />} onClick={() => router.push("/credits")}>
            Back
          </Button>
          <h1 className="page-title">Credit record #{record.id}</h1>
          <Tag color={record.status === "ACTIVE" ? "green" : "default"} data-testid="credit-status">
            {record.status}
          </Tag>
        </Space>
        <Space>
          <Button icon={<HistoryOutlined />} onClick={() => router.push(`/credits/${record.id}/audit`)}>
            Audit history
          </Button>
          {canWrite ? (
            <Button onClick={() => router.push(`/credits/${record.id}/edit`)} data-testid="credit-edit-button">
              Edit
            </Button>
          ) : null}
          {canWrite && record.status === "ACTIVE" ? (
            <Popconfirm
              title="Deactivate this credit record?"
              description="The record is retained and marked INACTIVE; no hard delete is performed."
              onConfirm={() => void deactivate()}
            >
              <Button danger data-testid="credit-deactivate-button">
                Deactivate
              </Button>
            </Popconfirm>
          ) : null}
        </Space>
      </div>

      <Alert
        type="warning"
        showIcon
        message="Unconfirmed values are displayed as stored"
        description={
          "A dash (—) means the value is absent from the POC data, not zero and not a default. " +
          "Credit type codes are not translated because the mapping is unconfirmed (CLR-003)."
        }
      />

      <Card title="Attributes">
        <Descriptions column={{ xs: 1, sm: 2, lg: 3 }} bordered size="small">
          <Descriptions.Item label="Primary identity">{display(record.primaryIdentity)}</Descriptions.Item>
          <Descriptions.Item label="Customer name">{display(record.customerName)}</Descriptions.Item>
          <Descriptions.Item label="Credit limit type (raw)">{display(record.creditLimitType)}</Descriptions.Item>
          <Descriptions.Item label="Auto limit">{amount(record.autoLimit)}</Descriptions.Item>
          <Descriptions.Item label="Fix limit">{amount(record.fixLimit)}</Descriptions.Item>
          <Descriptions.Item label="Temp limit">{amount(record.tempLimit)}</Descriptions.Item>
          <Descriptions.Item label="Effective start">{dateOnly(record.effectiveStart)}</Descriptions.Item>
          <Descriptions.Item label="Effective end">{dateOnly(record.effectiveEnd)}</Descriptions.Item>
          <Descriptions.Item label="Data origin">{originLabel(record.dataOrigin)}</Descriptions.Item>
          <Descriptions.Item label="Version">{record.version}</Descriptions.Item>
          <Descriptions.Item label="Created by">{display(record.createdBy)}</Descriptions.Item>
          <Descriptions.Item label="Created at">{timestampUtc(record.createdAt)}</Descriptions.Item>
          <Descriptions.Item label="Updated by">{display(record.updatedBy)}</Descriptions.Item>
          <Descriptions.Item label="Updated at">{timestampUtc(record.updatedAt)}</Descriptions.Item>
        </Descriptions>
      </Card>
    </Space>
  );
}
