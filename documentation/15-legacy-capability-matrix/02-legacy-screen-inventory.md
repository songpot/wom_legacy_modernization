# 02 — Legacy screen inventory

Evidence: `legacy/ui/` contains 29 supplied screenshots (numbered 1–25 and 27–30); descriptions/workflows are in [Event Info screen inventory](../09-wom-ui-mockup/event-info-screen-inventory.md), [user workflow](../09-wom-ui-mockup/event-info-user-workflow.md), and [field inventory](../09-wom-ui-mockup/event-info-field-inventory.md). Screenshots establish visual evidence only; behavior is confirmed only where PHP source or tests are cited.

| Functional screen/workflow | Legacy source evidence | Screenshot evidence | User actions established by available evidence |
|---|---|---|---|
| Login/logout | `legacy/php/cat_rtc_om/login.php`, `logout.php` | `legacy/ui/27.png` | Submit credentials, session/redirect; auth weakness documented in `documentation/04-security/01-security-assessment.md` |
| Main shell/navigation | `main.php`, `header.php`, menu/profile PHP | `legacy/ui/2.png`, `6.png`–`25.png`, `28.png`–`30.png` | Menu/submenu layout; permission semantics are separately assessed |
| Event Search | `normalised_event_list.php` and variants; see `02-reverse-engineering/` | `2.png`, `3.png` | Search/filter, list, page/sort/export behavior as documented; exact query semantics must follow source |
| Event Detail | `normalised_event_get.php` and detail variants | `4.png` and related detail screenshots | Inspect event, fields, available actions; mutation/reprocess effects need per-action source tracing |
| Event History | `normalised_event_history*` / history endpoints where present | Screens in event flow set | View parent/child/history information; exact joins and lot scope need verification |
| Event Summary | `normalised_event_summary*` | `4.png` and summary references | Aggregate/filter by event types; modern aggregation is not assumed equivalent |
| Event Dashboard | `normalised_event_dashboard*` (19 modules per existing inventory) | `5.png` | Dashboard charts/counters and system grouping; exact filters and date buckets need verification |
| SY operations | `sy.php`, `sy_fix.php` | event/SY screenshots in `legacy/ui/` | Lookup/fix paths exist; authorization and side effects need source-level trace |
| Base Info: reference type/code | `bf_reference_type*`, `bf_reference_code*` | `6.png`–`9.png` | List/add/edit/disable controls; server-side validation/constraints require code review |
| Security: profile/role | `profile*`, `profile_menu*` | `10.png`–`12.png` | Profile and menu permission maintenance |
| Security: menu | `menu*` | `13.png`–`15.png` | Menu hierarchy and metadata maintenance |
| Security: user/password | `user*`, `user_get_password.php` | `16.png`–`18.png` | Operator maintenance/password-related flows; actual password storage behavior is security finding |
| Credit/customer | `credit*`, `customer*`, `process_credit.php` | no complete screenshot mapping asserted here | Search and update credit/customer fields exist in PHP modules |
| Payment/bulk/map/attachments | `payment*`, `map_upload*`, `attached_upload.php`, `attachhistory_*` | no complete screenshot mapping asserted here | Operations are evidenced by source, not the supplied UI screenshot set |

The legacy tree has many PHP endpoints and dated alternatives. This inventory is a capability/workflow map, not a claim that every historical variant was a screen active in production. The 29 images are not a validated count of unique production screens. For unresolved screen behavior, see [clarifications](13-need-clarification.md).
