# FolioVault Render Recovery Audit — 2026-12-24

## Scope and safety
Read-only inspection of Render workspace `My Workspace`. No Render service settings, environment values, secrets, deployments, database rows, or storage objects were changed. Secret values were not retrieved.

## Render service mapping

| Service | Branch | Repository | Docker context / Dockerfile | Latest live commit |
|---|---|---|---|---|
| `foliovault-staging-api` | `work/folio-ui-source-completion-20261209` | `shadman122002-collab/foliovault-backend` | `./backend` / `./backend/Dockerfile` | `e305d8bbe343913bbedc2bb261c9c16479b6de45` |
| `foliovault-staging-test-api` | `work/folio-ui-source-completion-20261209` | `shadman122002-collab/foliovault-backend` | `./backend` / `./backend/Dockerfile` | `e305d8bbe343913bbedc2bb261c9c16479b6de45` |
| `foliovault-api` | `feature/multi-recipient-grants` | `shadman122002-collab/foliovault-backend` | service root `backend`, Docker context `.`, Dockerfile `./Dockerfile` | `0da2b19364e85956e230f9cfe9d71f9098cf4ba5` (live); later attempted commit `ed097aba2decf012d02f3823c6337d8df5b29bd1` failed to build |

All three services have auto-deploy disabled. Both staging services currently report the same live deployment commit. The production-named service is on the older feature branch and has a failed later deploy; the prior deploy remains live.

## Impact assessment
The newly added root-level TypeScript/Vite demo server is not the Render entrypoint for either staging service: both staging services build from `backend/` using `backend/Dockerfile`. The production-named service also builds from the backend directory. Therefore, the inspected Render configurations do not deploy the root-level `server.ts` demo server. This does not prove that every backend change is harmless; it establishes the configured build contexts and branches.

Staging application logs show repeated successful `GET /api/v1/health` responses (HTTP 200). The read-only request-log query returned no 4xx or 5xx request entries for the queried seven-day window. This is not an end-to-end Owner login, PDF upload, or recipient-access acceptance test.

## Production-named service build failure
Render build logs for the failed attempts on 18 and 20 Dec show repository clone/authentication failures. The 18 Dec attempt tried to clone the former `SH55052/foliovault-backend` URL; the 20 Dec attempt tried `shadman122008/foliovault-backend`. Both failed with GitHub's non-interactive error `fatal: could not read Username for 'https://github.com': terminal prompts disabled`. The current service metadata now displays `shadman122002-collab/foliovault-backend`, but the recorded failed build logs establish that the previous deploy attempts did not have working access to their then-configured repository URL. The current repository connection has not been validated by a new build because deployment is not authorized. This is the concrete Render-side blocker; do not claim it is fixed yet.

## Environment configuration inventory
Both staging services have the expected backend configuration key names, including database, object-storage, encryption/signing, Owner bootstrap, and Owner MFA settings. The production-named service has a smaller key-name set and does not list `OWNER_MFA_ENROLLMENT_SECRET`. Values were not read or exposed.

## Restoration PR validation
Restoration PR: https://github.com/shadman122002-collab/foliovault-backend/pull/10

At code commit `4ceb32071c5a60135b292222a4efee7a4861d135`:
- Pull-request workflow run 51531386627: success.
- Push workflow run 51531377860: success.
- Backend unit/API suite, SQLite migration validation, PostgreSQL API/concurrency suite, PostgreSQL migration validation, Docker build/boot, Android lint/Robolectric/debug APK, and Android 16 security process-death job all completed successfully.
- The separate full Android 16 instrumented-test step was skipped in these runs; do not treat it as passed.

A documentation-only audit file was subsequently committed as `dd3551e6d9a251e428a4b0eb937a7e827076f494`; GitHub did not create additional workflow runs for that docs-only commit. The code-validation evidence above therefore applies to the unchanged code parent, not to a new application-code change.

## Remaining gates
1. Review and explicitly approve PR #10 before any merge. No merge has been performed.
2. Do not deploy the restoration branch to Render without separate explicit deployment approval.
3. Repair/verify the production-named service's GitHub repository connection and branch mapping only after explicit approval to change Render service configuration; validate with a controlled deploy after separate deployment approval.
4. Complete isolated staging storage round-trip and the Owner login/MFA plus Owner-upload-to-Recipient protected-page E2E gates before calling runtime recovery complete.
5. Owner login code is present in the restored FastAPI backend. Existing Argon2 password hashes cannot be reversed; do not reset credentials or alter MFA state without the approved recovery procedure and explicit authorization.
