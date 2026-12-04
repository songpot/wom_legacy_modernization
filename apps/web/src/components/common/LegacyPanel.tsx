"use client";

import type { ReactNode } from "react";

interface LegacyPanelProps {
  title: string;
  /** Right-hand meta text inside the cyan bar. */
  meta?: ReactNode;
  children: ReactNode;
  testId?: string;
  className?: string;
}

/** White panel with the legacy cyan section bar. */
export function LegacyPanel({ title, meta, children, testId, className }: LegacyPanelProps) {
  return (
    <section className={`wom-panel${className ? ` ${className}` : ""}`} data-testid={testId}>
      <div className="wom-section-header">
        <span>{title}</span>
        {meta ? <span className="wom-section-header__meta">{meta}</span> : null}
      </div>
      <div className="wom-panel__body">{children}</div>
    </section>
  );
}
