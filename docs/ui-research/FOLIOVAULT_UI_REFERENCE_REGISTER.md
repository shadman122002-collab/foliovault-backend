# FolioVault UI reference register

**Recorded:** 2026-12-04  
**Canonical repository:** `shadman122001/foliovault-backend`  
**Implementation branch:** `feat/light-glass-ui-rebuild`

This register identifies the approved visual references located in the user's ChatGPT Library and inspected for the Light Glass rebuild. The reference originals remain in the user's Library; this register does **not** claim that the binary image files have been committed into this repository.

## Approved reference files

| Library file | Intended use | Exclusions |
|---|---|---|
| `01-Full-App-Reference.png` | Master screen inventory and broad app structure: onboarding, access, recipient home/library, protected reader, wide dashboard, messaging, profile/settings | Its dark styling, dark glass, dark palette, and black vault visual are not a Light Mode design source |
| `02-Light-Mode-Reference.png` | Main Light Mode visual board | Only white/light screen panels are authoritative; the dark panels are excluded |
| `FolioVault_UI_Reference_Pages.pdf` | Detailed screen references: panel 14 dashboard (PDF page 21), panel 15 PDF reader (PDF page 22), panel 16 profile/settings (PDF page 23), panel 17 messaging (PDF page 24) | All dark-mode pages/panels are excluded from Light Mode styling |

## Approved visual interpretation

1. Build a fresh Light Glass identity using cool pearl, mist, ice-blue and restrained cyan.
2. Use translucent functional glass only for selected navigation, hero, and temporary controls; use high-opacity stable surfaces for data, forms, metadata and dialogs.
3. Keep the document page itself matte and readable. The reader chrome may use glass; the PDF content must not.
4. The user-approved blue luminous cube inside a lightweight glass-vault architecture is the signature vault motif. It supersedes the old heavy black/metal bank-safe imagery shown in earlier vault storyboards.
5. No screenshot, sample user, profile identity, document title, recipient, or message from a reference collage may be treated as real application data.
6. The reference imagery is a design target, not an automatically licensed production asset. Any exact image bundled later needs its own source/license review.

## Screen-to-reference mapping

| Rebuilt experience | Reference guidance | Actual data / API boundary |
|---|---|---|
| First-entry welcome and Recipient activation | Master app onboarding structure plus approved blue cube/glass vault; Light Mode material language from the light board | Activation uses the server URL and single-use code; there is no fake email/password sign-in |
| Recipient document vault | Master app's mobile home/library structure; Light Mode panel 14 for visual materials and hierarchy | Render actual local device-bound grants only |
| Owner overview and document library | Light Mode panel 14 | Metrics and rows derive only from Owner API responses |
| Protected PDF reader | Light Mode panel 15 | No share, download, print, export or FLAG_SECURE toggle; page remains matte |
| Owner profile/settings | Light Mode panel 16 | Current profile image is local-only in private app storage; no server profile endpoint is assumed |
| Messaging | Light Mode panel 17 is recorded as a future visual reference | Not implemented as a live feature: the currently inspected app API exposes no inbox/thread/message operations |
| Folder/library taxonomy | Master board only for hierarchy and information architecture | Not implemented as live CRUD: the currently inspected app API exposes no folder operations |

## Current source implementation

The new UI code lives under:

- `app/src/main/java/com/example/ui/designsystem/`
- `app/src/main/java/com/example/ui/newui/`

The old `ui/screens` and `ui/theme` files are not imported by the new `MainActivity`; they are not used as visual foundations for this rebuild. They remain in the repository until the complete new UI and the post-completion regression plan are ready.

## Verification constraint

No Gradle build, tests, lint, CI, APK build, or deployment may be run until every approved Owner and Recipient screen is implemented. Subsequent verification must be section-wise and then full CI, with the protected PDF reader and device security invariants included.


## Latest UI interaction refinements

- **Adaptive navigation:** compact windows use the floating bottom switcher; medium windows use an icon rail; expanded windows use the full side-navigation panel.
- **Recipient library:** local search filters only the actual device-bound document title, recipient label, and activation reference.
- **Owner library:** local search filters the actual server-returned title, recipient label, and private Owner note.
- **Owner activation lifecycle:** document cards show the latest server-returned activation reference/status/expiry only. The one-time plaintext activation code is shown only in its issuance dialog and is never reconstructed from metadata.
- **Protected reader:** pinch zoom can be reset to Fit page; document page stays matte.
- **Access removal:** destructive local unlink actions always explain that server-side authorization remains until the Owner revokes it and require confirmation.
- **Protected rendering:** `FLAG_SECURE` is applied synchronously from viewer state; lifecycle background/focus callbacks still veil and release the in-memory page bitmap.
- **Atmosphere:** a restrained, procedural mist/mountain/lake vector backdrop provides nature-integrated depth without bundling unlicensed photographs.


## UI data-handling refinements

- Owner passphrase rotation values use transient in-memory Compose state and are not saved into activity instance state.
- Owner PDF upload metadata (title, recipient label, Owner note, selected file name) uses transient UI state. PDF bytes are read only into memory for the existing upload flow; no temporary local PDF is created.
- Owner and Recipient library search strings are transient and are not restored from saved-instance state.
- Profile image selection and crop source remain in memory until a user confirms save; the resulting JPEG is stored in private app storage with a 512 KB cap.
- Owner session tokens and Recipient access tokens remain managed by the existing in-memory token vault; no new persistence path was added by the UI.
- The protected reader's `FLAG_SECURE` window flag is updated synchronously with Compose viewer state. Existing lifecycle/window-focus privacy-veil callbacks remain wired.


## Continuous protected-reader mapping

The approved detailed reader panel (Light Mode reference PDF page 22 / panel 15) is implemented as a vertical sequence of actual protected page images.

- No previous/next page button substitute or manual page-number navigation is used.
- The screen lists the server-reported page count and requests visible missing pages sequentially through the existing protected-page endpoint.
- `ViewerState.cachedPages` exposes the current document's existing bounded three-page in-memory LRU to Compose. It does not create a new persistent cache.
- Each page slot has its own watermarked image, loading placeholder, error message, retry action, and optional pinch zoom / Fit page control.
- Only one page fetch is active at a time. A retry action is disabled while another page fetch is in progress.
- The visible page updates the reader's current-page state. On focus loss / backgrounding, the existing privacy veil path cancels page loading and clears/recycles all cached bitmaps.
- The original `currentBitmap` and `pageError` fields remain in `ViewerState` for compatibility with existing app logic; the new reader renders from `cachedPages` and `pageErrors`.

## Authentication and feature boundaries from the latest main plan

- Recipient access is activation-code-only; it is not an account signup or social-login product.
- Owner access is server-authenticated by the Owner passphrase only.
- Do not add email/password signup, OAuth/social login, forgot password, reset email, or remember-me flows.
- Folders, favourites, Trash, cloud sync, shared-user discovery, and messaging are not server-backed in the inspected API. Do not present them as active features or populate them with sample/mock records.
