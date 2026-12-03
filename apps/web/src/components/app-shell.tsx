"use client";

import {
  CreditCardOutlined,
  LogoutOutlined,
  UserOutlined,
} from "@ant-design/icons";
import { App, Avatar, Button, Dropdown, Layout, Menu, Space, Spin, Tag, Typography } from "antd";
import { usePathname, useRouter } from "next/navigation";
import { useEffect, useState, type ReactNode } from "react";
import { apiFetch, ApiError } from "@/lib/api";
import type { User } from "@/lib/types";
import { SessionProvider } from "@/components/session";

const { Header, Sider, Content } = Layout;

export default function AppShell({ children }: { children: ReactNode }) {
  const router = useRouter();
  const pathname = usePathname();
  const { message } = App.useApp();
  const [user, setUser] = useState<User | null>(null);
  const [loading, setLoading] = useState(true);

  useEffect(() => {
    let active = true;
    apiFetch<User>("/api/me")
      .then((data) => {
        if (active) {
          setUser(data);
        }
      })
      .catch((error: unknown) => {
        if (active) {
          const unauthorized = error instanceof ApiError && error.status === 401;
          router.replace(unauthorized ? "/login" : "/login?error=session");
        }
      })
      .finally(() => {
        if (active) {
          setLoading(false);
        }
      });
    return () => {
      active = false;
    };
  }, [router]);

  async function logout() {
    try {
      await apiFetch<void>("/api/auth/logout", { method: "POST" });
    } catch {
      message.warning("Session could not be closed on the server; the local cookie was cleared.");
    }
    router.replace("/login");
  }

  if (loading) {
    return (
      <div style={{ minHeight: "100vh", display: "grid", placeItems: "center" }}>
        <Spin size="large" tip="Loading session..." />
      </div>
    );
  }

  if (!user) {
    return null;
  }

  return (
    <SessionProvider value={user}>
      <Layout style={{ minHeight: "100vh" }}>
        <Sider breakpoint="lg" collapsedWidth={0} width={220} theme="dark">
          <div style={{ color: "#fff", padding: "18px 20px", fontWeight: 600, letterSpacing: 0.3 }}>
            WOM Credit POC
          </div>
          <Menu
            theme="dark"
            mode="inline"
            selectedKeys={[pathname.startsWith("/credits") ? "/credits" : pathname]}
            items={[
              { key: "/credits", icon: <CreditCardOutlined />, label: "Credit records" },
              { key: "/profile", icon: <UserOutlined />, label: "My profile" },
            ]}
            onClick={({ key }) => router.push(key)}
          />
        </Sider>
        <Layout>
          <Header
            style={{
              background: "#fff",
              borderBottom: "1px solid #e5e7eb",
              display: "flex",
              alignItems: "center",
              justifyContent: "space-between",
              paddingInline: 24,
            }}
          >
            <Typography.Text type="secondary">Credit Management — isolated POC</Typography.Text>
            <Dropdown
              menu={{
                items: [
                  { key: "profile", icon: <UserOutlined />, label: "Profile", onClick: () => router.push("/profile") },
                  { type: "divider" },
                  { key: "logout", icon: <LogoutOutlined />, label: "Logout", onClick: logout },
                ],
              }}
            >
              <Button type="text" data-testid="user-menu">
                <Space>
                  <Avatar size="small" icon={<UserOutlined />} />
                  <span>{user.displayName}</span>
                  <Tag color={user.role === "OPERATOR" ? "blue" : "default"}>{user.role}</Tag>
                </Space>
              </Button>
            </Dropdown>
          </Header>
          <Content style={{ padding: 24, maxWidth: 1400, width: "100%", margin: "0 auto" }}>
            {children}
          </Content>
        </Layout>
      </Layout>
    </SessionProvider>
  );
}
