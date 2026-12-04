# Current UI handoff addendum — 4 December 2026

This addendum supersedes any conflicting older navigation or theme direction below.

## Authoritative visual references
- `/FolioVault Design References/01-Full-App-Reference.png` is the cross-app visual target: cinematic black bank-vault onboarding with warm gold illumination; premium glass/liquid-glass dashboards; coordinated document library, profile, messenger and protected reader.
- `/FolioVault Design References/02-Light-Mode-Reference.png` applies only to Light mode's white/light dashboard, reader, profile and messaging panels. Do not use its other panels to redefine the dark theme or onboarding.
- The references are authoritative targets, not loose inspiration. Adapt only where Android form factors require it; preserve the product's actual feature and security boundaries.

## Superseding role/navigation contract
- Owner and Recipient are separate authenticated workspaces. Never display both roles in one dashboard or one global navigation graph.
- Recipient shell: **Home** and **Messages**; Home contains inner Home, Library, Notifications and Profile sections.
- Owner shell: **Dashboard** and **Messages**; Dashboard contains inner Dashboard, Library, Activity, Storage and Profile sections.
- Owner sign-in is a distinct entry action from Recipient. Once Owner-authenticated, the app remains in the Owner workspace until sign-out; Owner session expiry returns to Recipient. Do not provide an in-dashboard Owner/Recipient switch.
- Notification deep links must validate role/session. Owner chat links remain pending behind Owner authentication and resume only after successful sign-in.
- This replaces the older instruction below that called for one global Recipient / Chats / Owner bottom navigation.

## Theme direction
- Dark: deliberately art-directed obsidian/graphite surfaces with warm gold/bronze illumination and restrained optical glass highlights.
- Light: pearl/cool-blue glass surfaces with cobalt as the primary action accent and restrained warm secondary accents.
- Keep each mode intentional rather than simple inversion. Shared semantic components must preserve contrast and readable opaque backing.

## Current source implementation checkpoint
- Role-isolated mobile/tablet navigation, Owner authentication-gated notification routing, Recipient Home dashboard, Owner Dashboard/storage visualization, refined Owner/Recipient PDF/folder cards, Owner profile avatar propagation across the app, premium light/dark palettes, warm-gold 3D vault metalwork, shared glass surfaces, PDF preparation card and reader-toolbar refinements have been committed to `foliovault-full-ui-redesign-20261204`.
- This is not a final visual-acceptance declaration. Every Owner and Recipient screen still requires the remaining full source-level review and responsive/accessibility pass.
- No CI, build, unit test, UI test, Android test or APK operation has been run in this continuation. Do not run any until the entire UI/UX implementation is complete and the Owner authorizes verification.

---

# FolioVault Android Premium UI Redesign Brief

Status: implementation-ready design brief for the later Google AI Studio handoff. This brief preserves the existing backend/security contracts; it does not authorize changing API behavior.

## Product direction

FolioVault is a private document-sharing product with two clear roles:
- **Owner:** controls documents, individual recipient grants, activation, device revocation, storage and access history.
- **Recipient:** opens only the PDFs assigned to their device-bound grant and uses text chat when the Owner enables it.

The interface should feel like a premium, enterprise-grade, original privacy product: clean, composed, visually memorable, and easy to use—not a generic admin template and not a copy of macOS. The design must be **colorful through purposeful accents and component-level color**, while maintaining a calm, professional hierarchy. Use a considered FolioVault palette (cobalt/indigo as a recognizable anchor, supported by tasteful violet, teal/emerald, and warm accent tones where they serve meaning or emphasis). Color should appear in selected states, meaningful status, small gradients, icon treatments, charts/visual summaries, and occasional hero details—not as large noisy rainbow panels. Avoid neon overload, heavy saturated gradient backgrounds, excessive card stacking, and decoration without function.

Use **selective liquid-glass / water-drop styling**, not a full-app glass theme. Most core content surfaces should remain clean, stable, and sufficiently opaque. Reserve glass for a few appropriate floating or focused elements (for example, a floating control, modal surface, selected navigation treatment, or a special Vault interaction). Where glass is used, aim for a convincing optical liquid-glass impression: layered translucent material, a crisp curved edge, subtle refraction/distortion, realistic specular highlight and soft depth, with restrained water-droplet cues. Do not imitate water using random blur, a bright outline alone, or a large translucent gradient. Keep the effect performant and understated; the content remains the visual priority.

**Readability and interaction contrast are non-negotiable.** Never place important text directly over busy or highly transparent backgrounds. Use a sufficiently opaque text backing or scrim when needed; preserve clear foreground/background contrast in light and dark modes; keep selected, focused, pressed, disabled, and error states distinguishable by more than color alone. Text fields, selection handles, cursor, icons, labels, and button states must remain legible over glass. Avoid low-contrast pastel text and thin fonts.

The overall polish may take inspiration from the clarity, spacing, precise hierarchy, and restrained motion of well-crafted desktop interfaces (macOS is a reference for cleanliness only, not a template to copy). Maintain a distinct FolioVault visual identity, thoughtful responsive layout, and useful content density.

## Existing visual foundations to preserve

- Light mode: warm alabaster canvas, clean paper surfaces, dark ink, and a confident cobalt anchor with carefully chosen secondary accents.
- Dark mode: deep charcoal surfaces with softened contrast and appropriately tuned accent colors; never force white cards into dark mode.
- Use a consistent semantic palette and Material 3 roles; vibrant accents should reinforce hierarchy rather than compete with content.
- Glass is an optional material treatment for selected components only. Core reading, forms, document lists, and security-critical controls must prioritize stable surfaces and text contrast.
- Persistent **System / Light / Dark** appearance preference already exists.
- Shared Material 3 theme and dynamic color roles must be used for all new components.
- Status badges need semantic colors: active/approved, waiting/pending, warning, revoked/blocked.
- Touch targets should be at least 48 dp, support large font scales and work on narrow phones and 600+ dp layouts.

## Recipient experience

1. **Recipient Home**
   - Personal welcome and a concise explanation that access is tied to this registered key.
   - A clear list of assigned PDF cards; title, recipient label, page count, activation reference and key security level.
   - Strong but calm active / renew-on-open / revoked / disabled states.
   - “Add another document” starts the existing activation flow; it must not ask the user to re-enter an already-consumed code for an existing grant.
2. **Protected PDF**
   - Preserve server-rendered watermarked page images, FLAG_SECURE, privacy veil and memory-only page display.
   - Clean document top bar and a continuous vertical, lazy-loaded page list. Do not add Prev/Next or page-jump controls; preserve the current viewer's continuous-scroll interaction. Keep the existing zoom/reset gesture behavior where available.
   - No share, print, export, download or screenshot controls.
   - Loading, retry, network, expired session and device-ban states must explain the next safe action.
3. **Private Chat**
   - Separate thread per grant, clear Owner label “FolioVault Owner” with role “FOUNDER & SOLE OWNER”, accepted/pending/rejected states, online/offline, review queue and Seen.
   - Keep moderation warnings accurate: second Recipient violation blocks that registered key across FolioVault Recipient access, including PDFs and chats, until the Owner reviews/resets it.
   - No audio controls. No automatic send.

## Owner experience

1. **Owner Overview**
   - A compact operational summary: document count, total stored bytes, quota reference label (never call an estimate a billing meter), active grants and recent security events.
   - Primary action: add/upload a PDF.
2. **Document Library**
   - Searchable document cards with size, page count, upload date and enabled/disabled state.
   - Expand a document into its independent recipient grants; each grant exposes activation state, bound device, key backing level, expiry and revoke/reset actions.
   - Delete must be a deliberate, confirmed action with a clear explanation that every grant/device is revoked before encrypted object cleanup.
3. **Storage & Activity**
   - Show object count, total bytes, actual file sizes and configured/reference quota clearly.
   - Distinguish registered PDFs from orphan objects; prohibit direct deletion of registered objects.
   - Access history supports refresh and clear-with-confirmation; clearing audit history must never be described as revoking access.
4. **Security Review**
   - Show key fingerprint, key security level and active/revoked state.
   - Owner reset for a second-strike policy ban requires a confirmation dialog and writes an audit event.
   - Do not call a key fingerprint an immutable hardware ID and do not claim Android OS-wide lockdown.

## Navigation and interaction

- Role switch between Owner and Recipient must be unmistakable and preserve each role's own navigation state.
- On mobile use a bottom navigation pattern where it improves discoverability; on wider screens use a rail or compact side navigation.
- Keep the primary action visible without crowding the page.
- Confirmation dialogs for destructive operations; progress and disabled states during network operations.
- Avoid decorative empty states: explain what is missing and offer the relevant action.
- Every form needs validation, clear labels, keyboard-safe layout and a useful error message.

## Branding, splash and motion

- Preserve and refine the existing original FolioVault shield/open-folio vector mark; do not replace it with stock imagery or a copied third-party logo.
- Keep the same mark across the in-app wordmark, splash and adaptive Android launcher icon; use a simple FV fallback only if required by a system surface.
- Splash: short mark reveal and product name; no long blocking animation or fake progress.
- Use subtle 150–240 ms transitions for card expansion, tab changes and dialog entrances.
- Respect Android system “Remove animations” / reduced-motion preferences. Never delay document access for a decorative animation.

## Chat safety requirement

- Do not add a blanket 18+ age gate; the app's requirement is content safety, not age-based access restriction.
- Keep chat text-only and use the existing server-side moderation contract. Flagged outgoing messages are blocked before they are saved or delivered.
- First Recipient violation: show the bilingual warning dialog and the Sahih al-Bukhari 6018 reminder.
- Second Recipient violation across any grant: show a clear blocked state explaining that the registered public key has been banned from FolioVault Recipient access pending Owner review/reset.
- Keep the recovery/reset control behind Owner authentication and an explicit confirmation. Do not describe the registered-key ban as guaranteed physical-handset or Android OS lockdown.
- Design warning, banned, pending-review and Owner-reset states in both light and dark modes. Preserve message privacy; never send chat text to a design tool or unapproved AI provider.

## Non-negotiable engineering constraints

- UI-only changes must consume existing repositories/ViewModels/API models; do not invent endpoints.
- Preserve per-grant token separation, P-256 proof-of-possession, no-store image responses and RAM-only PDF pages.
- Never store a plaintext PDF or page bitmap on disk; do not add external image/cache SDKs.
- Do not move Owner credentials, signing keys or API secrets into Android resources or BuildConfig.
- Do not send user messages to an AI provider from this redesign. AI writing assistance is a separate opt-in feature and is not enabled in this build.
- No audio messages or audio storage.
- Use the existing string resources/semantics where practical; keep screen readers, large text and contrast in mind.

## Acceptance checklist

- [ ] Recipient home, activation, viewer and chat all look coherent in light and dark modes.
- [ ] Owner overview, document library, grant detail, storage, activity and security review all look coherent in light and dark modes.
- [ ] Empty, loading, success, warning, error, revoked, disabled and policy-ban states are designed.
- [ ] 360 dp phone width, 600 dp tablet width, landscape and large font scale are reviewed.
- [x] Destructive Owner actions (PDF deletion, grant/device revocation, document enable/disable, orphan deletion, history clearing, activation-code replacement, credential rotation and session revocation) require explicit confirmation; chat-ban reset also requires Owner confirmation. Recipient local unlink is also confirmed in Bound, Revoked and Disabled states, with a clear warning that local removal does not revoke server-side access.
- [ ] Existing security controls and API contracts are unchanged.
- [ ] Android unit tests and debug APK build pass before physical-device review.


## UI-first Owner update — 2026-12-01

The Owner has explicitly reprioritized product work: finish and polish the user-facing Android experience before resuming unrelated server/staging tasks.

### Messenger-style conversation UX

- The Chats tab must open an inbox list first, not render every full chat thread one after another.
- Each inbox row shows the participant/avatar, the document/grant context, a truthful last-message/request preview, and a backed status (pending/open/declined/loading). Do not fabricate unread counts or message delivery states.
- Tapping a row opens one dedicated conversation view with a clear back-to-inbox action, participant header, online/last-active only when server-reported, scrollable message history, incoming/outgoing bubbles, timestamps/Seen, moderation review, request states and a keyboard-safe composer.
- Owner and Recipient inboxes remain separate. Each thread is scoped to its grant/device authorization. Preserve all current request direction and authorization rules; do not introduce an Owner-started request if the server contract requires Recipient initiation.

### Owner profile

- Build a discoverable profile panel/page using the canonical identity **FolioVault Owner** and role **FOUNDER & SOLE OWNER**.
- Keep the royal Vault Guardian default avatar and verified indicator. Owner may optionally select a personal profile image under the later Owner-approved profile-photo requirements; the image is cosmetic and must not alter identity or authorization.
- Display only real account/session/security state. Explain that device binding is tied to the registered cryptographic key, not an immutable hardware ID.

### AI chat assistant and auto-reply

- The product requirement is an optional AI assistant inside chat that understands Bengali, English and Banglish (including mixed-language text), answers general questions and FolioVault FAQs, and can perform a small allowlisted set of simple non-destructive tasks.
- Optional Owner-controlled auto-reply may send a clearly labeled AI-generated response only when the Owner explicitly enables it. It is off by default and must have a visible pause/disable control.
- AI must not silently create grants, share codes, approve requests, revoke devices, delete files, reset bans or perform other security-sensitive actions. Such actions require a separate explicit Owner confirmation.
- AI must not receive PDF contents, activation/share codes, tokens, credentials, private keys, device fingerprints or unrelated recipient data. Only the minimum message context required for a permitted response may be processed.
- AI-generated text must pass through the same server moderation before delivery. AI may not rewrite abusive content to evade moderation.
- Do not wire a provider until its current age eligibility, terms, privacy, retention, data region, budget and safety review permits this app's intended audience. The existing project review rules out Google Gemini API for the current under-18-accessible product; do not use false age information or borrowed accounts to bypass provider terms. A permitted on-device model or another eligible provider must be selected and tested before claiming AI functionality.

### Upload and storage UI

- PDF upload must show truthful per-file and total batch percentage, file name, progress bar, success/failure and the failed item. Folder operations show progress only when an actual operation is running.
- The Owner's document library shows registered PDF records, not raw encrypted storage object names. Raw encrypted/orphan/test objects belong only in a separate inventory view, with no automatic deletion.

### Current code status

- The Chats screen has been changed on the UI-first branch to show an inbox list and open one selected thread at a time. Android compilation, UI tests and physical-device acceptance are still pending.
- Owner identity already exists as a shared static identity card; a complete discoverable profile panel/page remains to be built and tested.
- Upload percentage code exists from the earlier branch; accuracy and physical-device behavior remain unverified.


## Visual identity and interaction continuation — 2026-12-01

- Replace the previous lock/document pictogram with the original FolioVault shield + open-folio vector. Use midnight navy for splash/adaptive launcher background and a restrained cobalt gradient container for the mark.
- Use subtle logo entrance motion and a short crossfade between Recipient, Owner and Chats sections. Keep motion restrained, avoid fake progress/forced splash delay, and verify reduced-motion/accessibility behavior.
- Chats selected-thread view should fill available height: message history flexes/scrolls independently, composer remains after history and above the IME. Preserve unsent text until server-confirmed success; errors must not erase the draft.
- These UI changes are code-level and await Android compilation, Robolectric tests and device review.


## Owner clarification — current viewer and brand (2026-12-01)

- The protected viewer is a continuous vertical LazyColumn of server-rendered page images. Prev/Next and page-jump controls are intentionally absent; the redesign must not reintroduce them.
- The original shield/open-folio vector mark and midnight-navy splash/adaptive icon already exist in the UI-first branch. Refine consistency rather than replacing the mark or adding external image assets.

## Updated implementation contract — 2 December 2026

This section reflects the latest core implementation work and must be preserved in the premium redesign. It is a UI handoff only; do not alter backend/API/security contracts or send secrets/document content to AI.

### Owner folder and storage surfaces
- Folder cards show folder name, PDF count, mapped storage-object count/actual bytes, and the contained PDF list.
- Each PDF shows enabled/disabled state, Recipient label/grant status, and approved device label/status (Approved, Expired, Revoked, or no device).
- Storage inventory displays the Folder mapping for registered objects in advanced details; raw object keys remain hidden by default.
- After upload/delete/rename/move/remove, refresh the relevant inventory once; avoid duplicate refresh requests.

### Recipient folder and notification surfaces
- Each assigned PDF row shows active/unbound/blocked access status and a clear reason when Open is disabled.
- Activation-reference mapping must stay exact: one row opens only its matching grant/device binding.
- Recipient notification Open routes a renewal notification to the matching protected PDF; chat notifications route to Chats.
- Owner renewal notification Open must display the exact pending request in the approval dialog, with Approve 24 hours / Reject actions.
- Expired session copy must say Owner approval is required; use “Request Renewal” or “Renew Access”, never “Renew Key” (the device key is not regenerated).

### Protected PDF reader
- Keep continuous vertical scrolling and lazy page loading; no Prev/Next or page-jump controls.
- Preserve page-specific retry, loading/error states, double-tap zoom/reset, and page-local zoom state.
- Closing a PDF returns to the same Recipient folder list; opening another PDF in that folder must select its exact binding.
- Long-document fast-scroll, page retry, zoom/reset and multi-PDF folder navigation are covered by regression tests; low-memory/process-restart/physical performance remain Owner-run.

### Deferred scope and current validation gate
- AI-integrated chat, violation handling/moderation expansions and banning remain OFF/DEFERRED until the Owner's later priority stage; keep their design scope in this brief.
- Firebase/FCM push is inactive until the Owner supplies project configuration. Do not fabricate or commit credentials.
- Android run 817 is still validating the current source; no current debug APK artifact is claimed until it completes and artifact verification succeeds.



## Owner-confirmed full redesign and vault experience — 2 December 2026

The current UI is not accepted as final. A complete UI/UX replacement is required; do not use the existing visual structure as the base and merely add cards or features.

- Build a coherent, premium, enterprise/commercial-grade FolioVault design system, information architecture, navigation, branding and logo.
- Light mode must be clean, white/light, colorful, carefully organized and polished. Dark mode must have the same quality and a deliberately designed color/surface hierarchy—not a simple inversion.
- Redesign Owner and Recipient dashboards, profile/avatar, folders, library, upload/progress, notifications, storage, inbox/thread and PDF Reader. Remove clutter and old UI patterns that conflict with the new design.
- **Vault onboarding:** server URL → dedicated full-screen realistic 3D bank-style vault door (not a popup/card) with integrated digital display/keypad → passcode entry → only after successful verification, unlock/open animation and reveal vault label/number/code and assignment → show folders or a single document as appropriate. Preserve server-side authorization and recipient/device binding.
- **PDF Bedtime/Night Reading:** low-light mode with dark surrounding reader and PDF page/text rendered in a warm, comfortable luminous reading appearance. Keep all previously listed PDF requirements, including full-document server preparation/watermarking before opening, real progress, retries/recovery, continuous reading, page-specific zoom, direct page navigation where applicable, Reading Break and other checklist features.
- The user's examples were reminders, not a complete feature list. Do not mark PDF or UI complete until the full master checklist is implemented and owner/device visual acceptance is obtained.
- OFF/DEFERRED until core work is complete: AI-integrated chat/AI auto-reply, expanded moderation/violation handling and banning. Keep them in the checklist. The vault and bedtime mode are required, not deferred.

## Source continuation — Owner-confirmed profile and information architecture (2 December 2026)

- Owner identity is fixed and must not be editable: **FolioVault Owner**, **FOUNDER & SOLE OWNER**, a royal Vault Guardian default avatar and verified-identity indicator. The Owner may optionally choose a personal profile photo with bounded size, explicit crop/position controls and private local storage; this never changes the fixed identity, session or authorization. Authenticated/signed-out session status is separate from product identity.
- Keep the global app role switch explicit: **Recipient / Chats / Owner** on compact bottom navigation and the wide-screen rail. The Recipient workspace content section remains **Library**.
- Keep one global bottom navigation/rail. Owner and Recipient inner workspace sections use compact top pill tabs; do not add a second stacked bottom bar inside either dashboard.
- Owner Overview includes six live operational metrics, a recent server-returned access/security event preview and quick actions. “View all” opens Activity.
- Activity contains renewal requests, Owner notifications and full Access History (refresh/clear-confirmation). Storage focuses on object inventory and registered/orphan storage details.
- Owner PDF cards keep grant controls collapsed behind Manage/Hide; expanded grant details expose grant status, device label, abbreviated public-key fingerprint, reported key backing, access expiry/unknown state and last-seen data where available.
- Owner batch upload displays truthful progress and a Stop batch action; completed files remain uploaded if a batch is stopped.
- Reader controls are horizontally scrollable on narrow widths to prevent toolbar clipping; preserve continuous page rendering, page-specific zoom, page navigation, Bedtime and Reading Break.
- These are source-level updates only. Do not claim compile/test/screenshot/physical acceptance until the final A-to-Z phase. Point 1 remains active until all assistant-executable UI implementation is complete; Point 2 is not authorized to begin early.

## Owner-approved visual reference and additional product requirements — 3 December 2026

### Visual acceptance baseline
The Owner supplied a complete FolioVault visual moodboard collage covering the cinematic vault onboarding, paired light/dark workspaces, PDF reader, profile, and messenger. Treat the supplied collage as the minimum visual-quality baseline for all corresponding screens. The collage is a multi-screen reference; inspect each panel as a separate screen and preserve the relationships between them. Do not downgrade to generic dashboard cards or merely polish the previous UI.

- Visual identity: exceptionally clean macOS-inspired refinement, original FolioVault branding, restrained color accents, carefully controlled spacing and hierarchy.
- Light theme: pearl/soft-white surfaces, subtle translucent liquid-glass panels, realistic edge reflections and optical depth.
- Dark theme: deep charcoal/black surfaces, equally refined contrast and hierarchy, warm highlights used sparingly.
- Liquid glass and water-drop material effects must look optical and realistic (layered translucency, refraction, specular highlights, curved edge depth); apply selectively to floating/focused surfaces, not every card or content surface.
- Keep document content, text fields and navigation highly legible. Avoid clutter, excessive gradients, neon, decorative glow and unnecessary motion.
- Motion must respect Android animator scale, avoid blocking the main thread, and remain smooth on supported mid-range devices. Reduce or disable expensive effects when performance capability is constrained.
- The supplied visual reference is a minimum bar, not a ceiling. Improvements are allowed; visual downgrade is not.

### Owner profile
- Keep a premium royal default Owner avatar/portrait treatment.
- Allow the Owner to select a personal image while preserving the fixed Owner authorization identity and verified status.
- Enforce a small configurable image upload/read limit (current intended client-side maximum: 2 MiB), decode safely, provide an explicit adjustable crop/position UI before saving, resize/compress to a bounded local image, and avoid sending profile images to server storage unless a future approved sync requirement needs it.
- The profile image is presentation only and must never alter Owner identity, session, or authorization.

### Owner information architecture
- Simplify Owner Overview and Chats by removing redundant panels and repeated operational data.
- Keep the functions required for document/PDF lifecycle, folder organization, recipient/user management, device-bound grants/revocation, essential access/security history, notifications, and useful server/storage visibility (for example, actual object-storage usage/capacity).
- Do not remove required security controls, audit evidence, or deferred features from the master checklist. Deferred AI chat, expanded moderation/violation handling and banning remain OFF/DEFERRED.

### Folder and PDF upload
- Support selecting an entire directory through Android's document-tree picker, enumerate its contents safely, and upload supported PDFs in a controlled batch. Preserve the selected folder name and relative subfolder structure in the FolioVault library where the data model permits; report unsupported files clearly rather than silently skipping them. Keep existing per-document recipient/device grants and authorization semantics.
- Retain individual PDF selection as a separate convenient path.
- Remove the arbitrary fixed 20 MiB per-PDF cap only after replacing whole-file in-memory handling with bounded streaming/chunked upload, server-side size validation, storage quotas, resumable transfer, cleanup of incomplete uploads, and bounded PDF inspection/rendering. Never implement an unbounded read or claim unlimited uploads. Make the maximum configurable from actual deployment/storage/renderer capacity.
- Upload progress must report real transferred bytes and server-confirmed completion; preparation progress is a separate server-side phase and the reader must not open until all pages are prepared.

### Reliability and performance
- Improve connection establishment, retry only transient idempotent operations, use bounded backoff and clear user-visible error states, and avoid retrying non-idempotent upload/create operations without an idempotency key.
- Keep PDF preparation off the request/UI critical path, report persisted page/task progress, recover after worker restart, and ensure the first page is ready before opening the reader.
- Diagnose the active staging deployment/repository mismatch before claiming server integration works. Do not change production configuration, secrets, database migrations, or storage contents without explicit authorization.
