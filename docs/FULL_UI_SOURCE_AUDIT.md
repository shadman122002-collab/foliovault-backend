# FolioVault UI rewrite — source audit checkpoint

**Date:** 4 December 2026  
**Branch:** `foliovault-full-ui-redesign-20261204`  
**Scope:** Source inspection only. No build, CI, tests, APK, merge, or deployment.

## Confirmed source inventory

| Area | Source | Initial finding / required rewrite |
|---|---|---|
| App routing and shell | `app/src/main/java/com/example/MainActivity.kt` | Current `AppRoleTab(RECIPIENT, CHAT, OWNER)` and one global shell expose mixed roles. Replace with authenticated role routing and separate shells. Keep notification dispatch role-scoped. |
| Recipient library | `ui/screens/DocumentVaultScreen.kt` | Full information-architecture and visual redesign; preserve binding/grant and renewal actions. |
| Owner console | `ui/screens/OwnerConsoleScreen.kt` | Full Owner workspace redesign; preserve upload, document, grant, folder, storage, history, renewal, notification and security operations. |
| Chat inbox/thread | `ui/screens/ChatInboxScreen.kt`, `ui/screens/ChatThreadCard.kt` | Split presentation by authenticated role; remove cross-role data exposure from UI state and navigation. |
| Activation / vault reveal | `ui/screens/ActivationScreen.kt`, `ui/screens/Vault3DScene.kt`, `ui/screens/VaultGuardianIdentityCard.kt` | Re-art direct entry, activation, server-authorized reveal and error/retry states against the approved visual target. |
| Protected reader | `ui/screens/ProtectedPageViewerScreen.kt`, `ui/screens/PdfPreparationScreen.kt` | Redesign reader and preparation surfaces; retain server-ready gate, page requests, memory/background veil and protected-window behavior. |
| Brand components | `ui/screens/BrandComponents.kt`, `ui/screens/CommonComponents.kt` | Establish consistent reusable visual primitives, surfaces, typography, buttons, cards, empty/error/loading states. |
| Theme | `ui/theme/Color.kt`, `ui/theme/Theme.kt`, `ui/theme/Type.kt` | Replace current palette/tokens with independent art-directed dark vault and reference-led light mode systems. |

## Architecture constraints to enforce in code

1. Exactly one authenticated workspace is rendered at a time: Owner OR Recipient.
2. Owner and Recipient have independent navigation graphs and role-scoped chat inboxes.
3. The role comes from the authenticated/authorized session. No in-dashboard role toggle and no combined role navigation.
4. Notification routing must validate the notification's role context before navigating; it must never switch a signed-in user into the other workspace.
5. Keep `FLAG_SECURE`, device-bound recipient grants, server authorization, protected PDF preparation, session expiry cleanup, and current backend contracts.
6. Owner profile imagery is presentation-only and cannot alter Owner identity or authorization. Image selection requires size cap, crop/position step, compression, and private storage.
7. Dark mode follows the first full-app reference. Light mode follows only the light portions of the second reference.

## Current implementation status

- [x] Working branch and execution ledger exist.
- [x] Main app shell source inspected; mixed-role global navigation confirmed.
- [x] Main screen/theme/viewmodel source inventory captured.
- [ ] Role-aware entry and isolated Owner/Recipient shells — not implemented.
- [ ] Full Owner screen redesign — not implemented.
- [ ] Full Recipient screen redesign — not implemented.
- [ ] Onboarding, reader, themes, responsive and accessibility redesign — not implemented.
- [ ] UI source-only completeness review — pending.
- [ ] CI/build/test phase — explicitly prohibited until all UI work is complete and user authorizes it.

## Next implementation order

1. Refactor app entry/routing into an explicit unauthenticated entry plus mutually exclusive authenticated Owner and Recipient workspaces.
2. Move role-specific chat into each workspace and harden notification routing.
3. Redesign Owner workspace screen-by-screen.
4. Redesign Recipient workspace and protected Reader.
5. Redesign onboarding/vault reveal.
6. Implement dark and light theme systems, then responsive/accessibility polish.
7. Update this ledger after each meaningful implementation commit.

This audit records findings only; it does not represent UI implementation or visual acceptance.

## Post-audit implementation notes — 4 December 2026
The two approved Library image boards were retrieved and visually inspected. The first board is the whole-app target (cinematic dark vault, premium glass dashboards, library, reader, messaging and profile). The second board contributes only its light/white interface sections to the Light palette; its dark and onboarding sections are not used to redefine the full-app target.

Implemented since the original audit:
- Mutually exclusive Owner and Recipient shell navigation, with Owner sign-in as a distinct entry action and no in-dashboard switch out of an authenticated Owner session.
- Owner chat notification deep links are held behind Owner authentication and resume after sign-in.
- Recipient Home dashboard and role-specific Home/Library/Notifications/Profile sections.
- Owner Dashboard naming, centered Owner sign-in, passphrase reveal, improved PDF/folder card hierarchy and live Owner avatar propagation.
- Consistent Owner profile avatar in the Owner shell, Recipient identity card, chat inbox and thread.
- Pearl/cool-blue Light palette, obsidian/warm-gold Dark palette, matching 3D vault metalwork and warm liquid-glass keypad.
- Existing protected reader, PDF preparation, chat moderation and device-binding flows remain in place; this checkpoint did not change backend authorization contracts.

This remains an implementation checkpoint, not a completion declaration. Remaining work is the final source-level pass over every Owner/Recipient section and responsive/accessibility state, followed by documentation reconciliation. CI, builds, tests and APK generation remain prohibited until the entire UI/UX work is finished and the user explicitly authorizes verification.
