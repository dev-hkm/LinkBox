# LinkBox

<p align="center">
  <img src="artwork/linkbox-icon-preview.png" width="128" alt="LinkBox app icon">
</p>

LinkBox is a private, offline-first link library for Android. Save links from any
app, find them quickly, organize them without an account, and keep a portable JSON
backup under your control.

## Highlights

- Durable Room storage with normalized categories, tags, and full-text search.
- Fast search plus favorite, pinned, recent, category, tag, and sort filters.
- Adaptive list/grid layouts for compact phones, tablets, foldables, and large
  font scales.
- Add and edit flows with URL validation, optional metadata previews, notes,
  categories, tags, and color labels.
- Archive with undo, restore, and explicit permanent-delete confirmation.
- Versioned JSON export/import through Android's system document picker, including
  preview, duplicate detection, merge, replace, and transactional rollback.
- Android share target and launcher shortcuts for add, search, favorites, and
  recently opened links.
- Material 3 light/dark themes, Android dynamic color, a themed monochrome icon,
  reduced-motion mode, and semantic haptic feedback.
- No account, ads, analytics, or automatic cloud backup.

## Privacy and network behavior

The library and preferences stay on the device. LinkBox requests internet access
only for metadata previews that the user enables and for remote favicons. Metadata
requests are bounded by size, time, and redirect count; non-public destinations,
embedded credentials, unsafe schemes, and cleartext app traffic are rejected.
Opening a saved link is handed to the user's chosen browser.

Automatic Android backup and device transfer are disabled. Use LinkBox's explicit
JSON export when you want a portable backup.

## Platform

- Android 8.0 (API 26) or newer
- Target and compile SDK 37
- Kotlin 2.3.10, Jetpack Compose BOM 2026.06.00, Room 2.8.4
- Java 17, Android Gradle Plugin 9.2.1, Gradle 9.4.1

Dependency versions are intentionally pinned to a verified set. Update notices
are reviewed separately so an untested release cannot silently alter the build.

## Build and verify

Use Android Studio's bundled JDK 17, then run from the repository root:

```powershell
$env:JAVA_HOME = 'C:\Program Files\Android\Android Studio\jbr'
.\gradlew.bat --no-daemon --max-workers=1 testDebugUnitTest lintDebug assembleDebug
.\gradlew.bat --no-daemon --max-workers=1 assembleRelease
```

Release signing material is intentionally absent from the repository. Sign the
minified release artifact outside Gradle and verify it with Android SDK
`apksigner` before distribution.

## Quality gates

The local suite covers URL normalization, metadata parsing and private-network
blocking, backup validation, Room migration/queries, repository transactions,
intent routing, filtering/sorting, color compatibility, and Compose layout at
compact widths and enlarged font scales. Android lint runs with warnings treated
as errors.

See [CHANGELOG.md](CHANGELOG.md) for release details and
[the production design](docs/superpowers/specs/2026-07-29-linkbox-production-v2-design.md)
for the product and architecture contract.
