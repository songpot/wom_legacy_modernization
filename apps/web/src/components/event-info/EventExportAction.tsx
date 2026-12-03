"use client";

import { DownloadOutlined } from "@ant-design/icons";
import { Button, type ButtonProps } from "antd";

interface EventExportActionProps {
  onExport: () => void;
  disabled?: boolean;
  testId?: string;
  label?: string;
  size?: ButtonProps["size"];
  type?: ButtonProps["type"];
}

/** Shared "Export to Excel" action. The download is a local mock CSV. */
export function EventExportAction({
  onExport,
  disabled = false,
  testId = "export-button",
  label = "Export to Excel",
  size = "small",
  type = "default",
}: EventExportActionProps) {
  return (
    <Button
      data-testid={testId}
      disabled={disabled}
      icon={<DownloadOutlined />}
      onClick={onExport}
      size={size}
      type={type}
    >
      {label}
    </Button>
  );
}
