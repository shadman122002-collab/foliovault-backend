# FolioVault — Natural Background Photo Asset Manifest

Status: source candidates researched; **not yet downloaded, bundled, or shipped**.

FolioVault requires authentic natural-scene photography, not AI-generated scenery. These candidate images match the existing visual research: calm mist, forest layers, lake reflections, low visual complexity, and broad text-safe regions.

## Candidate 1 — Misty evergreen forest

- Photographer: Martina Nette (@dalmartina).
- Photo page: https://unsplash.com/photos/misty-evergreen-forest-on-a-foggy-day-uBjBr9CvNiw
- Subject: evergreen forest softened by fog; restrained, cool forest palette.
- Intended use: primary atmospheric backdrop for vault welcome / onboarding, with a sufficiently opaque overlay behind controls.
- Source page states: free to use under the Unsplash License.
- Status: candidate only. Original binary not yet obtained; checksum, final crop, dimensions, and original-file rights review are pending.

## Candidate 2 — Banff lake and mountain reflection

- Photographer: Sergey Pesterev.
- Photo page: https://unsplash.com/photos/snow-capped-mountain-near-body-of-water-and-trees-ARCmSc41EHM
- Subject: calm lake reflection, evergreen shoreline, snow-capped mountain, and soft atmospheric cloud/fog.
- Intended use: secondary landscape variant for a restrained welcome or selected dashboard atmosphere; avoid placing dense content directly over the image.
- Source page states: free to use under the Unsplash License.
- Status: candidate only. Original binary not yet obtained; checksum, final crop, dimensions, and original-file rights review are pending.

## License and provenance policy

- Official license: https://unsplash.com/license
- Unsplash states its standard license allows free use, including commercial use, without required attribution, but prohibits compiling images to create a similar or competing image service.
- Third-party rights are separate: visible people, brands/logos, artwork, private property, and other protected elements may require additional permission. Review the original downloaded file before shipping.
- FolioVault should retain creator, source page, license URL, download date, checksum, edits/crops, and intended screens in this manifest for each asset.
- Include photographer credit in an in-app credits/about surface where practical, even when not required.

## Integration gate

Do not treat either candidate as a shipped asset until the original file is downloaded from its source page, checked for third-party rights, resized/compressed for Android, hashed, and committed under the app's local drawable assets with this manifest updated. Do not hotlink the Unsplash CDN as the production background.

## Rendering constraints

- Use a quiet tonal veil and adaptive opacity over complex scenes.
- Keep dense labels, file metadata, messages, forms, and PDF pages on stable G3/G4 surfaces.
- Do not use animated/video wallpaper or continuously changing scenery.
- Prepare compact, medium, and expanded crops with focal-point metadata.
- Benchmark image decode/memory behavior on lower-end Android devices before approval.