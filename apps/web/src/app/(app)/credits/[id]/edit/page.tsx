"use client";

import { Alert, App, Space, Spin } from "antd";
import { useParams, useRouter } from "next/navigation";
import { useEffect, useState } from "react";
import CreditForm from "@/components/credit-form";
import { apiFetch, ApiError } from "@/lib/api";
import type { CreditInput, CreditRecord } from "@/lib/types";

export default function EditCreditPage() {
  const params = useParams<{ id: string }>();
  const router = useRouter();
  const { message } = App.useApp();
  const [record, setRecord] = useState<CreditRecord | null>(null);
  const [error, setError] = useState<string | null>(null);
  const [submitting, setSubmitting] = useState(false);
  const [loading, setLoading] = useState(true);

  useEffect(() => {
    apiFetch<CreditRecord>(`/api/credits/${params.id}`)
      .then(setRecord)
      .catch((caught: unknown) =>
        setError(caught instanceof ApiError ? caught.message : "Could not load the credit record"),
      )
      .finally(() => setLoading(false));
  }, [params.id]);

  async function submit(input: CreditInput) {
    if (!record) {
      return;
    }
    setSubmitting(true);
    setError(null);
    try {
      await apiFetch<CreditRecord>(`/api/credits/${record.id}`, {
        method: "PUT",
        headers: { "If-Match": String(record.version) },
        body: JSON.stringify({ ...input, version: record.version }),
      });
      message.success("Credit record updated");
      router.push(`/credits/${record.id}`);
    } catch (caught) {
      setError(caught instanceof ApiError ? caught.message : "Update failed");
      if (caught instanceof ApiError && caught.status === 409) {
        router.refresh();
      }
    } finally {
      setSubmitting(false);
    }
  }

  if (loading) {
    return <Spin size="large" />;
  }

  return (
    <Space direction="vertical" size="large" style={{ width: "100%" }}>
      <div className="page-header">
        <h1 className="page-title">Edit credit record #{params.id}</h1>
      </div>
      {error ? <Alert type="error" showIcon message={error} /> : null}
      {record ? (
        <CreditForm
          initial={record}
          submitting={submitting}
          submitLabel="Save changes"
          onSubmit={submit}
          onCancel={() => router.push(`/credits/${record.id}`)}
        />
      ) : null}
    </Space>
  );
}
