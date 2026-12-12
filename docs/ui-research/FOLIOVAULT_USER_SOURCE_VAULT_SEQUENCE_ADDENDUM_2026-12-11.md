# FolioVault — User-Source Vault Sequence Addendum

**Date:** 11 December 2026  
**Scope:** Reconcile the user's explicit vault-entry direction with the supplied visual references and the active replacement UI source.

## 1. Authoritative visual sources

- `FolioVault Design References/02-Light-Mode-Reference.png` and its extracted counterpart `Original_Reference_Board_2_Light_Sections.png` contain the light-mode app board. Its top row is a separate five-stage cinematic vault-entry sequence.
- `FolioVault_Extracted_UI_References.zip` contains five individual crops from that sequence: brand splash, distant vault, vault approach, full vault opening and welcome entry. Each was opened individually during this review.
- `refimg.zip` supplies the separate 29-image reference set. Its `RefImg/fav.jpeg` is the FAV nature/glass reference. Historical analysis documents disagree on its numeric image index (09 vs 19); always identify it by the exact filename `RefImg/fav.jpeg`, not by index.
- The 29-image analysis maps the pearl enclosure, futuristic lab/corridor, blue crystalline core, iris/aperture, natural glass, authentication, dashboard, library, Reader, profile and messaging references to their FolioVault components.

## 2. Decision reconciliation

The user's latest explicit direction is a futuristic, cyber-forensic vault with an immersive entry: distant-to-near camera approach, clear identity/access-code reveal, a visible light response, and a convincing door-opening sequence.

Liquid Glass is the application's Mother Theme; the material system is independent of the app's colour-mode policy. The cinematic vault-entry scene may use localized darker titanium/metal contrast and warm interior light. This is a localized scene treatment, not a global theme or colour-mode decision.

An earlier assistant-authored research brief broadly rejected a hinged/radial vault door. That blanket restriction is superseded to the extent that it prevents following the user's supplied vault-entry board. The design must still avoid an antique, rusty, bulky bank safe, oversized combination wheel, exposed retro gears or military-bunker styling. Translate the reference as a precise modern digital vault: pearl/opal outer architecture, satin-titanium radial door, concentric lock/data rings, radial pins and hinge barrels, a layered Blue System Core, clean forensic-compute/server geometry, cool fill light and a restrained warm authorization glow.

This is a focused correction to the vault component only. It does not reverse the zero-reuse rule for old screens, layouts, navigation or component compositions.

## 3. Required sequence

1. Brand identity/splash introduces FolioVault and the secure digital chamber.
2. The distant inactive vault is visible while the user enters the HTTPS server address.
3. Only after a real successful service-health response does the camera approach the vault. The approach respects Android's disabled-animation/reduced-motion setting.
4. The user chooses exactly one role (Owner or Recipient) and completes the real authentication/activation flow.
5. After successful authorization only, show the relevant identity and (for Recipient activation) the one-time access code as full-screen typography before the lock sequence. Do not use a floating popup/card.
6. The hinged radial door swings away while the inner iris retracts. Warm point-light intensity and core glow rise with the same authorized opening progress.
7. Reveal only real, authorized Owner/Recipient content. The animation never substitutes for server authorization and never displays fake folders/documents.

## 4. Current source implementation — 11 December

Working branch: `work/folio-ui-source-completion-20261209`.

- `FolioVaultRoot.kt` already has the distant-vault Welcome flow. It keeps the server URL/health stage in front of the inactive scene and animates `cameraApproach` over 2.6 seconds only after `ownerState.serviceHealth != null`. If system animations are disabled, the camera resolves immediately.
- `FolioVaultAuthorizedReveal` already displays the identity/document/access-code labels before opening: 1.05-second readable hold, 2.1-second opening animation and 420 ms settle. Owner reveal follows authenticated state plus successful document hydration; Recipient reveal follows successful first activation and uses the actual authorization reveal code.
- On 11 December, `FolioDigitalVault3D.kt` was upgraded to follow the supplied cinematic vault-door reference more closely. Commit: `4eb716a100f3c4d8268344499ded4e3091817b05`.
- The current procedural scene has a left-hinged satin-titanium circular door; concentric pearl/cyan/rose-metal lock rings; 12 radial pins; three hinge barrels; the existing inner segmented iris; the Blue System Core; and two Filament point lights. The cool fill defines the pearl architecture. The warm core light rises from 2,800 to 17,800 intensity units as opening progress moves from 0 to 1; the warm core sphere/ring also expands. The door swings through 96 degrees on the same authorized progress value.
- The outer chamber remains pearl/opal, with server/data-bay geometry. No external 3D model or AI-generated production image was added.

## 5. Acceptance still outstanding

This is a source implementation, not a visual acceptance result. After the full UI source milestone:
- render the five-stage sequence on compact phone and expanded/tablet windows;
- compare camera framing, door silhouette, radial lock details, hinge motion, inner iris, Blue Core and warm light against the supplied reference;
- confirm the code/identity remains visible before the door moves and is sourced only from real authorization state;
- verify door/iris geometry does not clip, intersect or obscure the core unexpectedly;
- verify reduced-motion behavior and no false authorization;
- measure frame time, GPU load, overdraw and thermal behavior on representative lower-tier Android hardware;
- record screenshots and exact acceptance evidence.

No build, compile, lint, test, CI, APK, emulator render, screenshot, GPU profiling, installation, deployment or migration was run for this source change. The UI-first verification freeze remains active.


## 6. Fixed-server configuration versus the required URL-entry stage — unresolved

The sequence above explicitly says: “The distant inactive vault is visible while the user enters the HTTPS server address.” The current source does **not** implement that action:

- `WelcomeVault` currently displays service-health/loading/failure and Retry states, then moves the camera after a real successful health response. It does not render a server URL field.
- `OwnerViewModel` and `RecipientViewModel` load the persisted server URL but expose no active URL-edit action.
- `VaultRepository.loadSavedServerUrl()` forces `DEFAULT_PLACEHOLDER_URL`; `saveServerUrl(url)` also persists the constant rather than its argument; `loadBindings()` migrates all local binding URLs back to the fixed host. The repository comment explicitly identifies the API host as application configuration, not a user-editable Owner setting.

Accordingly, the current experience is a **fixed application-configured server health stage**, not a user-entered HTTPS URL stage. This mismatch remains open and must be resolved before claiming the five-stage Welcome/vault sequence is complete. Do not add a decorative URL input, silently send credentials to an arbitrary host, or bypass the HTTPS validation and binding/server isolation rules. A real editable URL feature would require a reviewed persistence and per-server binding migration/recovery contract. No such change was made in this continuation.



---

## 7. Superseding correction — Welcome HTTPS origin entry is now source-implemented

**This section supersedes the earlier Section 6 statement that the current source still uses a fixed server URL and lacks a URL-entry stage.** That earlier wording was valid for an intermediate branch checkpoint but is stale against the current source.

The live replacement presentation now implements the required server-origin stage:
- `FolioVaultRoot.kt` renders the tagged HTTPS server-origin field `welcome-server-url`, explicit **Connect to vault** action, inline validation/health error state, URI keyboard Go action and **Change server URL** return action.
- Owner's `updateServerUrlDraft`, `connectToServer` and `reopenServerSettings` actions own URL editing, HTTPS-origin validation and the health-confirmed camera/role gate. Root passes the verified selected origin to Recipient for future activation.
- The Repository reads the persisted URL, saves the validated URL argument, and leaves existing persisted grants' individual `binding.serverUrl` untouched. A selected endpoint change applies to Owner operations and new Recipient activation; existing grants continue on their issuing origin.
- The URL validation source accepts remote HTTPS and only explicitly permitted local-development HTTP hosts. It rejects embedded credentials/userinfo, query, fragment, non-root API path and invalid port.
- Owner server switching detaches the in-memory old-origin Owner token for best-effort logout, clears host-scoped authenticated state and rejects changes while an upload or tracked Owner operation is in flight.

Relevant source commits recorded in the Master Work Record:
- `ce38059970545326d470a7087ccaf25d8cb59655` and `784b390f83480799d95f10876fa3b9eb1b79a475` — URL persistence/validation and preserve per-grant endpoint.
- `2d3bb1e874f9e76693eab8337fd8c095db2eb7db` — Owner session host-switch handling.
- `0ce963761b4840eee2a8b8e77529a3da764fdf1c` and `4ce5d995740f4c6c30567d30c7b8336bd91ed20d` — explicit Owner connection state/startup ordering.
- `369198410af716e580b3822b1137e214dec9f1c6` — Recipient selected URL used only for future activation; existing grant origins retained.
- `787adcd22be9859d74845e7d8b56db1e199ab9d9` — Welcome HTTPS URL entry, Connect/Change controls and camera health gate.
- `a597624205217b2b5e89c5d80b3c1c36eebfa4cf` — URL validation test source (not executed).

### Remaining acceptance

This is source implementation/read-back, not runtime verification. Two live server origins have not been tested. URL persistence across process death, health failure/retry, Owner session switch during server change, active-upload/in-flight request blocking, and Recipient activation on a second origin remain runtime/staging acceptance items. The existing 24h Recipient grants must continue to use their recorded `binding.serverUrl`, and no host switch may rewrite/migrate those grants implicitly.

No URL test, build, lint, CI, emulator screenshot, APK or staging/server request was executed during this source correction. Gate 2 remains open; Gate 3 stays frozen.
