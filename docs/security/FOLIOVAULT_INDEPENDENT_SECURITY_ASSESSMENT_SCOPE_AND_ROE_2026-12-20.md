# FolioVault Independent Security Assessment — Scope and Rules of Engagement

**Prepared:** 20 December 2026
**Workstream:** WS9
**Status:** Draft for owner and assessor approval. This document is not authorization to test and does not start a penetration test.

## 1. Purpose

Obtain an independent assessment of the FolioVault Android client and its API/backend before release. The assessor must independently evaluate whether the security properties described in the product threat model hold under the agreed test conditions, identify exploitable weaknesses, document residual risk, and retest remediations.

Automated unit/integration tests and internal source review are not substitutes for this assessment.

## 2. Target environment prerequisite

Testing is restricted to a dedicated, isolated staging deployment, with a dedicated database branch and synthetic object-storage bucket. Production services, production database rows, real recipients, and production object storage are out of scope.

**No target is currently authorized.** Before scheduling, the owner and assessor must record and approve:
- staging base URL and allowed API hostnames;
- exact Android package/application ID and test-build SHA-256;
- isolated Neon project / branch identifier and object-storage bucket;
- Render service and deploy commit SHA;
- testing window and assessor source IPs;
- emergency contacts and stop-test contact;
- synthetic Owner, Recipient, and device accounts;
- synthetic PDFs with no real personal or confidential content.

The currently discovered Render services point to a legacy GitHub repository/branch, and the staging Neon default branch is archived on a legacy migration stamp. Those environment issues must be corrected and independently verified before the engagement can begin.

## 3. In-scope components

### Android application
- local data protection and secret handling;
- device-key lifecycle, attestation verification contract, and same-key recovery;
- app/API trust boundaries and certificate/transport configuration;
- session/token handling and local state after restart/reinstall;
- protected viewer, rendered-page handling, and cache/privacy controls;
- Owner and Recipient role separation.

### API/backend
- Owner authentication, MFA enrollment/confirmation/recovery, session TTL and revocation;
- activation-code issuance, expiry, single-use transitions and recipient/device binding;
- Android key-attestation challenge lifecycle and proof-of-possession checks;
- per-document ban, global device ban, recovery, and chat restrictions;
- PDF upload constraints, server-side rendering isolation, watermarking and response caching;
- storage object authorization, key separation, quota accounting and cleanup consistency;
- folder, chat, renewal and relevant audit-history authorization;
- rate limiting, request-size/time bounds, and abuse controls;
- database schema constraints, migration bridge safety, and error handling.

### Deployment/configuration
- staging-only secret boundaries and environment configuration;
- object-storage bucket privacy and API access path;
- logging, error messages, and sensitive-data redaction;
- CI/deployment artefacts and release/debug signing separation.

## 4. Explicit exclusions

Unless a separate written change order and authorization is signed, the assessor must not:
- access, enumerate, modify, export, or attempt to recover production customer data;
- run tests against production domains, production databases, or production buckets;
- perform denial-of-service, resource-exhaustion, load, stress, or uncontrolled concurrency campaigns;
- delete, overwrite, encrypt, or corrupt any real object or database record;
- attempt social engineering, phishing, impersonation, or attacks against staff or other users;
- test third-party services or infrastructure outside FolioVault's explicit authorization;
- use real personal data or upload real documents;
- publish findings, proof-of-concept evidence, screenshots, or identifying information without written approval.

## 5. Permitted assessment methods

Within the approved staging window and agreed rate limits, the assessor may perform:
- authenticated and unauthenticated application/API security review;
- role and object-authorization checks using synthetic accounts;
- input validation and error-handling review;
- session, MFA, activation, and recovery logic review;
- replay and state-transition checks against assessor-owned test fixtures;
- Android storage, inter-process, local-cache and device-key configuration review;
- static analysis and dependency/configuration review;
- safe manual verification of findings using non-destructive proof-of-concept evidence.

Any test that may mutate state must use disposable records and be agreed in the test plan first.

## 6. Safety controls and stop conditions

- Use only assessor-owned test accounts and synthetic test documents.
- Respect the approved request-rate ceiling and test window.
- Do not attempt broad scanning or high-volume traffic.
- Stop immediately on unexpected access to another account, any production hostname/data, suspected cross-tenant exposure, service instability, or accidental disclosure of real personal information.
- Preserve only the minimum evidence needed to support a finding; redact tokens, activation codes, secrets, private keys, document content and personal information.
- Notify the owner immediately of any critical finding or apparent production-data exposure.
- The owner may pause or terminate the assessment at any time.

## 7. Deliverables

The independent assessor must provide:
1. signed Rules of Engagement and final asset/scope list;
2. methodology and test-account inventory;
3. executive summary and overall risk statement;
4. findings with unique IDs, affected component, impact, reproducible evidence, severity rationale, and remediation guidance;
5. confirmation of out-of-scope boundaries and any test limitations;
6. a retest report mapping each remediated finding to retest evidence and final disposition;
7. a clear statement that no production assets or customer data were intentionally accessed.

Severity should include a reasoned impact/likelihood analysis and a CVSS vector where it is a useful fit. A numeric score does not replace the assessor's narrative.

## 8. Engagement acceptance checklist

- [ ] Staging Render services point to the canonical repository and approved commit.
- [ ] Dedicated non-production Neon branch is active, migrated and validated from its own lineage.
- [ ] Dedicated private staging bucket is isolated from production.
- [ ] Synthetic test accounts and documents are provisioned.
- [ ] Owner and assessor have signed the exact asset list and Rules of Engagement.
- [ ] Test window, rate ceiling, contacts and stop conditions are recorded.
- [ ] Data processing, confidentiality and report-sharing terms are agreed.
- [ ] Test starts only after an explicit written go-ahead from the owner.

## 9. Current status

**WS9 is PLANNED / NOT STARTED.** This is a scoping document only. No assessor has been engaged, no Rules of Engagement have been signed, and no penetration test has been run. Staging infrastructure and owner authorization remain prerequisites.
