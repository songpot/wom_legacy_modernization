"use client";

import { Layout } from "antd";
import type { ReactNode } from "react";

import { MainNavigation } from "./MainNavigation";

interface EventInfoLayoutProps {
  /** Screen title rendered in the blue section header. */
  title: string;
  /** Breadcrumb text, e.g. "Event Info / Event". */
  breadcrumb: string;
  children: ReactNode;
}

/** Blue header + white working area shell shared by every screen. */
export function EventInfoLayout({ title, breadcrumb, children }: EventInfoLayoutProps) {
  return (
    <Layout className="wom-shell">
      <MainNavigation />
      <Layout.Content className="wom-content">
        <div className="wom-content__inner">
          <div className="wom-breadcrumb" data-testid="breadcrumb">
            {breadcrumb}
          </div>
          <h1 className="wom-page-title" data-testid="page-title">
            {title}
          </h1>
          {children}
          <footer className="wom-footer">
            POC environment · data served by the WOM backend (imported POC dataset), not
            production.
          </footer>
        </div>
      </Layout.Content>
    </Layout>
  );
}
