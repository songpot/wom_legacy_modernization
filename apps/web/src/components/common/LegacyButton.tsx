"use client";

import { Button } from "antd";
import type { ButtonProps } from "antd";
import type { MouseEventHandler, ReactNode } from "react";

export type LegacyButtonVariant =
  | "search"
  | "reset"
  | "export"
  | "prev"
  | "next"
  | "save"
  | "step"
  | "cancel"
  | "grep"
  | "close"
  | "danger"
  | "dashboard"
  | "hours"
  | "day"
  | "week"
  | "refresh";

interface LegacyButtonProps {
  children: ReactNode;
  variant?: LegacyButtonVariant;
  onClick?: MouseEventHandler<HTMLElement>;
  disabled?: boolean;
  htmlType?: ButtonProps["htmlType"];
  testId?: string;
  icon?: ReactNode;
  title?: string;
  ariaLabel?: string;
}

/** Buttons keep the legacy colour language (green search, orange reset, blue export, cyan paging). */
export function LegacyButton({
  children,
  variant = "search",
  onClick,
  disabled,
  htmlType = "button",
  testId,
  icon,
  title,
  ariaLabel,
}: LegacyButtonProps) {
  return (
    <Button
      aria-label={ariaLabel}
      className={`wom-btn wom-btn--${variant}`}
      data-testid={testId}
      disabled={disabled}
      htmlType={htmlType}
      icon={icon}
      onClick={onClick}
      size="small"
      title={title}
    >
      {children}
    </Button>
  );
}
