# FolioVault Android Premium UI Redesign Brief

Status: implementation-ready design brief for the later Google AI Studio handoff. This brief preserves the existing backend/security contracts; it does not authorize changing API behavior.

## Product direction

FolioVault is a private document-sharing product with two clear roles:
- **Owner:** controls documents, individual recipient grants, activation, device revocation, storage and access history.
- **Recipient:** opens only the PDFs assigned to their device-bound grant and uses text chat when the Owner enables it.

The interface should feel like a polished, calm, modern privacy product—not a generic admin template. Use a clean editorial layout, generous spacing, restrained cobalt accents, strong typography hierarchy, and clear status language. Avoid excessive gradients, neon/RGB effects, dense tables on mobile, and decorative glass effects that reduce readability.

## Existing visual foundations to preserve

- Light mode: warm alabaster canvas, white/paper surfaces, dark ink, cobalt primary actions.
- Dark mode: deep charcoal surfaces with softened contrast; never force white cards into dark mode.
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
   - Clean document top bar, page counter, previous/next and page jump, zoom/reset.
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

- Create an original FolioVault mark: an abstract folded page / protected vault motif, not a copied shield or stock lock.
- Use a simple FV monogram as a fallback icon and adaptive Android launcher icon.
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
