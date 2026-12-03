"use client";

import { App, Alert, Space } from "antd";
import { useRouter } from "next/navigation";
import { useState } from "react";
import CreditForm from "@/components/credit-form";
import { apiFetch, ApiError } from "@/lib/api";
import type { CreditInput, CreditRecord } from "@/lib/types";

export default function NewCreditPage() {
  const router = useRouter();
  const { message } = App.useApp();
  const [submitting, setSubmitting] = useState(false);
  const [error, setError] = useState<string | null>(null);

  async function submit(input: CreditInput) {
    setSubmitting(true);
    setError(null);
    try {
      const created = await apiFetch<CreditRecord>("/api/credits", {
        method: "POST",
        body: JSON.stringify(input),
      });
      message.success("Credit record created");
      router.push(`/credits/${created.id}`);
    } catch (caught) {
      setError(caught instanceof ApiError ? caught.message : "Create failed");
    } finally {
      setSubmitting(false);
    }
  }

  return (
    <Space direction="vertical" size="large" style={{ width: "100%" }}>
      <div className="page-header">
        <h1 className="page-title">Create credit record</h1>
      </div>
      {error ? <Alert type="error" showIcon message={error} /> : null}
      <CreditForm
        submitting={submitting}
        submitLabel="Create"
        onSubmit={submit}
        onCancel={() => router.push("/credits")}
      />
    </Space>
  );
}
