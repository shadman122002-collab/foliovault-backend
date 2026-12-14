# FolioVault User Resource Register

This register tracks original user-provided material. Do not mark an item inspected merely because its title or a previous summary is known. Record the exact accessible Library/repository reference, inspection coverage, extracted requirements, and downstream implementation evidence.

| Resource ID | Known source name / identity | Inspection status | Required handling |
|---|---|---|---|
| RES-DOC-001 | `Pasted text(2).txt` | PARTIAL / completeness must be re-established | Read all available lines; identify truncation explicitly; extract every requirement. |
| RES-DOC-002 | Cross-OS Liquid Glass research | NOT_REVERIFIED | Read original document fully; map macOS, Windows Fluent/Mica/Acrylic, KDE, COSMIC, GNOME, and Android findings to requirements. |
| RES-DOC-003 | A-to-Z guideline | NOT_REVERIFIED | Read original fully and create requirement IDs. |
| RES-DOC-004 | `FolioVault_Final_Completion_Gates_and_Latest_Discussion_2026-12-08.pdf` | NOT_REVERIFIED | Inspect all relevant pages, including embedded visuals where present. |
| RES-DOC-005 | `FolioVault_Zero_Based_UI_Research_and_Design_Spec_2026-12-05.md` | NOT_REVERIFIED | Read complete file and trace every requirement. |
| RES-DOC-006 | `FolioVault_Research_Addendum_Foldables_Materials_Accessibility_2026-12-05.md` | NOT_REVERIFIED | Read complete file; convert requirements into acceptance checks. |
| RES-DOC-007 | `FOLIOVAULT_LIGHT_GLASS_UI_RESEARCH.md` | NOT_REVERIFIED | Read in full; resolve wording conflicts against the user's later explicit direction. |
| RES-IMG-001 | `refimg.zip` — 29 JPEG reference images | NOT_INDIVIDUALLY_INSPECTED | Inspect all 29 separately; maintain one row per image and record mapping/evidence. |
| RES-IMG-002 | `favimg.jpeg` / FAV nature-background image (exact canonical filename to verify) | NOT_REVERIFIED | Inspect original image; preserve recognizable natural scene and scene-matched gradient composition. |
| RES-IMG-003 | Blue System Core saved reference image | AVAILABLE_AS_SAVED_REFERENCE | Use only for the corresponding user-intended visual; do not conflate with Liquid Glass. |
| RES-IMG-004 | Milky Opalescent Vault saved reference image | AVAILABLE_AS_SAVED_REFERENCE | Keep Milky Opal distinct from Liquid Glass and FAV composition. |
| RES-DOC-008 | `FOLIOVAULT_MASTER_WORK_RECORD_2026-12-11.md` and latest addenda | KNOWN_BUT_REVERIFY_CURRENT | Read latest authoritative record and append evidence after meaningful work. |

## Mandatory per-image record format
For each of the 29 ZIP images record:
1. ZIP entry number and exact filename.
2. Whether the full image was visually opened and inspected.
3. Observable composition, materials, color, lighting, depth, typography, and controls (only what is actually visible).
4. Intended screen/flow, supported by user documentation—not assistant guesswork.
5. Required implementation file/component and current implementation status.
6. Screenshot or rendering evidence comparing implementation to reference.
7. Differences, unresolved questions, and acceptance status.

## Design distinctions that must not be collapsed
- Mother theme: Liquid Glass.
- FAV: natural photographic background remains visible, with a gradient matched to that actual scene; glass is layered without obscuring the image.
- Milky Opal: separate creamy/foggy pearlescent visual language; not a synonym or substitute for Liquid Glass.
- Blue System Core and futuristic cyber-forensic vault references remain distinct visual assets/concepts.

No item is considered fully implemented until its source requirement is traced to code and verified in rendered output.


## Binding rule: complete text-source coverage (not image-only)

The resource audit is **not** an image-only exercise. Every original text-based source in `/FolioVault/Source Materials/` is mandatory and must be read and accounted for before design decisions or UI implementation are considered source-grounded. This includes, without limitation:

- `Pasted text(2).txt` and every other supplied TXT/text note;
- Cross-OS research documents and research addenda;
- A-to-Z / master guidelines and design instructions;
- UI research/design specifications;
- Completion gates, latest-discussion documents, PDFs and their text/visual contents;
- the latest Master Work Record and all relevant dated addenda.

The named rows above are a known starting inventory, **not permission to ignore additional files** in the source-material folder. First enumerate the complete folder inventory, then add one register row per original file (exact filename, format, accessible reference, inspection coverage, truncation/unreadable status, extracted requirement IDs, and downstream evidence). If any file is missing from the known list, register and inspect it rather than silently omitting it.

For every text document, record the exact pages/lines/sections actually read and whether the extraction is complete. A partial/truncated extraction must remain PARTIAL or BLOCKED; do not infer the missing content. Extract all applicable requirements, constraints, exceptions, sequencing instructions, and acceptance criteria. Reconcile conflicts using the latest explicit user decision, while preserving the older source as historical context.

**Cross-reference is mandatory:** text-derived requirements and image-derived references must be reconciled into one requirement-to-screen-to-component-to-source traceability matrix. Neither the text documents nor the 29 images may be treated as optional, secondary, or replaceable by a summary. No UI implementation may be called resource-complete until the entire source folder inventory is accounted for and all relevant original text sources have documented inspection coverage.
