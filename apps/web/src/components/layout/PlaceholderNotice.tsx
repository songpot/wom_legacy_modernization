"use client";

import { Alert, Tag } from "antd";

interface PlaceholderNoticeProps {
  title: string;
  note: string;
}

/** Clearly marked placeholder for a legacy menu entry that is out of scope. */
export function PlaceholderNotice({ title, note }: PlaceholderNoticeProps) {
  return (
    <section className="wom-panel" data-testid="placeholder-screen">
      <div className="wom-section-header">
        <span>{title}</span>
        <Tag color="gold" style={{ margin: 0 }}>
          PLACEHOLDER
        </Tag>
      </div>
      <div className="wom-panel__body">
        <Alert
          description="No business behaviour has been implemented for this screen in the UI mockup phase."
          showIcon
          title={note}
          type="warning"
        />
      </div>
    </section>
  );
}
