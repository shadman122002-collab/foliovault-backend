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
