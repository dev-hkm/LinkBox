# HKM Android Empty Activity Template

This repository is the mandatory starting point for new Android applications built by Hermes.

## Rules

1. Clone this repository into a new project directory; do not generate an Android project from scratch.
2. Keep the Gradle wrapper, version catalog, module structure, manifest, and Compose theme baseline intact unless the requested feature requires a documented change.
3. Rename the application ID, namespace, package directories, app name, and theme consistently before adding product code.
4. Verify every app with `./gradlew testDebugUnitTest assembleDebug`; for a release request, also run the signed release build and verify the APK.
5. Never commit `local.properties`, IDE files, Gradle caches, build output, signing keys, or secrets.

The baseline comes from Android Studio's Empty Activity template.
