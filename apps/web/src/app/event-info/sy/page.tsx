"use client";

import { App, Input } from "antd";
import { useState } from "react";

import { LegacyButton } from "@/components/common/LegacyButton";
import { EventInfoLayout } from "@/components/layout/EventInfoLayout";
import { formatBuddhistDateTime } from "@/lib/datetime";
import { errorMessage, womGet, WomApiError } from "@/lib/wom-api";
import type { EventDetailDto } from "@/lib/wom-api";

/** SY Info: legacy screen with one A Party Id field and the FIX SY action. */
export default function SyPage() {
  const { message } = App.useApp();
  const [partyId, setPartyId] = useState("");
  const [result, setResult] = useState<EventDetailDto | null>(null);
  const [lookup, setLookup] = useState<string | null>(null);
  const [loading, setLoading] = useState(false);
  const [notFound, setNotFound] = useState(false);

  const handleFix = async () => {
    const value = partyId.trim();
    if (!value) {
      message.warning("กรุณาระบุ A Party Id");
      return;
    }
    setLoading(true);
    setNotFound(false);
    try {
      const detail = await womGet<EventDetailDto>("events/sy-info", { aPartyId: value });
      setResult(detail);
      setLookup(value);
    } catch (error) {
      setResult(null);
      setLookup(value);
      if (error instanceof WomApiError && error.status === 404) {
        setNotFound(true);
      } else {
        message.error(errorMessage(error));
      }
    } finally {
      setLoading(false);
    }
  };

  return (
    <EventInfoLayout breadcrumb="Event Info / SY" title="SY Info">
      <section className="wom-panel" data-testid="sy-panel">
        <div className="wom-section-header">
          <span>SY Info</span>
        </div>
        <div className="wom-panel__body">
          <div className="wom-form-row">
            <div className="wom-simple-field">
              <div className="wom-simple-field__label">A Party Id</div>
              <Input
                allowClear
                data-testid="sy-party-id"
                onChange={(event) => setPartyId(event.target.value)}
                size="small"
                value={partyId}
              />
            </div>
          </div>
          <div className="wom-form-actions">
            <LegacyButton onClick={handleFix} testId="fix-sy-button" variant="grep">
              FIX SY
            </LegacyButton>
          </div>
          {lookup ? (
            <p className="wom-lot-summary" data-testid="sy-result">
              {loading
                ? `กำลังค้นหาข้อมูล A Party Id ${lookup}…`
                : notFound
                  ? `ไม่พบข้อมูล SY สำหรับ A Party Id ${lookup}`
                  : result
                    ? `A Party Id ${lookup} — Event ${result.normalisedEventId}, ${formatBuddhistDateTime(
                        result.eventStartDate,
                      )}, ${result.eventClass ?? ""}, ${result.errorMessage ?? "ไม่มีข้อความ error"}`
                    : ""}
            </p>
          ) : null}
          <p className="wom-lot-summary">
            FIX SY remains a placeholder — no SY system is connected in this phase.
          </p>
        </div>
      </section>
    </EventInfoLayout>
  );
}
