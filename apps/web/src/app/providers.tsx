"use client";

import { App as AntdApp, ConfigProvider } from "antd";
import thTH from "antd/locale/th_TH";
import { useEffect, type ReactNode } from "react";

import { ReferenceDataProvider } from "@/components/providers/ReferenceDataProvider";

/** Ant Design provider: Thai locale, legacy-inspired blue theme. */
export function AppProviders({ children }: { children: ReactNode }) {
  // Exposes a hydration marker so UI automation never clicks server-rendered HTML
  // before React has attached its event handlers.
  useEffect(() => {
    document.documentElement.setAttribute("data-hydrated", "true");
  }, []);

  return (
    <ConfigProvider
      locale={thTH}
      theme={{
        token: {
          colorPrimary: "#0f5aa8",
          colorInfo: "#0f5aa8",
          colorText: "#16283b",
          borderRadius: 4,
          fontSize: 13,
          fontFamily:
            "'Segoe UI', 'Sarabun', 'Noto Sans Thai', 'Leelawadee UI', system-ui, sans-serif",
        },
        components: {
          Table: {
            headerBg: "#e4ecf7",
            headerColor: "#0b3a6f",
            borderColor: "#cdd9e8",
            rowHoverBg: "#eaf2fc",
          },
        },
      }}
    >
      <AntdApp>
        <ReferenceDataProvider>{children}</ReferenceDataProvider>
      </AntdApp>
    </ConfigProvider>
  );
}
