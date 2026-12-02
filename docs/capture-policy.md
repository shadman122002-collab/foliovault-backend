# FolioVault capture-policy enforcement

## Enforcement scope

Capture-policy state is keyed by the approved device public-key fingerprint. It is enforced by the backend, not only by Android UI. A grant/device request is denied when the registered key is temporarily or permanently restricted. Owner reset is explicit and audited.

## Escalation

1. First reliably received signed Android recording-visibility report: record a warning and report count.
2. Second report: temporarily restrict that registered key for the configured duration.
3. Third report: permanently restrict that registered key.

The temporary duration is configured on the backend with `CAPTURE_TEMPORARY_BAN_DAYS`, accepting only `3` or `7`. The code default is `3`; set `CAPTURE_TEMPORARY_BAN_DAYS=7` for one week. Configure the desired value in the backend environment before deployment.

Owner device summaries expose the report count, temporary restriction expiry and permanent restriction state. The Owner's **Reset capture restriction** action clears only capture-policy state for the approved key and writes an access-history event; it does not reset chat moderation or restore revoked grants.

## Android detection limitation

FolioVault applies Android's protected-window screenshot prevention where supported (`FLAG_SECURE`). Android does not provide a reliable app callback for every screenshot attempt on every device/version. The backend therefore counts only reports the client can reliably submit, such as supported screen-recording visibility signals. It must not claim universal screenshot-attempt detection, and it cannot detect an external camera.

## Testing and deployment

This policy is source-implemented but remains unverified until final A-to-Z validation. Do not run tests or migration validation during the current implementation freeze. Owner must configure the backend duration and Firebase/worker runtime separately; no secrets belong in Git.
