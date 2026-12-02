# FolioVault notification worker deployment

The access-expiry schedule is stored in PostgreSQL. It does not depend on the recipient's Android app remaining open.

## Background worker

Configure a separate Render Background Worker using the same repository and backend environment as the staging API:

- Root directory: `backend`
- Build command: `pip install -r requirements.txt`
- Start command: `python -m app.notification_worker`
- Database: same staging `DATABASE_URL` as the API
- Storage/master-key settings: same backend settings needed by the API
- Firebase: `FCM_PROJECT_ID` and `FCM_SERVICE_ACCOUNT_JSON` as private environment secrets

Never put the service-account JSON, private key, database URL or encryption keys in Git, build logs, screenshots or client app resources.

## Scheduled events

On activation and each Owner-approved renewal, the API writes durable jobs for:

- 10 minutes before the current access expiry
- 5 minutes before the current access expiry
- At access expiry

Jobs are keyed by device + exact expiry + event type. When access is renewed, old jobs are cancelled by the worker's expected-expiry check; new jobs are scheduled for the new expiry. After the expiry event, a daily reminder is scheduled and continued while the grant/device remains active but expired.

On startup, the worker backfills schedules for existing active device grants so users bound before migration also receive expiry events. Android refreshes FCM registration on token rotation using a fresh device-key challenge for each saved grant; this refresh does not issue or extend a document access token. It creates the in-app notification first and uses FCM for Android system delivery. FCM delivery can be retried without duplicating the in-app notification. A revoked grant/device or disabled/deleted document cancels pending jobs.

## Owner setup still required

A Firebase project with Android app registration and the matching `google-services.json` is needed for the Android client. The service-account JSON must be created with least-privilege Firebase Messaging permissions and supplied only through the server's secret environment configuration. The Render Background Worker itself must be created/configured in the Owner's Render account; this repository cannot provision that cloud service from code. **Do not create a paid worker without explicit Owner approval.** If the current account has no suitable no-cost always-on worker, keep app-closed scheduled push marked BLOCKED rather than incurring a charge or relying on a PC left running.
