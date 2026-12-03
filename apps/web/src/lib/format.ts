const amountFormatter = new Intl.NumberFormat("en-US", {
  minimumFractionDigits: 2,
  maximumFractionDigits: 2,
});

/** Renders an absent value explicitly instead of hiding it or inventing a default. */
export function display(value: string | number | null | undefined): string {
  if (value === null || value === undefined || value === "") {
    return "—";
  }
  return String(value);
}

export function amount(value: number | null | undefined): string {
  if (value === null || value === undefined) {
    return "—";
  }
  return amountFormatter.format(value);
}

/** Backend timestamps are UTC LocalDateTime; the suffix makes that explicit. */
export function timestampUtc(value: string | null | undefined): string {
  if (!value) {
    return "—";
  }
  return `${value.replace("T", " ").slice(0, 19)} UTC`;
}

export function dateOnly(value: string | null | undefined): string {
  return value ? value.slice(0, 10) : "—";
}

export function originLabel(origin: string): string {
  switch (origin) {
    case "OBSERVED_SAMPLE":
      return "Observed sample identity";
    case "SYNTHETIC":
      return "Synthetic test data";
    default:
      return "Entered in POC";
  }
}
