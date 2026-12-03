"use client";

import { ArrowLeftOutlined } from "@ant-design/icons";
import { Alert, Button, Card, Space, Table, Tag } from "antd";
import { useParams, useRouter } from "next/navigation";
import { useEffect, useState } from "react";
import { apiFetch, ApiError } from "@/lib/api";
import { display, timestampUtc } from "@/lib/format";
import type { AuditEntry } from "@/lib/types";

function JsonBlock({ value }: { value: Record<string, unknown> | null }) {
  if (!value) {
    return <span className="muted">No values (create event)</span>;
  }
  return <pre className="audit-values">{JSON.stringify(value, null, 2)}</pre>;
}

export default function AuditHistoryPage() {
  const params = useParams<{ id: string }>();
  const router = useRouter();
  const [entries, setEntries] = useState<AuditEntry[]>([]);
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState<string | null>(null);

  useEffect(() => {
    apiFetch<AuditEntry[]>(`/api/credits/${params.id}/audit`)
      .then(setEntries)
      .catch((caught: unknown) =>
        setError(caught instanceof ApiError ? caught.message : "Could not load the audit history"),
      )
      .finally(() => setLoading(false));
  }, [params.id]);

  return (
    <Space direction="vertical" size="large" style={{ width: "100%" }} data-testid="audit-page">
      <div className="page-header">
        <Space>
          <Button icon={<ArrowLeftOutlined />} onClick={() => router.push(`/credits/${params.id}`)}>
            Back to record
          </Button>
          <h1 className="page-title">Audit history — credit #{params.id}</h1>
        </Space>
      </div>

      <Alert
        type="info"
        showIcon
        message="Append-only audit trail"
        description="Entries are written in the same transaction as the business change. No API or SQL path rewrites or deletes them."
      />

      {error ? <Alert type="error" showIcon message={error} /> : null}

      <Card>
        <Table<AuditEntry>
          rowKey="auditId"
          loading={loading}
          data-testid="audit-table"
          dataSource={entries}
          pagination={false}
          locale={{ emptyText: "No audit entries recorded for this record" }}
          expandable={{
            expandedRowRender: (entry) => (
              <Space direction="vertical" style={{ width: "100%" }}>
                <div>
                  <strong>Before</strong>
                  <JsonBlock value={entry.beforeValues} />
                </div>
                <div>
                  <strong>After</strong>
                  <JsonBlock value={entry.afterValues} />
                </div>
              </Space>
            ),
          }}
          columns={[
            { title: "Audit ID", dataIndex: "auditId", width: 100 },
            {
              title: "Action",
              dataIndex: "action",
              width: 130,
              render: (value: string) => (
                <Tag color={value === "CREATE" ? "green" : value === "DEACTIVATE" ? "red" : "blue"}>{value}</Tag>
              ),
            },
            {
              title: "Actor",
              key: "actor",
              render: (_, entry) => (
                <span>
                  {entry.actorName} <span className="muted">({entry.actorId})</span>
                </span>
              ),
            },
            { title: "Timestamp", dataIndex: "timestamp", render: (value: string) => timestampUtc(value) },
            { title: "Correlation ID", dataIndex: "correlationId", render: (value: string | null) => display(value) },
          ]}
        />
      </Card>
    </Space>
  );
}
