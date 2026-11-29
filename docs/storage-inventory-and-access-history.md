# FolioVault storage inventory and performance notes

**Verified on:** 2026-11-29  
**Scope:** Neon Object Storage integration and the Owner Console's bucket inventory.

## Capacity: database and PDF storage are separate

Neon's official October 2, 2026 Free-plan announcement lists **1 GB of Postgres storage per project** and **5 GB of Object Storage per project**. These are separate resources: PDF blobs in the `uploads` Object Storage bucket do not consume the Postgres database's 1 GB quota in the same way that rows and indexes do. See [Neon's Free-plan announcement](https://neon.com/blog/neon-free-plan-1-gb-per-project) and [Neon's Object Storage GA announcement](https://neon.com/blog/neon-backend-is-ga).

The Owner Console does not have access to Neon's billing/plan meter. It therefore reports byte sizes by enumerating objects visible in the current branch's bucket. For a Neon backend, the API shows 5 GB as a **Free-plan reference**, not as a live account-plan assertion. Paid plans, account-level limits, branch semantics, provider-side accounting, and any project configuration can differ. Set `OBJECT_STORAGE_QUOTA_BYTES` to a positive integer in bytes to override the reference; leave it at `0` or unset to use the provider reference when available.

## What the Owner inventory measures

The backend uses the S3-compatible `ListObjectsV2` paginator to obtain object keys, byte sizes, and last-modified timestamps. It does not download the object bodies to produce the inventory.

- `total_size_bytes` sums object sizes visible in the selected bucket/branch, across all prefixes.
- The file list shown to the owner is limited to the app's `documents/` prefix.
- Registered rows are joined to the Document metadata table so the UI can show the Owner-supplied title and recipient label.
- Untracked `documents/` objects are identified as orphans. Only those untracked document objects can be deleted through the raw storage-object endpoint.
- A registered document must be deleted through `DELETE /api/v1/owner/documents/{document_id}`, which first disables it, revokes its grants/devices and invalidates activation codes, then deletes its encrypted blob.
- This is a current-branch bucket inventory, not a provider billing meter and not a full account-wide storage report. Provider-side historical/branch accounting may not match the visible current object-byte sum.

## PDF viewer performance and confidentiality

The server uses two bounded process-memory caches:

- Watermarked page PNG cache: up to 64 MiB, 15-minute TTL; keys include document, grant, page, recipient watermark label, activation reference, and rendering settings.
- Decrypted PDF cache: up to 32 MiB, 10-minute TTL; scoped by immutable document ID and never persisted to disk by this cache.

The request's device/grant authorization dependency runs before either cache is consulted. PNG responses use `Cache-Control: no-store`; the client receives only watermarked page images, not the original PDF or the PDF encryption key. Disabling or deleting a document purges both caches. Revoking one recipient purges that recipient's watermarked page cache while leaving the shared decrypted document cache available for any other still-authorized grant.

## Access history is separate from authorization

The `access_events` table stores event snapshots such as device activation, document open, device/recipient revocation, document enable/disable, and document deletion. It does not store access tokens, private keys, PDF bytes, or request signatures. It has no foreign key to active grants/documents so the event's title/recipient snapshot can survive a document deletion.

`DELETE /api/v1/owner/access-history` removes only audit events. It does not alter recipient grants, bound devices, activation-code state, document status, or stored PDFs. The table is created by Alembic revision `0004_access_events`.

## Important release checks

1. Apply migrations through `0004_access_events` to the target database before deploying the new API.
2. Verify `GET /api/v1/owner/storage` using an authenticated Owner session.
3. Verify an orphan object's removal and confirm that the API rejects raw deletion of a registered document key.
4. Verify clearing access history leaves the active grant/device rows intact.
5. On a physical Android device, activate one grant, close/reopen the app, and open the saved vault entry. Do not re-enter the consumed activation code for that same grant.
6. Measure cold and warm PDF page navigation on the deployed backend. The cache reduces repeated blob reads/decryption, but first-time rendering still depends on server CPU and the PDF worker.

