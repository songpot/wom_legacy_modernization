"use client";

import Link from "next/link";

import { EnvironmentSelector } from "./EnvironmentSelector";
import { EventInfoMenu } from "./EventInfoMenu";

/** Legacy blue header: WOM mark, top-level menus and the PROV selector. */
export function MainNavigation() {
  return (
    <header className="wom-header" data-testid="main-header">
      <div className="wom-header__brand">
        <Link aria-label="WOM home" className="wom-header__brand-link" href="/event-info/event">
          <span className="wom-header__brand-mark">WOM</span>
        </Link>
      </div>

      <nav aria-label="Main navigation" className="wom-header__nav">
        <EventInfoMenu />
      </nav>

      <div className="wom-header__tools">
        <EnvironmentSelector />
        <Link className="wom-logout" data-testid="logout-button" href="/login">
          Logout
        </Link>
      </div>
    </header>
  );
}
