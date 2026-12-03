# Open Questions — Event Info UI Mockup

Answers are needed before any of these could become real behaviour. Nothing here was
guessed into the application; where a decision was unavoidable it is marked **assumption**
and implemented as described.

| ID | Area | Question | Current mockup behaviour |
| --- | --- | --- | --- |
| OQ-01 | Event Detail | The green button in the reference screenshot is unreadable. What is its label and what does it do? | Button rendered as a green placeholder "Action (label TBC)", enabled but inert, with a tooltip |
| OQ-02 | Visual design | Exact legacy colour values, font family and pixel spacing were not supplied. | Legacy blue palette approximated (`#0b3a6f` header, `#0f5aa8` primary) |
| OQ-03 | Lots | What is the real lot size, and does the legacy system page inside a lot or across the whole result set? | **Assumption:** 100 records per lot, pagination inside the lot |
| OQ-04 | Export | Is "Export to Excel" a real `.xlsx`? Does it export the page, the lot or the whole filtered result? | **Assumption:** marketing-friendly UTF-8 CSV of all filtered rows |
| OQ-05 | Navigation | What is the **SY** menu item? | Placeholder screen marked "meaning unknown" |
| OQ-06 | Dictionaries | What are the authoritative Event Class / Event Type / Sub Type / Reply Class code lists? | Synthetic placeholder lists; unknown codes fall back to the raw code |
| OQ-07 | Detail editing | Which detail fields are editable in the legacy application, and what update rules apply? | Only Reprocessed Count, A Party Name, Reply Message, Error Message are mock-editable |
| OQ-08 | Environment | Which environments does the `PROV` selector offer, and what does switching change? | Mock select with PROV / SIT / UAT / DEV, no effect |
| OQ-09 | Reference material | No screenshot image files were supplied with the request; only textual screen descriptions. | Layout reconstructed from the written specification; needs a visual comparison pass |
| OQ-10 | Status | Is the SUCCESS / FAILED state stored, derived from Error Message, or from Reply Class Code? | **Assumption:** derived from the presence of an error, shown as a tag only |
| OQ-11 | Charge | Currency, sign handling and whether negative charges are legal. | Plain 2-decimal number, no currency symbol, negatives never generated |
| OQ-12 | Dates | Is the stored timestamp UTC or local? Are seconds shown anywhere? | Instants stored with +07:00, displayed `DD/MM/BBBB HH:mm` in Asia/Bangkok |
| OQ-13 | Detail presentation | Is the legacy Event Detail a separate screen or a modal? | Modal over the result list, so Cancel can restore the previous state exactly |
| OQ-14 | Pagination default | Default page size and whether the user's choice persists. | **Assumption:** 25 rows, resets on reload |
| OQ-15 | Search semantics | Should text fields be exact-match or wildcard/partial? Are they case sensitive? | **Assumption:** case-insensitive partial match |
| OQ-16 | Sort behaviour | Which columns are sortable, and is there a default sort order? | **Assumption:** the eight data columns, unsorted by default |
| OQ-17 | Event History | Where does history come from (same event chain, reprocesses, parent?), and how many rows are typical? | Synthetic 0–3 rows related to the event's start time |
| OQ-18 | Parent relationship | What defines a parent normalised event, and can a child be opened from the detail? | Parent id displayed only; no drill-down invented |
