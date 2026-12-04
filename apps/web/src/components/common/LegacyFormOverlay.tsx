"use client";

import type { ReactNode } from "react";

interface LegacyFormOverlayProps {
  /** Cyan bar title, e.g. "Reference Type". */
  title: string;
  onClose: () => void;
  /** Footer buttons, in legacy order. */
  actions: ReactNode;
  children: ReactNode;
  testId?: string;
  /** Panel width in px (legacy panels are wide and top-aligned). */
  width?: number;
  /** The nested role form in the legacy screens has no cyan bar. */
  hideHeader?: boolean;
}

/**
 * Legacy add/edit form panel: a wide white panel with a cyan bar over a dark
 * backdrop. The legacy screenshots show these forms as panels rather than
 * centred modals, so the layout is reproduced that way.
 */
export function LegacyFormOverlay({
  title,
  onClose,
  actions,
  children,
  testId,
  width = 1100,
  hideHeader,
}: LegacyFormOverlayProps) {
  return (
    <div className="wom-overlay" data-testid={testId}>
      <div className="wom-overlay__panel" style={{ maxWidth: width }}>
        {hideHeader ? null : (
          <div className="wom-section-header">
            <span>{title}</span>
            <button aria-label="Close" className="wom-overlay__close" onClick={onClose} type="button">
              ×
            </button>
          </div>
        )}
        <div className="wom-overlay__body">{children}</div>
        <div className="wom-overlay__actions">{actions}</div>
      </div>
    </div>
  );
}

interface LegacyFieldProps {
  label: string;
  htmlFor?: string;
  required?: boolean;
  children: ReactNode;
}

/** Label/value row of the legacy add/edit forms (label left, control right). */
export function LegacyField({ label, htmlFor, required, children }: LegacyFieldProps) {
  return (
    <div className="wom-form-field">
      <label className="wom-form-field__label" htmlFor={htmlFor}>
        {label}
        {required ? <span className="wom-form-field__required">*</span> : null}
      </label>
      <div className="wom-form-field__control">{children}</div>
    </div>
  );
}
