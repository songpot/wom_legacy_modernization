"use client";

import { Select, Tooltip } from "antd";

const ENVIRONMENT_OPTIONS = [
  { value: "PROV", label: "PROV" },
  { value: "SIT", label: "SIT" },
  { value: "UAT", label: "UAT" },
  { value: "DEV", label: "DEV" },
];

/**
 * Mock environment selector (the legacy screen shows a PROV selector).
 * It does not connect to any environment; the value only labels the UI.
 */
export function EnvironmentSelector() {
  return (
    <Tooltip title="Mock selector — not connected to any environment">
      <Select
        aria-label="Environment"
        className="environment-selector"
        data-testid="environment-selector"
        defaultValue="PROV"
        options={ENVIRONMENT_OPTIONS}
        popupMatchSelectWidth={false}
        size="small"
        style={{ width: 96 }}
      />
    </Tooltip>
  );
}
