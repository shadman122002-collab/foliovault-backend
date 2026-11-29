# Google AI Studio — FolioVault Android Build Prompt

Use this prompt only after the FastAPI backend has a real HTTPS URL. Replace `<REAL_HTTPS_API_URL>` with that exact URL; do not guess it.

---

You are continuing an existing Android application named FolioVault. Do not create a new project, redesign the app, replace the backend, or rewrite functioning modules. Work from the existing Android project in this repository.

## Primary objective

Produce a working Android APK from the existing FolioVault source. The backend is a separate FastAPI service. The actual backend base URL is:

`<REAL_HTTPS_API_URL>`

Configure the app to use this exact HTTPS base URL as its default in both Recipient and Owner flows, while retaining the existing editable server URL field. Do not put any database credentials, object-storage credentials, encryption keys, owner bootstrap secrets, or other backend secrets into the Android app.

## Preserve existing project identity and behavior

- Keep application ID `com.aistudio.foliovault.x7m4k9`.
- Keep the existing package/namespace and current UI design.
- Keep Owner Console and Recipient mode in the same app.
- Keep the existing server API contracts, document binding model, Android Keystore code, per-request proof signing, encrypted local binding store, RAM-only access tokens, protected image viewer, and `FLAG_SECURE` behavior.
- Keep the app's existing API DTO names and JSON field mappings. Do not invent new endpoint paths or backend response fields.
- Do not convert the app back to downloading or opening original PDF files.
- Do not remove existing tests or weaken assertions to make the build pass.
- Do not change security behavior or perform the separate security audit as part of this build-only task.

## Build configuration

The project currently declares Android Gradle Plugin `9.1.1`, Gradle `9.3.1`, Kotlin `2.4.21`, compile SDK 36 (minor API level 1), target SDK 36, and min SDK 24. Preserve these versions unless a concrete compiler/toolchain error proves a specific adjustment is required. Use JDK 17 for the AGP 9.1.1 build environment.

The archive may be missing `gradlew`, `gradlew.bat`, and `gradle/wrapper/gradle-wrapper.jar`. If the build environment needs the Gradle wrapper, restore/generate the official wrapper for Gradle `9.3.1`; do not silently choose a different Gradle version. Preserve the existing AI Studio signing configuration. For the initial user-installable test artifact, use the existing debug build type if release keystore credentials are not present. Do not invent or expose signing secrets.

## Required build and checks

1. Sync the existing Gradle project.
2. Run the Android unit/Robolectric test task `:app:testDebugUnitTest`.
3. Run `:app:assembleDebug`.
4. Fix only concrete build/test failures, using minimal changes and adding regression tests where appropriate.
5. Verify that the APK file exists and that its package ID is `com.aistudio.foliovault.x7m4k9`.
6. Report the exact output path, build variant, test result, and any unresolved warnings/errors.

## Do not do these things

- Do not claim the app passed a test that was not run.
- Do not claim the backend is online merely because the app compiles.
- Do not change the supplied backend URL to a guessed Render/Fly URL.
- Do not paste or print any secrets.
- Do not deploy infrastructure, create a paid service, or enable a paid upgrade.
- Do not make security claims such as “screenshots are impossible” or “rooted devices are fully blocked.”

Deliver the APK and a concise build report. If a required build operation is unavailable in Google AI Studio, state exactly what is unavailable and provide the build error/log rather than fabricating a successful APK.
