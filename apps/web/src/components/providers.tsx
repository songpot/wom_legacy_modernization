"use client";

import { App, ConfigProvider } from "antd";
import type { ReactNode } from "react";

export default function Providers({ children }: { children: ReactNode }) {
  return (
    <ConfigProvider
      theme={{
        token: {
          colorPrimary: "#1d4ed8",
          borderRadius: 6,
          fontSize: 14,
        },
      }}
    >
      <App>{children}</App>
    </ConfigProvider>
  );
}
