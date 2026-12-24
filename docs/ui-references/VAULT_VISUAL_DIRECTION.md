# FolioVault — Approved Vault Visual Direction

Status: approved visual direction based on the two user-supplied reference images and the governing FolioVault project specification.

## 1. Outer environment — Milky Opalescent Vault

Milky Opal is the dedicated vault-shell material, not the app-wide Mother Theme. The app-wide Mother Theme is Liquid Glass, which is a distinct translucent/refraction/backdrop-aware material system for bounded navigation and selected controls.

- Softly translucent, milky/creamy pearl and opal body.
- Frosted surfaces that gently diffuse and partially obscure the scene behind them.
- Pearlescent reflections with restrained pink/rose, lavender and cyan; very subtle spectral/rainbow shift.
- Broad diffused illumination and delicate iridescent edge highlights.
- Pale ceramic or satin structural details.
- Premium, soft, luminous and futuristic rather than clear hard glass, industrial iron, or generic glassmorphism.

Preferred terminology:
- Milky opal glass
- Pearlescent frosted acrylic
- Soft iridescence
- Frosted translucency
- Creamy light diffusion
- Subtle iridescent edge highlights

Avoid excessive gloss, harsh specular glare, saturated rainbow effects, nested glass-on-glass, and blur used merely as decoration. Text, controls and security status must remain legible.

## 2. Inner technology — Blue System Core

The blue cube is the underlying technology identity, not the app's general surface material.

- Transparent blue crystalline enclosure.
- Layered engineered geometry and readable circuit pathways.
- Controlled electric-blue/cyan illumination.
- Precise, dense computational construction and depth.

The user's Ra.One analogy describes the central futuristic technology concept; it is not permission to reproduce film assets.

## 3. How the two identities combine

The outer vault and interface use the Opalescent Vault language. The central technology object uses the Blue System Core language. Keep these roles distinct:
- Do not turn the entire interface into a blue circuit-board aesthetic.
- Do not turn the system core into a pink decorative object.
- Do not use the outer opal material as a substitute for stable information surfaces.
- Do not let either visual identity obscure actual authorization state.

A warm champagne/gold authorization cue may appear only after the existing server-backed Owner session or Recipient activation state confirms authorization. Motion must not imply success early.

## 4. Application material hierarchy

| Role | FolioVault treatment | Appropriate use | Prohibited use |
|---|---|---|---|
| G0 | Authentic nature photograph or quiet pearl/opal gradient with controlled veil | Welcome/onboarding and limited peripheral workspace atmosphere | Busy imagery behind small text, animated wallpaper, information content |
| G1 | Liquid Glass: source-backed background sampling/blur with stable tint, bounded reflections and readable controls | Primary navigation, selected high-level controls, small Reader control group | Dense lists, full dashboard panels, nested glass-on-glass, protected PDF pixels |
| G2 | More opaque transient acrylic cue | Dialogs, menus, popovers and short action surfaces | Dense forms, long-lived content or inadequate contrast |
| G3 | Stable mostly opaque porcelain/tinted content surface | Document rows, metadata, forms, messages, settings, security and status | Applying blur to every content card |
| G4 | Matte low-distraction reading canvas | Protected PDF pages | Blur, reflections, texture, translucency, scenery or decorative overlays on page pixels |

Android Compose `Modifier.blur` blurs the composable's own rendered layer; it does not automatically produce backdrop blur of the content behind a glass card. Current Android G1 navigation uses Haze 2.2.0 source-backed Glass over the explicitly scoped natural-photo/gradient atmosphere. This is an Android implementation with fallbacks, not Apple-native Liquid Glass or pixel-identical cross-OS rendering. Do not claim physically simulated 2D refraction or place protected document content in the Haze source.

## 5. Current source implementation (2026-12-06)

### Procedural vault
- The current replacement `FolioDigitalVault3D.kt` builds the procedural SceneView/Filament vault scene; the older `FolioExperienceVaultPortal.kt` path is historical.
- The outer structure uses milky pearl/opalescent materials and pale structural rails.
- The inner technology object uses layered blue/cyan crystalline geometry and circuit traces.
- The portal includes radial lock geometry, pins, hinges and a translucent hinged door.
- The Welcome scene performs a controlled camera approach; interaction/orbit is enabled only after the approach settles.
- The authorization reveal is tied to actual Owner/Recipient ViewModel state. The portal is presentation only; it does not grant access.
- Reduced-motion preference snaps camera and reveal transitions to their truthful target state.

### Functional surfaces
- Current material boundaries are authored in the replacement `com.example.foliovault` presentation/design sources; the old `FolioVaultExperienceSurfaces.kt` path is historical.
- G1 uses milky translucent porcelain, directional sheen and restrained pearlescent edge treatment.
- G2 uses a more opaque porcelain/acrylic treatment for transient dialogs, menus and popovers.
- G3 remains stable and mostly opaque for information.
- G4 remains matte and is used by the protected PDF Reader.
- Android navigation currently uses Haze 2.2.0 source-backed Glass (`GlassStyle.regular`) with configured blur, adaptive depth and edge refraction on its full Glass renderer; supported fallbacks can simplify or omit refraction/chromatic aberration. The experimental Android 17 native `Backdrop` path is not enabled. This is not native Apple Liquid Glass or Windows Mica/Acrylic and does not promise pixel parity or physical water simulation.

### Natural-scene atmosphere
- Welcome uses the Banff alpine-lake photograph by Sergey Pesterev.
- Owner and Recipient access/workspace routes use the misty evergreen forest photograph by Martina Nette at restrained, route-specific opacity, with pearl/opal/sage gradient combinations underneath.
- Message, security and profile routes reduce the photo contribution so G3 information surfaces remain visually dominant.
- Protected Reader does not load a nature photograph and remains matte G4.
- `RefImg/fav.jpeg` (reference-board image 09) informs the nature-integrated glass-workspace composition only; it is not shipped as an asset because the ZIP does not establish its provenance/license.
- The photo loader is bounded HTTPS, does not follow redirects, caps encoded response size at 12 MiB, limits the decoded edge to 1600 px, uses RGB_565, keeps the bitmap in RAM only, and does not use disk cache.
- The underlying pearl/opal gradient remains as the fallback. The images are CDN-backed rather than bundled; the photograph itself is therefore not available offline.
- Source pages, creator names and Unsplash license references are recorded in `NATURAL_PHOTO_ASSET_MANIFEST.md`. The ZIP reference photographs are not production assets unless individually licensed and recorded.

## 6. Cross-platform design influence

- Apple HIG/Liquid Glass: functional glass for navigation and controls, distinct from content.
- Windows Fluent 2: transient acrylic-like surfaces separated from durable content surfaces.
- KDE Plasma: task-focused grouping and simple-by-default organization.
- System76 COSMIC: modular larger-window workspace and coherent theming.
- GNOME: clear purpose per view, predictable navigation and restrained complexity.
- Android adaptive guidance: window-size and fold-posture-aware navigation and panes.
- WCAG 2.2 AA and Android accessibility guidance: contrast, labels, touch targets, font scaling, focus and reduced motion.

These are research influences, not copies of the referenced operating systems.

## 7. Acceptance criteria and current status

A design is aligned when:
1. The outer vault reads as creamy, milky, frosted, pearlescent and softly iridescent.
2. The central system object reads as transparent blue crystalline computational technology with visible circuitry.
3. The two roles remain distinguishable.
4. The material hierarchy protects readability and PDF fidelity.
5. Navigation, authorization and motion remain truthful and accessible.
6. The implementation is reviewed against the actual user-supplied reference images.

The current source implements the intended visual architecture, but no rendered screenshot, visual comparison, build, performance measurement, accessibility run, or physical-device acceptance has been performed. Source-level implementation must not be reported as visual/runtime acceptance.

## 8. Source provenance

The two reference images were supplied by the user and are the authoritative vault identity references. The 29-image `refimg.zip` is a broader visual-research collection, not a licensed asset pack. The user-authored `Pasted text(2).txt` is truncated; only its visible instructions are authoritative and missing details must not be invented.


## 9. FAVIMG composition update — 2026-12-09

The user's `RefImg/fav.jpeg` reference is a rainforest desktop-workspace screenshot: full-bleed tropical forest, an emerald/green gradient veil and a translucent glass application surface. Apply the composition principle, not the screenshot pixels or its desktop UI.

For the Light Mode-only FolioVault experience:
- Use the separately sourced Costa Rica rainforest photograph by Katherina Lipatnikova on Owner Overview/Documents and Recipient Home/Library.
- Blend it with the route-specific pale sage/pearl gradient and the existing bounded G1 milky glass treatment; do not copy the reference's dark desktop palette.
- Keep Owner/Recipient access, messages, activity, profile, devices and security on their individual page gradients unless the route map explicitly assigns a photo.
- Keep dense document rows, messages, metadata and forms on stable G3 surfaces.
- Keep protected PDF pages on matte G4 with no photo, blur or tint.
- Preserve the Blue System Core as the separate technology identity; do not turn every page green or let the forest scene replace the vault/core identity.

The current photo URL and provenance are recorded in `NATURAL_PHOTO_ASSET_MANIFEST.md`. Source opacity/gradient values are provisional until rendered comparison and device acceptance.


## 12 December 2026 — controlling design hierarchy and current source

1. **Mother Theme — Liquid Glass:** bounded glass navigation/control surfaces sample only the explicitly scoped atmospheric/photo/gradient background. The active Android navigation uses Haze 2.2.0 Glass; it is not a claim of native Apple/Windows rendering parity.
2. **FAV Natural-Scene Gradient:** authentic nature photography plus a scene-matched, localized gradient/veil. `RefImg/fav.jpeg` is a reference screenshot/composition, not a production wallpaper asset. The current production background photos are separately listed in the Natural Photo Asset Manifest.
3. **Milky Opal Vault Shell:** creamy pearl/frosted/iridescent material is reserved for the 3D vault enclosure and selected shell details; do not make this the Mother Theme.
4. **Blue System Core:** the separate cyan/blue crystalline technology object inside the vault.
5. **Stable information surfaces:** G3 content surfaces and the opaque G4 protected Reader remain outside Haze capture; no blur/reflection on PDF pixels.

Current source paths: `app/src/main/java/com/example/foliovault/components/FolioDigitalVault3D.kt`, `components/FolioNaturalAtmosphere.kt`, `design/FolioVaultTheme.kt`, and `presentation/FolioVaultRoot.kt`. Earlier `FolioExperience*` paths in this document are historical. Gate 3 visual/runtime acceptance is active by explicit 12 December authorization; rendered colour/crop, GPU/frame-time and real-device results remain pending until evidenced in CI/device artifacts.
