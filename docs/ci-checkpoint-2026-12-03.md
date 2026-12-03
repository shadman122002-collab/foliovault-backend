# CI checkpoint — 3 December 2026

Repository: `shadman122001/foliovault-backend`  
Branch: `ui-first-messenger-profile-20261201`  
PR #7 remains Draft/Open/Unmerged.

## Completed automatic runs

The two unintended push-triggered Final A-to-Z runs have both reached terminal failure:

- Run [46959086718](https://github.com/shadman122001/foliovault-backend/actions/runs/46959086718), source commit `688eb2626b5111c4497f5cdb649241e56ccfd962`.
- Run [46959236046](https://github.com/shadman122001/foliovault-backend/actions/runs/46959236046), source commit `13374d3e24edde1d097fc1cea50daf2e47bdefc0`.

Both runs report the same blockers:

### Backend
- 85 tests passed; 3 async tests failed because the CI environment did not load an async pytest plugin.
- The failing tests are in `tests/test_pdf_preparation.py`: retry after failed page, bounded retry budget, and cancellation propagation.
- Pytest reported that async functions are unsupported and suggested installing/configuring `pytest-asyncio` or an equivalent plugin.
- Dependency audit and Bandit completed successfully.
- PostgreSQL and SQLite migration validation were skipped because the backend test step failed.

### Android
The debug APK did not assemble. Kotlin compilation reported:
- `ActivationScreen.kt:287`: `forEach` unresolved on an `Any` receiver; lambda key type could not be inferred; a Composable call was outside a valid Composable context.
- `ChatInboxScreen.kt:8`: imports are not at the beginning of the file.
- `ChatInboxScreen.kt:142`: `PersistedDeviceBinding.grantId` unresolved.
- `ChatInboxScreen.kt:427`: `role` unresolved.
- `CommonComponents.kt:138`: `Box` unresolved.
- `ProtectedPageViewerScreen.kt:103,117`: `width` unresolved.

Because compilation failed, APK verification, artifact upload, and Android unit-test validation were skipped. No APK artifact is claimed.

## Workflow correction

The Final A-to-Z workflow now uses only manual `workflow_dispatch`. The boolean input defaults to `false`, and both backend and Android jobs require an explicit dispatch with `run_final_tests=true`. Ordinary pushes no longer launch the full validation suite.

## Current verification status

- Section 1–2 source changes remain committed; this checkpoint does not mark them build-verified.
- The two CI runs above are terminal; no active/pending run remains from these commits.
- The CI findings identify additional compile/test-runner blockers that must be resolved before final A-to-Z verification.
- No manual test/build/audit/migration run was started as part of this checkpoint.
- No APK, merge, release, production deployment, or production migration is authorized or claimed.

## Source corrections after log review

Commit: `bdd8587d6893a3a4306b878baacfb5954a6493b1`.

- `ActivationScreen.kt`: explicitly typed the keypad rows as `List<List<String>>` to prevent the compiler's `Any` inference at nested `forEach`.
- `ChatInboxScreen.kt`: moved the top-level data class after imports, added the Compose semantics `role` import, and matched Recipient launch identifiers against the existing `PersistedDeviceBinding.activationRef` field (the binding model has no `grantId` property).
- `CommonComponents.kt`: imported Compose layout `Box`.
- `ProtectedPageViewerScreen.kt`: imported Compose layout `width`.
- `backend/requirements.txt`: added `pytest-asyncio>=1.2,<2`; `backend/pytest.ini` sets `asyncio_mode = auto`.

These are source/configuration changes only. No build, tests, dependency audit, or migration validation was run after this commit. The final A-to-Z workflow remains manual-only.


## Latest observed final-verification run — 3 December 2026

Run **47072759348**, source commit `033a986968fbcaaacf92dfeca361934b321f2603`:

- Backend job completed successfully. All backend test, dependency/security and PostgreSQL/SQLite migration steps in that job passed.
- Android debug APK assembled, passed artifact verification and uploaded. The Android unit-test stage then failed: **83 tests completed, 2 failed**.
- Remaining failures were limited to:
  1. `ownerDashboardRemainsReachableIn600dpLandscapeWithLargeText`: test navigated into Library and expected the empty-library message, but the target node was absent. This test was intended to verify the dashboard viewport, so it has been narrowed to assert the Owner hero/overview in the landscape layout.
  2. `Owner dashboard header remains reachable on narrow large-text dark display`: the selected folder name appeared twice (folder heading and card heading). The UI now suppresses the repeated card title while a folder is open.
- Debug APK artifact **15703128184**, archive size 23,331,292 bytes; contained `app-debug.apk` size 23,331,292 bytes; SHA-256 `cbbc5bc8559a6da9d885139f0fb9fd4ef3de076b2e8f7ff63a888d3fc34babba`. This is a pre-fix debug artifact, not a final APK and not suitable as proof of the latest source.
- Test report artifact **15702704330** contains the XML report confirming 81 passed and 2 failed.

## Source corrections after run 47072759348

- Commit `9f37e9ae46b358b8932b36b50e8afe8d50e5a0a8`: Owner workspace/library selection now uses saveable state; section changes reset the shared workspace scroll position; duplicate folder title is hidden while viewing the selected folder; empty-state semantics were given a stable tag.
- Commit `ec170456592939491b1f1bdce5bed3b5fef3f7b2`: recipient/owner workspace navigation scroll and action semantics corrections; test transitions now wait for composed nodes.
- Commit `2288ef6442cb692aeaaa272f9d99873287dd450e`: landscape test now verifies the actual Owner dashboard hero and overview rather than navigating away from the dashboard before checking dashboard reachability.
- These corrections have **not** been rebuilt or rerun. Preserve the single-final-rerun rule: no additional CI/test run until all remaining implementation and documentation work is complete.
- Current branch head must be read from GitHub immediately before the final A-to-Z run. PR #7 remains Draft/Open/Unmerged. No merge, release, production deployment or production migration is authorized.

## Static code-review checkpoint — 3 December 2026 (not runtime-verified)

- Reviewed the current PR source across Android, backend, migrations and workflow wiring. Android Retrofit endpoint parity check found no client routes missing from FastAPI route declarations (65 client routes checked).
- Fixed a GLSurfaceView lifecycle edge case: when the 3D Vault screen is recreated while the Activity is already RESUMED, the surface now synchronizes to the current lifecycle state instead of waiting for an ON_RESUME event that will not be replayed.
- Removed a duplicate PDF page-render retry layer. The renderer remains the single owner of bounded transient capacity/timeout retries; deterministic errors are no longer retried by an outer preparation loop. Updated tests accordingly.
- Corrected renderer retry classification so INVALID_OR_CORRUPT_PDF is treated as deterministic rather than retryable. Updated the regression test to cover that case.
- Corrected prepared-page retrieval error handling: missing objects invalidate the preparation state; transient object-storage/network errors return a retryable 503 and no longer mark a valid READY preparation as corrupt. Cryptographic envelope/decryption failures still invalidate the page/job.
- These changes are source-only. No build, tests, audit, migration validation, CI run or physical-device acceptance has been performed after them.
- Current PR head at checkpoint: `2a5ba25ca1d4a2daf0abb963597f54092c5fcb0b`. PR #7 remains Draft/Open/Unmerged. The final workflow is manual-only and has no `workflow_dispatch` run on this head.
