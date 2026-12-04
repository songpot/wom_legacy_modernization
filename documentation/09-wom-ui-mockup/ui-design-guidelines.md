# UI Design Guidelines — Event Info Mockup

## Direction

*Modern Enterprise Operational System* that keeps the legacy identity from
`legacy/ui/*.png`: blue header, cyan section bars, white working area and compact cyan
tables. Modernisation is limited to typography, spacing, alignment and control consistency.
Desktop-first (1600×1000 design target); the search grid falls back to 2 columns below
1180px and 1 column below 720px.

Deliberately absent: marketing cards, charts, decorative gradients beyond the header and
login background, large whitespace, animation, dark mode.

## Tokens (from the screenshots)

| Token | Value | Use |
| --- | --- | --- |
| Header gradient | `#1a72c9 → #1257a8` | Top bar |
| `--wom-cyan` | `#00a1cf` | Section bars, table headers, Save, edit buttons, login title |
| `--wom-cyan-dark` | `#0089b3` | Hover state of cyan controls |
| `--wom-blue` | `#337ab7` | Export button, dashboard Search |
| `--wom-blue-light` | `#5bc0de` | Login button, Reset on dashboards |
| `--wom-green` | `#5cb85c` | Search, Go Next Step, Recallback, FIX SY, menu ⊕ |
| `--wom-orange` | `#f0ad4e` | Reset, Cancel, Add, Previous Day |
| `--wom-red` | `#d9534f` | ReOrder, Close, Delete, menu ⊖, required asterisks |
| `--wom-panel-border` | `#cfe3ef` | Panel and table borders |
| `--wom-row-alt` | `#eaf7fd` | Alternating rows |
| `--wom-text` | `#1d2b36` | Body text |

## Typography

- Stack: `Sarabun, Segoe UI, Noto Sans Thai, Leelawadee UI, system-ui` (Thai-first).
- Base 13px; tables 12.5px; table headers 12px bold white; form labels 12.5px.
- Form labels use the legacy brick colour `#a94442` with a red `*` for required fields.
- Identifiers use a monospace stack so record numbers align.
- Section bars: 12.5px semibold white, 30px tall.

## Layout

- Sticky 56px header, 10–12px content padding, panels stacked with 12px gaps.
- Panel = cyan bar + white body (no floating cards, no shadows).
- Search forms: 4 columns at desktop, 16–26px gutters, labels above fields.
- Action rows live under the form in screenshot order (Add/Edit panels: Save, Add, Cancel).
- Detail: 210px label column + up to 620px input column, single column stack.
- Grids: page-size selector and counter on the left, quick search on the right.
- Nested menu grid keeps the same columns and a slightly darker cyan header (`#0b93bd`).

## Add / edit panels

- Wide white panel (max 1100px, 1400px for Profile) over `rgba(32,32,32,0.62)`, 70px from
  the top — the legacy screenshots show panels, not centred modals.
- Cyan bar with the panel title and a white `×` close control.
- Label/control rows: 250px label column, 600px control column, inputs with a muted red
  border for editable fields and grey for disabled ones.
- Footer order follows the screenshot: Save (cyan) then Cancel/Close (red); Profile adds
  Add (orange) between them; Menu uses `บันทึก` / `ยกเลิก`.
- The nested role panel has no cyan bar (matching `22.png`) and stacks its permission
  checkboxes vertically.
- The panel scrolls internally on short viewports; the page behind stays static.

## Tables

- Cyan header `#00a1cf`, bold white text, sort carets, 6px/8px cell padding.
- 1px light-blue borders, alternating `#eaf7fd` rows, cyan hover.
- Numeric columns right aligned; `—` for missing values; identifiers never ellipsised.
- Pager below the grid: total line left; หน้าแรก / ก่อนหน้า / pages / ถัดไป / หน้าสุดท้าย right.

## Controls

- Small Ant Design controls (28px buttons, 24–28px inputs), 3px radius, subtle shadow.
- Legacy colour language per action type (green = go, orange = reset/cancel, blue = export,
  red = destructive/close, cyan = save).
- Date pickers show `DD/MM/BBBB HH:mm:ss`; selects clear with `×` and `-- เลือก --` placeholder.
- Icon-only grid actions for Edit (cyan), Delete (red), Change Password (cyan).
- Menu tree toggle: 15px green ⊕ / red ⊖ circle, 18px slot, available only on rows with
  children.

## Login

- White page, 448px card 60px from the top.
- Cyan title bar; body uses layered blue gradients to suggest the legacy world map (no
  supplied background asset).
- Full-width white inputs, light-blue Login button; no logo beyond the `Realtime PROV` text.

## Feedback

- Mock actions (Save, ReOrder, Go Next Step, Recallback, Add/Edit/Delete, Change Password,
  FIX SY) show a short message stating that the behaviour is a mockup; nothing pretends to
  succeed silently.
- Missing values are `—`; zero values stay `0`.
- The footer and the `Lot` bar carry the synthetic-data disclaimer.

## Accessibility

- Landmarks: `header`, `nav[aria-label="Main navigation"]`, `section[aria-label]` per panel,
  `main` on the login page.
- Every filter has a visible label; grid actions have `aria-label` with the record identity.
- The menu expand control has an `aria-label` describing expand/collapse of that menu.
- Keyboard reachable menus and controls via Ant Design; date pickers are keyboard operable.
- Colour is never the only signal: Event Class/Status are textual, error rows keep the text.

## What changed vs. the legacy screens

| Legacy | Mockup |
| --- | --- |
| Tahoma-ish default fonts | Thai-first font stack, consistent sizes |
| Uneven vertical rhythm | Uniform 6–12px spacing scale |
| Inconsistent control heights | Single small-control system with legacy colours |
| Pager as loose links | Same links, grouped and aligned with the record counter |
| Detail as long bare form | Same field order, aligned label column, grouped history |
| Fixed-width page | Responsive search grid, horizontally scrollable tables |
| Ad-hoc popup forms | One panel system with legacy headers and footer order |

Menu names, field labels, field order and the visual colour language were preserved.
