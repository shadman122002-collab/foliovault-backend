# FolioVault — Natural Background Photo Asset Manifest

Status: **wired into the Android atmosphere through Coil Compose and the public Unsplash CDN**, with the native pearl/opal gradient as an offline/error fallback. The source photographs are not bundled as local app resources yet.

FolioVault requires authentic natural-scene photography, not AI-generated scenery. These candidate images match the existing visual research: calm mist, forest layers, lake reflections, low visual complexity, and broad text-safe regions.

## Candidate 1 — Misty evergreen forest

- Photographer: Martina Nette (@dalmartina).
- Photo page: https://unsplash.com/photos/misty-evergreen-forest-on-a-foggy-day-uBjBr9CvNiw
- Subject: evergreen forest softened by fog; restrained, cool forest palette.
- Intended use: primary atmospheric backdrop for vault welcome / onboarding, with a sufficiently opaque overlay behind controls.
- Source page states: free to use under the Unsplash License.
- Current UI use: loaded as the vault welcome / atmospheric scene through the Unsplash image CDN. The source page identifies Martina Nette and lists the photo under the Unsplash License. Local bundling, checksum and offline-first delivery remain optional follow-up improvements.

## Candidate 2 — Banff lake and mountain reflection

- Photographer: Sergey Pesterev.
- Photo page: https://unsplash.com/photos/snow-capped-mountain-near-body-of-water-and-trees-ARCmSc41EHM
- Subject: calm lake reflection, evergreen shoreline, snow-capped mountain, and soft atmospheric cloud/fog.
- Intended use: secondary landscape variant for a restrained welcome or selected dashboard atmosphere; avoid placing dense content directly over the image.
- Source page states: free to use under the Unsplash License.
- Current UI use: loaded as the alternate atmospheric scene through the Unsplash image CDN. The source page identifies Sergey Pesterev and lists the photo under the Unsplash License. Local bundling, checksum and offline-first delivery remain optional follow-up improvements.

## License and provenance policy

- Official license: https://unsplash.com/license
- Unsplash states its standard license allows free use, including commercial use, without required attribution, but prohibits compiling images to create a similar or competing image service.
- Third-party rights are separate: visible people, brands/logos, artwork, private property, and other protected elements may require additional permission. Review the original downloaded file before shipping.
- FolioVault should retain creator, source page, license URL, download date, checksum, edits/crops, and intended screens in this manifest for each asset.
- Include photographer credit in an in-app credits/about surface where practical, even when not required.

## Integration gate

Current implementation uses Coil Compose to request the two exact photo URLs from Unsplash's CDN. The decorative request contains only the static photo URL; no FolioVault document, token, device identifier, recipient label, or Owner data is included. As with any CDN request, the CDN receives normal connection metadata such as the client's IP address and request headers. The UI preserves a non-photo gradient fallback when the network or image source is unavailable. If a fully offline first-launch experience is required, bundle verified local WebP derivatives in a separate asset commit and remove the CDN request.

## Rendering constraints

- Use a quiet tonal veil and adaptive opacity over complex scenes.
- Keep dense labels, file metadata, messages, forms, and PDF pages on stable G3/G4 surfaces.
- Do not use animated/video wallpaper or continuously changing scenery.
- Prepare compact, medium, and expanded crops with focal-point metadata.
- Benchmark image decode/memory behavior on lower-end Android devices before approval.

## Implemented use in Android (2026-12-05; current ui.v2 path)

- The current implementation is in `app/src/main/java/com/example/ui/v2/FolioVaultAppRoot.kt`, not the superseded `FolioVaultAtmosphereScene` abstraction.
- **Vault welcome:** Banff alpine-lake photograph, loaded from the static Unsplash CDN URL:
  `https://images.unsplash.com/photo-1510951487447-860eefb019c6?auto=format&fit=crop&w=1800&q=82`
  Image alpha is 0.54 with a pearl/cream vertical veil.
- **Owner/Recipient workspace and authorization reveal:** misty evergreen forest photograph, loaded from:
  `https://images.unsplash.com/photo-1768210837703-6fe5f5afbaa9?auto=format&fit=crop&w=1800&q=82`
  Image alpha is 0.20 with a stronger pearl/cream veil.
- **Protected PDF reader:** the nature-image layer is omitted while the reader is open; pages remain on the separate matte reading surface.
- Coil Compose 2.7.0 is already present in the version catalog and the existing INTERNET permission is used. Only static public photo URLs are requested; no document bytes, document IDs, tokens, device IDs, recipient labels or Owner profile data are included in the image request.
- The native pearl/cream G0 gradient and ambient opal light remain underneath as fallback if the network image fails. Images are decorative and have no accessibility announcement.
- This is **CDN-backed**, not a bundled first-launch-offline asset implementation. CDN requests still carry normal connection metadata, including IP address and request headers. Preserve this boundary if image delivery is later changed.
