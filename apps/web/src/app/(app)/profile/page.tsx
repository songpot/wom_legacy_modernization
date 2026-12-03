"use client";

import { LogoutOutlined } from "@ant-design/icons";
import { Alert, Button, Card, Descriptions, Space, Tag } from "antd";
import { useRouter } from "next/navigation";
import { useState } from "react";
import { useSession } from "@/components/session";
import { apiFetch } from "@/lib/api";

export default function ProfilePage() {
  const user = useSession();
  const router = useRouter();
  const [busy, setBusy] = useState(false);

  async function logout() {
    setBusy(true);
    try {
      await apiFetch<void>("/api/auth/logout", { method: "POST" });
    } finally {
      router.replace("/login");
      router.refresh();
    }
  }

  return (
    <Space direction="vertical" size="large" style={{ width: "100%" }}>
      <h1 className="page-title">My profile</h1>

      <Alert
        type="info"
        showIcon
        message="POC mock identity"
        description="This session is issued by the POC's local mock identity provider. It is not a production account."
      />

      <Card>
        <Descriptions column={1} bordered size="small">
          <Descriptions.Item label="Username">{user?.username ?? "—"}</Descriptions.Item>
          <Descriptions.Item label="Display name">{user?.displayName ?? "—"}</Descriptions.Item>
          <Descriptions.Item label="Role">
            <Tag color={user?.role === "OPERATOR" ? "blue" : "default"}>{user?.role ?? "—"}</Tag>
          </Descriptions.Item>
        </Descriptions>

        <Space style={{ marginTop: 16 }}>
          <Button
            danger
            icon={<LogoutOutlined />}
            loading={busy}
            onClick={() => void logout()}
            data-testid="logout-button"
          >
            Logout
          </Button>
        </Space>
      </Card>
    </Space>
  );
}
