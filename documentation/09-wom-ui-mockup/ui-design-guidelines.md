# UI Design Guidelines — Event Info Mockup

## Direction

*Modern Enterprise Operational System*: the legacy visual identity with modern
typography, spacing and control consistency. Desktop-first (1440–1600px is the design
target); the search grid degrades to 2 and 1 columns below 1180px and 720px.

Deliberately absent: marketing-style cards, gradients beyond the header, charts,
oversized whitespace, decorative animation, dark mode.

## Design tokens

| Token | Value | Use |
| --- | --- | --- |
| `--wom-navy` | `#0b3a6f` | Header, section headers, titles |
| `--wom-navy-dark` | `#082b54` | Header gradient end |
| `--wom-blue` | `#0f5aa8` | Primary buttons, accent borders |
| `--wom-blue-soft` | `#dfe9f6` | Selected menu item in popups |
| `--wom-border` | `#cdd9e8` | Panel and table borders |
| `--wom-text` | `#16283b` | Body text |
| `--wom-muted` | `#5a6b7d` | Secondary text, `—` placeholders |
| `--wom-page-bg` | `#eef2f7` | Working area background |
| `--wom-row-alt` | `#f5f8fc` | Alternating table rows |
| `--wom-green` | `#1f7a45` | Undocumented placeholder action |

Ant Design theme tokens mirror these: `colorPrimary #0f5aa8`, `borderRadius 4`,
`fontSize 13`, table header `#e4ecf7` / text `#0b3a6f` / border `#cdd9e8`.

## Typography

- Stack: `Segoe UI, Sarabun, Noto Sans Thai, Leelawadee UI, system-ui, sans-serif`.
- Base size 13px; table body 12.5px; table headers 12px/600; page title 20px/600.
- Identifiers (event ids, party ids, record numbers) use a monospace stack so digits align.
- Section titles are 12px uppercase with a 3px blue left border.

## Layout rules

- Application shell: sticky 56px header, 18–20px content padding, max content width 1480px.
- Every screen area is a bordered white **panel** with a blue section header — no floating cards.
- Search form: 4 columns, labels above fields, 16px column gap, 12px row gap.
- Toolbar above the grid: lot navigation on the left, export on the right.
- Detail screen: modal 1120px wide, body scrolls inside the viewport (`max-height: 68vh`),
  footer always visible.

## Tables

- Compact density: 6px vertical, 8px horizontal cell padding; 1px `#cdd9e8` borders.
- Blue-tinted header row; alternating body rows.
- Numeric columns right-aligned with tabular figures; date columns use tabular figures.
- Horizontal scrolling is allowed; identifiers are never truncated with ellipsis.
- Sorting uses the standard Ant Design caret pair in the header.

## Controls

- Small controls throughout (`size="small"`), 4px radius, one primary action per area.
- Date pickers show `DD/MM/BBBB HH:mm` (Buddhist Era, 24-hour).
- Selects clear with an `×`, placeholder `All …` for filters.
- Buttons: `Search` primary, `Reset` secondary, `Export to Excel` with download icon,
  `Cancel` secondary in the detail footer.

## Feedback and states

- Inline form error for the date-range rule; no modal for validation.
- Table empty state and history empty state carry explicit text.
- Missing values are `—` in muted grey; no invented zeros.
- A `MOCK` tag in the header and a footer note make the artefact's nature unmistakable.

## Accessibility

- Landmarks: `header`, `nav[aria-label="Main navigation"]`, `section[aria-label]` per panel.
- Every input has a visible label bound through Ant Design's form item.
- Row actions carry `aria-label="Edit event <id>"`; the environment selector has an
  `aria-label`; the legacy menu is keyboard reachable through Ant Design's Menu.
- Colour is never the only signal: status is shown as text (`FAILED`/`SUCCESS`) as well as
  colour; error messages also carry `ERR-` identifiers.

## What changed vs. the legacy screens

| Legacy | Mockup |
| --- | --- |
| Default browser fonts and controls | System Thai-capable font stack, modern controls |
| Dense, uneven spacing | Consistent 12px grid rhythm |
| Mixed button styles | Standardised primary/secondary hierarchy |
| Table without clear hierarchy | Blue-tinted header, alternating rows, sortable columns |
| Flat detail form | Grouped sections with identical labels and order |
| Fixed-width layout | Responsive 4/2/1 column search grid, horizontally scrollable grid |

Business meaning, labels, menu names and field order were **not** changed.
