# Broken Reference Report

> Last reviewed: 2026-12-05.

**Purpose:** record reproducible internal Markdown link validation.
**Review date:** 2026-12-05.

## Method

PowerShell scanned every `*.md` below `documentation/` plus the root `README.md`, extracted Markdown link targets, excluded `http`, `https`, `mailto` and fragment-only links, resolved relative targets against the containing file, and checked that each target exists. A second pass checked duplicate exact headings within each Markdown file. It also checked each numbered package directory has a README and a corresponding link in `documentation/README.md`; the 77 content documents in packages 20–27 were checked for required review sections.

## Results

| Check | Result |
|---|---:|
| Markdown files scanned (root README + documentation) | 294 |
| Relative Markdown links checked | 946 |
| Broken relative Markdown links | 0 |
| Duplicate exact headings within a file | 0 |
| Trailing-whitespace files after review | 0 |
| Numbered package directories indexed with README (01–28) | 28 / 28 |
| Package 20–27 content documents with required sections | 77 / 77 |
| Required section gaps in package 20–27 | 0 |
| External URL reachability | Not checked |
| Inline code/file references outside Markdown links | Not exhaustively checked |

The first 283-file pass found two expected missing links to the final review report before it existed. After adding package 28, all 946 relative Markdown links resolve. External URL reachability and every bare inline-code path are not exhaustively checked.
