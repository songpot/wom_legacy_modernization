"use client";

import { Select } from "antd";

const ENVIRONMENT_OPTIONS = [
  { value: "PROV", label: "PROV" },
  { value: "SIT", label: "SIT" },
  { value: "UAT", label: "UAT" },
  { value: "DEV", label: "DEV" },
];

/**
 * Mock environment selector (the legacy header shows a PROV dropdown).
 * It does not connect to any environment; the value only labels the UI.
 */
export function EnvironmentSelector() {
  return (
    <Select
      aria-label="Environment"
      className="wom-env-select"
      data-testid="environment-selector"
      defaultValue="PROV"
      options={ENVIRONMENT_OPTIONS}
      popupMatchSelectWidth={false}
      size="small"
      style={{ width: 92 }}
      variant="borderless"
    />
  );
}
