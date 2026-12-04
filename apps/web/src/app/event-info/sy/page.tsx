"use client";

import { App, Input } from "antd";
import { useState } from "react";

import { LegacyButton } from "@/components/common/LegacyButton";
import { EventInfoLayout } from "@/components/layout/EventInfoLayout";
import { MOCK_EVENTS } from "@/mocks/event-info/events";

/** SY Info: legacy screen with one A Party Id field and the FIX SY action. */
export default function SyPage() {
  const { message } = App.useApp();
  const [partyId, setPartyId] = useState("");
  const [lastChecked, setLastChecked] = useState<string | null>(null);

  const matches = partyId.trim()
    ? MOCK_EVENTS.filter((event) => event.aPartyId.includes(partyId.trim())).length
    : null;

  const handleFix = () => {
    if (!partyId.trim()) {
      message.warning("กรุณาระบุ A Party Id");
      return;
    }
    setLastChecked(partyId.trim());
    message.info("Mock action only — no SY system is connected (see OQ-05).");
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
          {lastChecked ? (
            <p className="wom-lot-summary" data-testid="sy-mock-result">
              Mock check for A Party Id {lastChecked}
              {matches === null ? "" : ` — ${matches} synthetic event(s) reference this party.`} No SY
              service is connected.
            </p>
          ) : null}
        </div>
      </section>
    </EventInfoLayout>
  );
}
