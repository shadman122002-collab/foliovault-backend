# FolioVault — Natural Background Photo Asset Manifest

Status (current route selection, 10 Dec 2026): **bounded, RAM-only Unsplash CDN photography is used on Welcome, Owner sign-in, Recipient activation, Owner Overview/Documents and Recipient Home/Library**. Welcome uses Sergey Pesterev's Banff lake; both authentication surfaces use Martina Nette's misty evergreen forest (dedicated AUTHENTICATION scene, 0.46 alpha); Owner Overview/Documents and Recipient Home/Library use Katherina Lipatnikova's Costa Rica rainforest. Other routes use native pearl/opal/sage gradients; the protected Reader is deliberately photo-free. Source photographs are not bundled as local app resources.

FolioVault requires authentic natural-scene photography, not AI-generated scenery. These candidate images match the existing visual research: calm mist, forest layers, lake reflections, low visual complexity, and broad text-safe regions.

## Candidate 1 — Misty evergreen forest

- Photographer: Martina Nette (@dalmartina).
- Photo page: https://unsplash.com/photos/misty-evergreen-forest-on-a-foggy-day-uBjBr9CvNiw
- Subject: evergreen forest softened by fog; restrained, cool forest palette.
- Intended use: restrained secondary atmosphere for authenticated Owner Overview/Documents, with G3 content surfaces keeping document data readable.
- Source page states: free to use under the Unsplash License.
- Current UI use (2026-12-08): G0 photo atmosphere is used for Owner Overview/Documents and Recipient Home/Library only. Owner/Recipient access, messaging, device, security and profile screens use the native pearl/opal/sage gradient without the photograph; the protected Reader never loads scenery.
- CDN URL: `https://images.unsplash.com/photo-1768210837703-6fe5f5afbaa9?auto=format&fit=crop&w=1800&q=82`
- The source page identifies Martina Nette and lists the photo under the Unsplash License.

## Candidate 2 — Banff lake and mountain reflection

- Photographer: Sergey Pesterev.
- Photo page: https://unsplash.com/photos/snow-capped-mountain-near-body-of-water-and-trees-ARCmSc41EHM
- Subject: calm lake reflection, evergreen shoreline, snow-capped mountain, and soft atmospheric cloud/fog.
- Intended use: primary Welcome/role-selection landscape, where broad quiet sky and lake reflections support the opening vault scene.
- Source page states: free to use under the Unsplash License.
- Current UI use (2026-12-06): used for the Welcome role-selection scene. The welcome surface credits both natural-photo creators in the app-level photography line.

## License and provenance policy

- Official license: https://unsplash.com/license
- Unsplash states its standard license allows free use, including commercial use, without required attribution, but prohibits compiling images to create a similar or competing image service.
- Third-party rights are separate: visible people, brands/logos, artwork, private property, and other protected elements may require additional permission. Review the original downloaded file before shipping.
- FolioVault should retain creator, source page, license URL, download date, checksum, edits/crops, and intended screens in this manifest for each asset.
- Include photographer credit in an in-app credits/about surface where practical, even when not required.

## Integration gate

Current implementation uses `FolioExperienceNaturalPhoto.kt` to select one of the documented static Unsplash URLs by scene and request only the active URL over HTTPS. The Welcome scene selects the Banff lake; Owner Overview/Documents and Recipient Home/Library select the misty forest with restrained opacity over their pearl/opal/sage atmosphere. Other authenticated screens keep the native gradient without a photo; the protected Reader explicitly selects no photo. The selected response is read into a bounded in-memory buffer (12 MiB maximum), decoded to a maximum 1600-pixel dimension and RGB_565 bitmap, and never written to disk or stored in a Coil cache. The request contains only the selected static photo URL; no FolioVault document, token, device identifier, recipient label, or Owner data is included. As with any CDN request, the CDN receives normal connection metadata such as the client's IP address and request headers. The scene-specific native atmosphere remains visible if the network request or decode fails. This is not an offline-first bundled image.

## Rendering constraints

- Use a quiet tonal veil and adaptive opacity over complex scenes.
- Keep dense labels, file metadata, messages, forms, and PDF pages on stable G3/G4 surfaces.
- Do not use animated/video wallpaper or continuously changing scenery.
- Prepare compact, medium, and expanded crops with focal-point metadata.
- Benchmark image decode/memory behavior on lower-end Android devices before approval.

## Current zero-based experience implementation (2026-12-06)

- **Welcome G0 source:** Banff alpine-lake photograph by Sergey Pesterev, from the Unsplash photo page listed above.
- **Owner G0 source:** misty evergreen forest photograph by Martina Nette, from the Unsplash photo page listed above.
- **Welcome CDN URL:** `https://images.unsplash.com/photo-1510951487447-860eefb019c6?auto=format&fit=crop&w=1800&q=82`
- **Owner CDN URL:** `https://images.unsplash.com/photo-1768210837703-6fe5f5afbaa9?auto=format&fit=crop&w=1800&q=82`
- **Coverage:** the Welcome uses the Banff lake image. The misty forest is used on Owner Overview/Documents and Recipient Home/Library only. Owner/Recipient access, chat, activity, device, security and profile destinations retain native gradients without a photo. The protected Reader remains matte G4 and never requests scenery.
- **Attribution:** Welcome displays “Photography: Sergey Pesterev and Martina Nette · Unsplash”.
- **Reference-board alignment:** `RefImg/fav.jpeg` (image 09 in `refimg.zip`) is a nature-integrated glass-workspace reference, not a production asset. It informs the forest atmosphere and bounded glass-over-scene composition; its source/license are not established by the ZIP.
- **Implementation:** `FolioExperienceNaturalPhoto.kt` performs one HTTPS request without following redirects, enforces a 12 MiB encoded-response cap even when Content-Length is absent, decodes to a maximum 1600-pixel edge with RGB_565, stores the bitmap only in RAM, and recycles it when the composable is disposed. No Coil disk cache or app-file write is used.
- **Fallback:** the underlying pearl/opal gradient remains when the network, response validation or decode fails.
- **Not yet accepted:** device-level crop, contrast, memory and network review remain pending. The source photo is not bundled, so the photo itself is unavailable offline; the native fallback remains available.


## Current asset update — 2026-12-09

### Candidate 3 — Costa Rica rainforest canopy (current Owner/Recipient workspace photo)

- Photographer: Katherina Lipatnikova (@kate_lipa).
- Photo page: https://unsplash.com/photos/dense-jungle-foliage-is-illuminated-by-sunlight-imP7jI79ySo
- Subject/location: dense jungle foliage illuminated by sunlight, Manuel Antonio, Puntarenas Province, Quepos, Costa Rica.
- Publication date: 18 June 2025 (UTC).
- License statement on the source page: free to use under the Unsplash License.
- CDN URL: `https://images.unsplash.com/photo-1750209297509-fac28ff65d02?auto=format&fit=crop&w=1800&q=82`
- Current route use: Owner Overview/Documents and Recipient Home/Library only, with route-specific opacity and the page-matched sage/emerald-to-pearl gradient. The photo is bounded to the G0 atmosphere layer; G3 content stays stable and readable. Reader remains photo-free.
- Attribution recorded in `FolioExperienceNaturalPhoto.kt`: “Katherina Lipatnikova (Costa Rica rainforest) · Unsplash License”.
- The user's `RefImg/fav.jpeg` remains a design reference, not a production image. The screenshot's embedded desktop UI and unknown background-photo provenance make it unsuitable as a wallpaper asset.
- Current route photo visibility source values: Owner 0.40 alpha; Recipient 0.30 alpha. These are source parameters, not device-accepted values.
- Runtime contrast, crop/focal point, lower-end decode/memory, network and offline behavior remain pending Gate 3 acceptance.

The Welcome lake continues to use Sergey Pesterev's Banff photograph. The older Martina Nette misty-evergreen URL is no longer selected by the active route code; retain its candidate record for historical provenance only.


## 10 December 2026 — visual, adaptive, reader and accessibility refinements

- Compact windows now use a bottom horizontal navigation surface; medium windows use a bounded 132dp navigation rail; expanded windows use a full-width rail. Rail/bottom navigation uses the bounded G1 opalescent glass primitive and 48dp minimum chip targets. Short-height or separating-fold windows fall back to compact navigation; selected content remains in a single pane when a hinge leaves insufficient width for two panes.
- Owner and Recipient document libraries now support local search over returned title, Recipient label and document ID only; no remote search endpoint or unsupported folder behavior was invented.
- Owner dashboard Active grants now excludes disabled documents, revoked grants, document-banned grants and globally banned device keys. The metric remains derived from actual returned records.
- Owner and Recipient chat timelines display API-backed request status; Owner inbox displays actual conversation status and unread count. Message composers remain disabled until the request status is accepted. Manual refresh is disabled during an in-flight refresh, and refresh progress is shown without discarding existing records.
- Owner and Recipient workspace photo layers are now limited to Welcome, Owner Overview/Documents and Recipient Library. Sign-in/error, activity, messaging, profile, security, preparation, authorization reveal and protected Reader routes use the native pearl/opal/sage gradient. Protected Reader is explicitly photo-free.
- Authorization reveal now presents Recipient/document labels and the one-time vault code as full-screen typography around the procedural vault, not as a floating popup/card. The Owner reveal also avoids a floating card.
- Protected Reader G4 canvas is opaque/matte. The synchronized Lamp radial light is drawn as a restrained presentation overlay over the page workspace (maximum alpha 0.08), with no PDF bitmap mutation; the cable fully retracts to zero and the same progress drives cable, bulb and page light. Reader controls are transient per document because the truncated master source does not define persistence rules.
- Reader page changes and privacy-veil state use polite live-region semantics. The privacy veil includes an accessible “Close protected reader” action. Portrait crop now includes 48dp directional nudge buttons and a zoom slider with spoken percentage semantics, so crop positioning is not drag-only.
- Semantic text colors were darkened to meet AA against the current solid light surfaces. Source-token contrast ratios, calculated against Porcelain, Pearl, Opal, Sage, matte Reader canvas, primary/secondary/tertiary containers and surfaceVariant, have minima: Ink 9.94:1; SecondaryInk 4.58:1; MutedInk 4.80:1; CoreBlue 4.67:1; CoreBlueDeep 6.16:1; Success 5.02:1; Warning 5.42:1; Danger 5.06:1. These are token-to-solid-surface calculations, not rendered composite/photo contrast acceptance.
- Atmosphere image download now checks coroutine cancellation during bounded reads and after decode; the request remains HTTPS, redirect-disabled, 12MiB encoded cap, max 1600px edge, RGB_565 and RAM-only with a native gradient fallback.

### Current acceptance boundary

The above are source-level implementations and static calculations only. Real photo/glass composite contrast, focus order, TalkBack traversal, large font scale, touch target hit-region size, rendered window/hinge alignment, CDN behavior and low-end memory/performance still require the later approved verification phase. No build, lint, tests, CI, APK, install, deployment or migration was run.


## 10 December 2026 — latest source continuation checkpoint

- Adaptive navigation now matches the planned compact/medium/expanded composition: compact bottom glass navigation, medium 132dp rail, expanded full rail; all nav targets are declared at least 48dp. The selected detail pane is shown as a single-pane fallback when a separating hinge cannot fit both panes.
- Edge-to-edge content now applies top status-bar insets to workspace headers and full-screen scroll surfaces; bottom navigation respects the navigation-bar inset.
- Owner portrait crop can be adjusted by drag or named 48dp directional buttons; the zoom slider exposes an accessible zoom label and spoken percentage.
- Important Owner/Recipient status and error messages use polite live-region semantics. Reader page changes and privacy veil state are also announced; the privacy veil offers a named close action.
- Semantic palette values were adjusted. Current source-token contrast minima against the declared solid light surfaces: Ink 9.94:1, SecondaryInk 4.58:1, MutedInk 4.80:1, CoreBlue 4.67:1, CoreBlueDeep 6.16:1, Success 5.02:1, Warning 5.42:1, Danger 5.06:1. This is not rendered/photo-composite acceptance.
- Protected Reader no longer loads nature photography. Its G4 base is opaque/matte; Lamp page illumination is a restrained 0.08 maximum-alpha drawing overlay, does not mutate the PDF bitmap, and uses the same progress as cable/body/bulb. Cable retracts to zero. Lamp/Bedtime/zoom/break state is transient per Reader composition pending a complete user persistence rule.
- Nature imagery is restricted to Welcome, Owner Overview/Documents and Recipient Library. Other access, activity, chat, profile, security, preparation, reveal and Reader views use the native gradient. The downloader checks coroutine cancellation during reads and after bitmap decode.
- Latest static source-shape scan covered seven files: Root, Reader, 3D Portal, Theme, MainActivity, OwnerViewModel and RecipientViewModel. Balanced braces/parentheses/brackets; no duplicate or unused imports; no empty click callbacks; no TODO/FIXME/NotImplemented markers. This is not Kotlin compilation.
- Latest comparison at this checkpoint: 409 commits ahead / 0 behind `main`; merge base `0a725c339863fe0894871da14d546380b64aba87`. PR #8 remains draft and unmerged. No build, lint, tests, CI, APK, installation, deployment or migration was run. Verification freeze remains active.

### Remaining Gate 2 work

- Final per-screen review against the complete accessible user source and 29-image board, including Owner/Recipient auth, upload, details, security, profile, chat and protected Reader states.
- Review status/empty/loading/retry/stale transitions against every API operation; verify local-search behavior and adaptive navigation/fold transitions at source level.
- Review contrast on actual G0 photo/veil/G1 composites, keyboard/pointer focus, TalkBack traversal, font scaling, touch-target hit regions and reduced-motion behavior; these require rendered acceptance later.
- Review CDN/photo behavior, cache lifecycle and memory/performance on lower-tier hardware; physical tablet/foldable hinge alignment remains unverified.
- Keep the no-build/no-test/no-CI/no-APK gate active until the entire UI source milestone is complete and the user authorizes verification.


## 10 December 2026 — Recipient activation, safe-area and source-coverage follow-up

- Implemented the missing replacement RecipientActivation composable (the old activation UI had been deleted with the rejected package but no new implementation existed). The new screen handles server URL, sanitized one-time activation code, busy/error/status state, add-document mode, and back/cancel. The activation code is cleared on explicit Back and system Back; Owner passphrase and rotation secrets are also cleared when leaving their auth/security contexts.
- Reconciled all public OwnerViewModel and RecipientViewModel actions against the new Root/Reader/MainActivity call sites. All public actions now have an intentional UI or lifecycle reference, including Owner sign-out, credential cleanup, chat initiation, device policy reset, inbox return, Recipient page navigation/prefetch/retry and chat-state cleanup.
- Recipient authorization reveal now displays the intended Recipient, document and one-time vault-code labels before the automatic rotating-core/door-opening sequence. The labels are full-screen typography, not a floating card. Owner reveal also remains card-free.
- Owner and Recipient adaptive navigation is now compact bottom glass tabs, medium 132dp glass rail and expanded glass rail; each navigation target declares a 48dp minimum. Separating-fold layouts fall back to the selected detail pane if the hinge geometry cannot fit both panes.
- Added 48dp directional portrait crop controls, zoom slider semantics, polite live-region status/error messages, and safe top/bottom system-bar insets for auth, reveal, fallback, workspace and protected Reader content.
- The protected Reader no longer loads scenery; its matte canvas is opaque, the Lamp cable retracts to zero, bulb color/glow and page illumination share the same progress, and the maximum page-light overlay alpha is 0.08 to limit text-contrast impact. Reader settings remain transient because the master source does not specify persistence.
- Owner/Recipient library search remains local-only against already returned document/grant records. Owner Active grants count now excludes disabled, revoked, document-banned and globally banned records. Chat send actions require accepted request status; status and unread counts are API-derived.
- A source-level custom-composable resolution pass now finds all referenced FolioVault presentation composables defined in the new presentation/design sources, including RecipientActivation. A seven-file static source-shape scan reports balanced delimiters, no duplicate/unused imports (excluding Kotlin delegated getValue/setValue), no empty click handlers and no unfinished markers. This is not Kotlin compilation.
- No Gradle build, lint, unit/Robolectric/UI/instrumentation test, CI, APK, install, deployment or migration was run. The verification freeze remains active until the complete UI source milestone and later authorization.

## 10 December 2026 — authentication reference reconciliation

- The 29-image traceability matrix explicitly maps images 16 and 21 (forest-backed authentication compositions) to Owner sign-in and Recipient activation. That direct image mapping takes precedence over the earlier assistant-authored route decision to keep every authentication surface gradient-only.
- Added a dedicated AUTHENTICATION photo scene using Candidate 1, the misty evergreen forest photograph by Martina Nette, whose source page and Unsplash License are recorded above.
- OwnerSignIn and RecipientActivation now use that scene at 0.46 photo opacity beneath stable, readable form surfaces. The Welcome Banff scene remains reserved for the Welcome route; the Costa Rica rainforest remains the workspace photo for Owner Overview/Documents and Recipient Library.
- This is source-level reference alignment only. Composite contrast, crop/focal point, network behavior, memory and lower-end device performance remain unverified under the testing freeze.


## Current route-selection correction — 10 December 2026 (authoritative)

The older historical paragraphs above that say authentication routes are gradient-only or that Martina Nette's forest is retired are superseded. The current Compose root selects `FolioNatureScene.AUTHENTICATION` for both `OwnerSignIn` and `RecipientActivation`, with `photoAlpha = 0.46f`, matching reference images 16 and 21. Candidate 1 (Martina Nette misty evergreen forest) is therefore active on authentication routes. The current Costa Rica workspace photo remains on Owner Overview/Documents and Recipient Home/Library; the Banff photo remains on Welcome. This correction is source-traceability only, not rendered contrast/crop acceptance.


## Current active Compose photo routing — 11 December 2026 (supersedes older route/path notes)

The active presentation path is now `app/src/main/java/com/example/foliovault/presentation/FolioVaultRoot.kt` plus `app/src/main/java/com/example/foliovault/components/FolioNaturalAtmosphere.kt`. Earlier references in this manifest to `FolioExperienceNaturalPhoto.kt`, `FolioExperienceNaturalPhoto`, or the old `ui/experience` package are historical and not the current implementation path.

| Scene / route | Current source URL | Source alpha |
|---|---|---:|
| Welcome | Banff lake — Sergey Pesterev, photo ID `1510951487447-860eefb019c6` | 0.40 |
| Owner sign-in | Misty evergreen forest — Martina Nette, photo ID `1768210837703-6fe5f5afbaa9` | 0.46 |
| Recipient activation | Same misty evergreen forest | 0.46 |
| Owner Overview | Costa Rica rainforest — Katherina Lipatnikova, photo ID `1750209297509-fac28ff65d02` | 0.40 |
| Owner Library | Same Costa Rica rainforest | 0.40 |
| Recipient Library | Same Costa Rica rainforest | 0.42 |
| Owner Activity/Messages/Security/Profile | No photograph; route-specific native gradient | 0 |
| Recipient Notifications/Messages/Preparation/Add grant | No photograph; route-specific native gradient | 0 |
| Protected Reader | No photograph; matte G4 canvas | 0 |

The Welcome screen displays the in-app credit line: “Photography: Sergey Pesterev, Martina Nette and Katherina Lipatnikova · Unsplash”.

### Current delivery implementation

- `FolioNaturalPhotoBackground` in `FolioNaturalAtmosphere.kt` performs bounded HTTPS delivery with redirects disabled, a 12 MiB encoded-response cap, a 1600 px maximum decoded edge and RGB_565.
- The bitmap is held in RAM only, recycled when the composition is disposed, and never written to disk or placed in a Coil disk cache. Cancellation is checked during bounded reads and after decode.
- The Root draws the photo as G0, then draws the route-specific `PageThemeAtmosphere` gradient above it. FAV remains a separate photo + localized deep-to-soft-to-transparent gradient treatment; it is not the Milky Opalescent Vault shell.
- The native pearl/opal/sage atmosphere remains visible when the CDN request or decode fails. Photos are not bundled, so the scenic layer is not available offline; the gradient fallback is.
- No document IDs, tokens, device IDs, recipient labels or Owner profile data are included in the photo URL/request. Normal CDN connection metadata such as IP address and request headers is still exposed.

### License check

- Official Unsplash License checked on 11 December 2026: https://unsplash.com/license
- Unsplash states its standard license permits free personal and commercial use without required attribution; attribution is appreciated. Official terms also exclude rights to third-party trademarks/logos, recognizable people and other depicted copyrighted works where separate permission may be needed.
- This is a platform-license check, not a complete image-by-image legal clearance. Retain the source pages above and inspect final selected crops for third-party rights before release. The current Welcome credit line is retained even though standard-license attribution is not mandatory.
- No AI-generated image is used as a final production photograph.

### Current acceptance boundary

The photo routes, source URLs, opacity values, bounded RAM-only delivery and native fallback are confirmed by current source read-back. Gate 3 is now explicitly authorized and active; actual crop/focal-point quality, rendered photo/gradient/glass contrast, CDN behavior, lower-end memory/performance and offline user experience remain pending runtime/device evidence.


## 12 December 2026 — Liquid Glass source capture and photo boundary

The current Root now marks the combined background stack (AtmosphericBackdrop + selected licensed nature photograph + PageThemeAtmosphere) as the sole Haze source for Liquid Glass navigation. The Haze source is not applied to Owner/Recipient content, message bodies, reports, document rows or protected PDF pages. HazeInput.Sources uses ClearWhenUnavailable so removed/changed photo sources do not retain stale output after a route transition.

FAV remains the design reference at ZIP member RefImg/fav.jpeg, not a production wallpaper. Production photos remain the separately recorded Unsplash assets above. The Liquid Glass effect samples the active background composition but does not merge the FAV reference image into the Milky Opal shell. The protected Reader remains photo-free and matte.

The Haze source-backed implementation uses Haze 2.2.0 Glass with the balanced default performance mode, limited to navigation and functional message headers. Older Android fallbacks may use a translucent scrim or approximate blur. No build, image-crop, composite-contrast, GPU, frame-time or offline behavior check was run.


## 12 December 2026 — active FAV and Liquid Glass boundary

- FAV Natural-Scene Gradient is a separate G0 atmosphere: authentic nature photo + matching soft/localized gradient/veil. It is not the Milky Opal Vault shell and does not replace the Liquid Glass Mother Theme.
- Liquid Glass is the Mother Theme for bounded navigation and selected controls; current Android implementation uses Haze 2.2.0 source-backed Glass over the explicit atmospheric/photo/gradient Haze source. The protected Reader and sensitive content are excluded.
- The 29-image ZIP is reference material. `RefImg/fav.jpeg` is itself a screenshot of an interface over forest scenery and its embedded photo provenance is not established; do not ship that screenshot as a wallpaper. The current production photo assets are the separately sourced Unsplash photographs enumerated above.
- Current delivery remains bounded HTTPS, no redirects, 12 MiB encoded cap, 1600 px maximum edge, RGB_565, RAM-only with cancellation/recycling and native gradient fallback. Network reachability, source-page attribution metadata, actual crops, visual contrast, lower-tier memory/frame performance and offline fallback remain Gate 3 acceptance items.
- The static URLs are ordinary Unsplash CDN image URLs rather than a live Unsplash API client. Standard Unsplash License states free commercial use without mandatory attribution; third-party rights in depicted people/property/logos/artwork must still be checked, and the in-app credit line remains present. Unsplash API-specific use would additionally require hotlinking returned API URLs and photographer/Unsplash attribution.
