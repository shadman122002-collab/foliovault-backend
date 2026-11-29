# FolioVault Backend Deployment Handoff

This is the later owner-side step. No one should paste secret values into ChatGPT or commit them to the repository.

## Deployment target

The existing `backend/render.yaml` is configured for a Render Docker Web Service with the Neon storage backend. It expects the Render service root directory to be `backend` and the Dockerfile to be `backend/Dockerfile`.

Use only a `$0` option. Render's current Free service documentation says free web services are available, but there are important limitations: instances spin down after 15 minutes idle, usage has monthly limits, and outbound bandwidth beyond the included amount can incur charges. Stop if the dashboard asks for a paid plan, payment method, or displays a charge. Do not add a payment card for this deployment.

## Environment variable names

Set these in the host's secret/environment settings. Values are not included here:

- `ENV=production`
- `STORAGE_BACKEND=neon`
- `NEON_STORAGE_BUCKET=uploads`
- `DATABASE_URL`
- `AWS_ENDPOINT_URL_S3`
- `AWS_ACCESS_KEY_ID`
- `AWS_SECRET_ACCESS_KEY`
- `AWS_REGION=us-east-2`
- `OWNER_BOOTSTRAP_SECRET` (strong one-time initial Owner Console passphrase)
- `MASTER_ENCRYPTION_KEY` (32 bytes, base64 encoded)
- `ACTIVATION_HMAC_PEPPER`
- `TOKEN_SIGNING_SECRET`

The repository's `render.yaml` already declares the relevant environment variable names and leaves secret values unsynchronized for dashboard entry. Use the existing Neon branch/bucket already created for this project; do not create another Neon project or bucket unless the owner explicitly requests it.

## After deployment

1. Confirm the Render service is still on the Free `$0` plan and no payment method or paid add-on is required.
2. Wait for deployment to complete and copy the actual HTTPS service URL from the dashboard.
3. Open `<ACTUAL_HTTPS_URL>/api/v1/health` and confirm it returns a healthy response. This checks the API/database path, not a complete storage roundtrip.
4. Provide only the public HTTPS API URL to the project maintainer. Do not share secret values.
5. The live storage path must then be exercised through the FolioVault API by uploading and viewing a test PDF; the mocked Neon adapter unit test is not a substitute for this.

Do not run a live test against real user documents. Use a harmless sample PDF with no private information.
