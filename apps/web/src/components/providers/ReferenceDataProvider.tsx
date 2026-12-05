/**
 * Provider for reference dictionaries used by the grids and selects.
 *
 * The labels come from the backend (`/events/types` and the EVENT_CLASS reference
 * codes), so the UI shows the same values the data uses instead of a local copy.
 * While the request is in flight (or if it fails) the raw code is displayed.
 */

"use client";

import { createContext, useCallback, useContext, useEffect, useMemo, useState, type ReactNode } from "react";

import { womGet, type ReferenceCodeDto, type TypeOptionDto } from "@/lib/wom-api";

export const EVENT_CLASS_REFERENCE_TYPE_ID = 65;

export interface EventClassOption {
  code: string;
  name: string;
}

interface ReferenceData {
  eventClasses: EventClassOption[];
  eventTypes: TypeOptionDto[];
  classLabel: (code: string | number | null | undefined) => string;
  typeLabel: (code: string | number | null | undefined) => string;
  loading: boolean;
  error: string | null;
  refresh: () => void;
}

const EMPTY: ReferenceData = {
  eventClasses: [],
  eventTypes: [],
  classLabel: (code) => (code === null || code === undefined ? "" : String(code)),
  typeLabel: (code) => (code === null || code === undefined ? "" : String(code)),
  loading: true,
  error: null,
  refresh: () => undefined,
};

const ReferenceDataContext = createContext<ReferenceData>(EMPTY);

export function ReferenceDataProvider({ children }: { children: ReactNode }) {
  const [eventClasses, setEventClasses] = useState<EventClassOption[]>([]);
  const [eventTypes, setEventTypes] = useState<TypeOptionDto[]>([]);
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState<string | null>(null);
  const [revision, setRevision] = useState(0);

  useEffect(() => {
    let cancelled = false;
    setLoading(true);

    Promise.all([
      womGet<ReferenceCodeDto[]>(`reference-codes/by-type/${EVENT_CLASS_REFERENCE_TYPE_ID}`),
      womGet<TypeOptionDto[]>("events/types"),
    ])
      .then(([classes, types]) => {
        if (cancelled) return;
        setEventClasses(
          classes.map((item) => ({ code: String(item.referenceCode), name: item.shortName || item.fullName })),
        );
        setEventTypes(types);
        setError(null);
      })
      .catch((cause: unknown) => {
        if (cancelled) return;
        setError(cause instanceof Error ? cause.message : "โหลดข้อมูลอ้างอิงไม่สำเร็จ");
      })
      .finally(() => {
        if (!cancelled) setLoading(false);
      });

    return () => {
      cancelled = true;
    };
  }, [revision]);

  const refresh = useCallback(() => setRevision((value) => value + 1), []);

  const value = useMemo<ReferenceData>(() => {
    const classMap = new Map(eventClasses.map((item) => [item.code, item.name]));
    const typeMap = new Map(eventTypes.map((item) => [String(item.value), item.label]));
    return {
      eventClasses,
      eventTypes,
      classLabel: (code) => {
        if (code === null || code === undefined || code === "") return "";
        return classMap.get(String(code)) ?? String(code);
      },
      typeLabel: (code) => {
        if (code === null || code === undefined || code === "") return "";
        return typeMap.get(String(code)) ?? String(code);
      },
      loading,
      error,
      refresh,
    };
  }, [eventClasses, eventTypes, loading, error, refresh]);

  return <ReferenceDataContext.Provider value={value}>{children}</ReferenceDataContext.Provider>;
}

export function useReferenceData(): ReferenceData {
  return useContext(ReferenceDataContext);
}
