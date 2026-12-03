"use client";

import { LockOutlined, UserOutlined } from "@ant-design/icons";
import { Alert, Button, Card, Form, Input, Typography } from "antd";
import { useRouter } from "next/navigation";
import { useState } from "react";
import { apiFetch, ApiError } from "@/lib/api";

interface LoginValues {
  username: string;
  password: string;
}

export default function LoginPage() {
  const router = useRouter();
  const [submitting, setSubmitting] = useState(false);
  const [error, setError] = useState<string | null>(null);

  async function onFinish(values: LoginValues) {
    setSubmitting(true);
    setError(null);
    try {
      await apiFetch("/api/auth/login", {
        method: "POST",
        body: JSON.stringify(values),
      });
      router.replace("/credits");
    } catch (caught) {
      setError(
        caught instanceof ApiError
          ? caught.message
          : "Login failed. Check that the POC API is running.",
      );
    } finally {
      setSubmitting(false);
    }
  }

  return (
    <div className="login-wrapper">
      <Card className="login-card">
        <Typography.Title level={3} style={{ marginTop: 0 }}>
          WOM Credit Management POC
        </Typography.Title>
        <Typography.Paragraph type="secondary">
          POC-only mock sign-in. This is not a production identity provider.
        </Typography.Paragraph>

        {error ? (
          <Alert type="error" showIcon message={error} style={{ marginBottom: 16 }} data-testid="login-error" />
        ) : null}

        <Form<LoginValues> layout="vertical" onFinish={onFinish} requiredMark={false}>
          <Form.Item
            label="Username"
            name="username"
            rules={[{ required: true, message: "Username is required" }]}
          >
            <Input
              prefix={<UserOutlined />}
              autoComplete="username"
              data-testid="login-username"
              placeholder="operator"
            />
          </Form.Item>
          <Form.Item
            label="Password"
            name="password"
            rules={[{ required: true, message: "Password is required" }]}
          >
            <Input.Password
              prefix={<LockOutlined />}
              autoComplete="current-password"
              data-testid="login-password"
            />
          </Form.Item>
          <Button
            type="primary"
            htmlType="submit"
            block
            loading={submitting}
            data-testid="login-submit"
          >
            Sign in
          </Button>
        </Form>

        <Typography.Paragraph type="secondary" style={{ marginTop: 16, marginBottom: 0, fontSize: 12 }}>
          POC accounts are created by the seed process (operator / Viewer#2026 style defaults).
          Refer to the deployment guide for the configured credentials.
        </Typography.Paragraph>
      </Card>
    </div>
  );
}
