# FolioVault — Approved Vault Visual Direction

Status: approved visual direction, based on the two user-supplied reference images in the conversation (2026-12-05).

## 1. Opalescent Vault — primary material and colour language

This is the preferred overall visual theme.

The reference depicts a premium safe with a softly translucent, milky/creamy body; frosted surfaces that partially obscure what is behind them; pearlescent reflections; restrained pink, lavender, cyan and subtle rainbow colour shifts; soft diffused illumination; and iridescent edge highlights. The material should feel creamy, smooth and luminous rather than like clear hard glass or ordinary flat glassmorphism.

Preferred terminology:
- Milky opal glass
- Pearlescent frosted acrylic
- Soft iridescence
- Frosted translucency with gentle background blur
- Creamy light diffusion
- Subtle iridescent edge highlights

Design intent: premium, soft, translucent, dreamy and futuristic. Avoid excessive gloss, harsh reflections, oversaturated rainbow effects, and generic glassmorphism.

## 2. Blue System Core — technology identity

The blue cube reference represents FolioVault's underlying system core, not the app's general surface material.

Visual characteristics:
- Transparent blue crystalline enclosure
- Intricate illuminated circuit traces and layered electronic structures
- Electric-blue luminous pathways and edges
- Geometric, engineered construction
- A dense, sophisticated computational core

The user's analogy is the central futuristic technology in the film *Ra.One*. Treat this as a visual analogy for a powerful central digital system, not as a request to reproduce film assets.

## 3. How the two directions combine

The interface and vault environment use the Opalescent Vault language: creamy translucent surfaces, soft blur, pearlescent colour, subtle iridescence and diffused light.

The central technology object uses the Blue System Core language: crystalline blue geometry, visible circuitry, luminous pathways and engineered depth.

Keep these roles distinct. Do not turn the entire interface into a blue circuit-board aesthetic, and do not turn the system core into a pink decorative safe.

## 4. Application guidance

- Vault onboarding: make the vault enclosure feel opalescent and premium; reveal the blue system core as the technology within.
- Glass surfaces and controls: use milky/frosted translucency with restrained blur and soft pearlescent tinting. Maintain text contrast and legibility.
- Lighting: prefer broad, diffused illumination and subtle edge highlights over sharp specular glare.
- Colour: keep pink/lavender/cyan iridescence restrained; reserve electric blue for the core and technology cues.
- Motion: use deliberate, controlled transitions that reinforce unlocking and system activation; avoid ornamental motion that harms usability.
- Accessibility: preserve readable contrast, stable control affordances, and reduced-motion behaviour. Blur and transparency must never obscure essential information.

## 5. Relationship to the broader UI research

This vault direction complements the existing research decisions:
- G1 Signature Glass — signature vault/authentication surfaces and controls
- G2 Soft Acrylic — menus and transient surfaces
- G3 Tinted Surface — dashboards, lists and forms
- G4 Matte Reading — PDF reading

The two vault images are specific material/identity references. They do not replace the broader cross-platform research (macOS, Windows 11, KDE Plasma, Pop!_OS and other modern interface systems), and they are not a prerequisite for continuing implementation.

## 6. Acceptance criteria

A design is aligned when:
1. The overall vault environment reads as creamy, milky, frosted, pearlescent and softly iridescent.
2. The central system object reads as a transparent blue crystalline computational core with visible circuitry.
3. The two visual roles remain distinguishable and coherent.
4. The result feels premium and futuristic without sacrificing readability, navigation clarity, accessibility or performance.
5. The implementation is evaluated against the actual user-supplied reference images, not merely against generic glassmorphism examples.

## Source provenance

The two source images were uploaded by the user in this conversation on 2026-12-05. They remain the authoritative visual references. This document records their intended interpretation; it is not a substitute for storing the original image files in the repository or reference-image library.

---

## 6. Natural-scene atmosphere integration (2026-12-05)

The zero-based Light Glass experience uses one authentic Unsplash photograph as a restrained G0 decorative layer, with the native opalescent gradient fallback:

- **Active G0 image — Banff alpine lake:** Sergey Pesterev, https://unsplash.com/photos/snow-capped-mountain-near-body-of-water-and-trees-ARCmSc41EHM. The same source is used behind the welcome, authorization reveal and Owner/Recipient workspaces at restrained opacity; the protected Reader excludes it.
- **Alternate candidate — misty evergreen forest:** Martina Nette, https://unsplash.com/photos/misty-evergreen-forest-on-a-foggy-day-uBjBr9CvNiw. Preserved in the asset manifest but not currently requested by the app.
- Both source pages identify the photographs as free to use under the Unsplash License. The license allows free commercial and non-commercial use without required attribution, while attribution is appreciated; see https://unsplash.com/license.
- The current implementation requests one public static image URL using a bounded HTTPS loader in `FolioExperienceNaturalPhoto.kt`. Encoded response size is capped at 12 MiB, the decoded bitmap is limited to a 1600-pixel maximum edge and RGB_565, and no disk cache or local file is used. It sends no FolioVault documents, tokens, device IDs, recipient labels or Owner data. The CDN still receives normal connection metadata, including the client's IP address and request headers. Crop, contrast and memory acceptance on physical devices remain pending.
- The app retains a soft pearl/cream gradient and low-opacity optical accents if the CDN image cannot load. This current delivery is CDN-backed, not a bundled first-launch-offline asset pack.

Reader pages, document rows, message content, forms and dense details remain on stable G3/G4 surfaces; nature imagery never becomes the content surface.
