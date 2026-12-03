"use client";

import { Tag, Typography } from "antd";
import Link from "next/link";

import { EnvironmentSelector } from "./EnvironmentSelector";
import { EventInfoMenu } from "./EventInfoMenu";

/** Blue legacy-style application header with the main navigation. */
export function MainNavigation() {
  return (
    <header className="wom-header" data-testid="main-header">
      <div className="wom-header__brand">
        <Link aria-label="WOM home" className="wom-header__brand-link" href="/event-info/event">
          <span className="wom-header__brand-mark">WOM</span>
          <span className="wom-header__brand-text">
            <Typography.Text className="wom-header__brand-title">
              Event Info
            </Typography.Text>
            <span className="wom-header__brand-subtitle">Legacy Modernization · UI Mockup</span>
          </span>
        </Link>
      </div>

      <nav aria-label="Main navigation" className="wom-header__nav">
        <EventInfoMenu />
      </nav>

      <div className="wom-header__tools">
        <EnvironmentSelector />
        <span className="wom-header__user">
          <Tag className="wom-header__mock-tag" variant="filled">
            MOCK
          </Tag>
          operator
        </span>
      </div>
    </header>
  );
}
