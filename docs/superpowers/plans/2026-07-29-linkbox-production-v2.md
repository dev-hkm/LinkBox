# LinkBox Production V2 Implementation Plan

> **For Codex:** REQUIRED SUB-SKILL: Use `executing-plans` to implement this plan
> task-by-task. Apply test-driven development to behavior changes and run the
> verification commands at each checkpoint.

**Goal:** Turn the GitHub LinkBox prototype into a durable, polished, offline-first
Android release, sign it with the user's existing keystore, publish the verified
artifact, and send the download URL through ntfy.

**Architecture:** A single Compose application with a Room-backed repository,
normalized entities plus FTS, DataStore preferences, a lifecycle-aware state
holder, and type-safe Navigation Compose destinations. UI is adaptive Material 3
with reusable motion/haptic primitives. Backup/restore and Android share/deep-link
entry points use the same validated domain operations as the in-app UI.

**Stack:** Kotlin, AGP 9.2.1, Gradle 9.4.1, Java 17, Jetpack Compose/Material 3,
Room 2.8.4, Navigation Compose 2.9.8, DataStore 1.2.1, Kotlin serialization, Coil,
JUnit, Robolectric, AndroidX Test, Compose UI Test, and Room migration testing.

---

## Task 1: Establish a reproducible modern build

**Files:**

- Modify: `settings.gradle.kts`
- Modify: `build.gradle.kts`
- Modify: `gradle/libs.versions.toml`
- Modify: `gradle/wrapper/gradle-wrapper.properties`
- Modify: `gradle.properties`
- Modify: `app/build.gradle.kts`
- Modify: `.gitignore`

**Steps:**

1. Add a small unit-test sentinel so test discovery is proven before production
   code changes.
2. Run `gradlew.bat testDebugUnitTest`; capture the existing Java/Kotlin target
   mismatch as the expected red state.
3. Upgrade AGP and the wrapper, adopt AGP built-in Kotlin, align every JVM target
   to 17, set compile/target SDK to the installed stable SDK, and rename the root
   project to LinkBox.
4. Update stable AndroidX/Compose dependencies and add only the test libraries used
   by later tasks.
5. Keep release signing external to source; configure release to build unsigned
   when no local signing properties exist.
6. Run `gradlew.bat --no-daemon --max-workers=1 testDebugUnitTest assembleDebug`.
7. Commit the build foundation.

## Task 2: Define URL and library domain behavior

**Files:**

- Create: `app/src/main/java/com/hkm/linkbox/domain/model/LinkModels.kt`
- Create: `app/src/main/java/com/hkm/linkbox/domain/url/UrlNormalizer.kt`
- Create: `app/src/test/java/com/hkm/linkbox/domain/url/UrlNormalizerTest.kt`
- Modify: `app/src/main/java/com/hkm/linkbox/util/UrlUtils.kt`

**Steps:**

1. Write failing table-driven tests for whitespace, missing schemes, host casing,
   default ports, fragments, trailing slash behavior, unsupported schemes, and
   malformed input.
2. Implement a side-effect-free normalizer returning validated display and
   canonical URLs.
3. Add limits for URL/title/description/note/tag lengths.
4. Retain a compatibility facade for existing call sites while migrations proceed.
5. Run the focused URL test class, then all unit tests.

## Task 3: Replace the fragile database model

**Files:**

- Modify: `app/src/main/java/com/hkm/linkbox/data/entity/LinkEntity.kt`
- Modify: `app/src/main/java/com/hkm/linkbox/data/entity/CategoryEntity.kt`
- Modify: `app/src/main/java/com/hkm/linkbox/data/entity/TagEntity.kt`
- Create: `app/src/main/java/com/hkm/linkbox/data/entity/LinkTagCrossRef.kt`
- Create: `app/src/main/java/com/hkm/linkbox/data/entity/LinkFtsEntity.kt`
- Modify: `app/src/main/java/com/hkm/linkbox/data/dao/LinkDao.kt`
- Modify: `app/src/main/java/com/hkm/linkbox/data/dao/CategoryDao.kt`
- Modify: `app/src/main/java/com/hkm/linkbox/data/dao/TagDao.kt`
- Modify: `app/src/main/java/com/hkm/linkbox/data/database/LinkBoxDatabase.kt`
- Create: `app/src/androidTest/java/com/hkm/linkbox/data/database/DatabaseMigrationTest.kt`
- Create: `app/src/androidTest/java/com/hkm/linkbox/data/database/LinkDaoTest.kt`

**Steps:**

1. Write migration and DAO tests covering V1 preservation, tag splitting,
   relationship joins, FTS search, ordering, archive/favorite filters, and atomic
   replacement.
2. Introduce normalized entities, indices, foreign keys, relationships, and FTS.
3. Add a V1-to-V2 migration that preserves data and converts legacy tag strings.
4. Add transaction methods for save/update/delete/restore and validated bulk
   import.
5. Export the V2 schema and run database tests on an emulator when available.

## Task 4: Build the durable repository and backup pipeline

**Files:**

- Modify: `app/src/main/java/com/hkm/linkbox/data/repository/LinkRepository.kt`
- Create: `app/src/main/java/com/hkm/linkbox/data/repository/DefaultLinkRepository.kt`
- Modify: `app/src/main/java/com/hkm/linkbox/data/model/BackupModels.kt`
- Create: `app/src/main/java/com/hkm/linkbox/data/backup/BackupCodec.kt`
- Create: `app/src/main/java/com/hkm/linkbox/data/metadata/MetadataClient.kt`
- Modify: `app/src/main/java/com/hkm/linkbox/di/ServiceLocator.kt`
- Create: `app/src/test/java/com/hkm/linkbox/data/backup/BackupCodecTest.kt`
- Create: `app/src/test/java/com/hkm/linkbox/data/repository/LinkRepositoryTest.kt`

**Steps:**

1. Write failing tests for duplicate create/update behavior, archive/restore, Undo
   payloads, backup round-trip, invalid/future schema rejection, deduplicating merge,
   and replace rollback.
2. Define an interface that exposes reactive library queries and direct lookup by
   ID.
3. Implement Room transactions and canonical-URL duplicate checks.
4. Implement versioned bounded JSON serialization and an import preview model.
5. Implement a cancellable metadata client with scheme checks, redirect/size/time
   limits, and independent favicon/thumbnail mapping.
6. Run repository and codec tests.

## Task 5: Make preferences and state lifecycle-safe

**Files:**

- Modify: `app/src/main/java/com/hkm/linkbox/data/repository/PreferencesRepository.kt`
- Modify: `app/src/main/java/com/hkm/linkbox/ui/MainViewModel.kt`
- Create: `app/src/main/java/com/hkm/linkbox/ui/LinkBoxUiState.kt`
- Create: `app/src/test/java/com/hkm/linkbox/ui/MainViewModelTest.kt`

**Steps:**

1. Write ViewModel tests for initial loading, search debounce, sorting/filtering,
   one-shot messages, shared URL consumption, save/update errors, and Undo.
2. Model preferences as typed flows with safe defaults and corruption recovery.
3. Combine repository queries and preferences into immutable UI state using
   `stateIn` with lifecycle-conscious sharing.
4. Move transient effects to an event stream so rotation does not repeat actions.
5. Run the focused state tests and all unit tests.

## Task 6: Correct navigation and external intents

**Files:**

- Modify: `app/src/main/java/com/hkm/linkbox/MainActivity.kt`
- Modify: `app/src/main/java/com/hkm/linkbox/ui/Navigation.kt`
- Modify: `app/src/main/AndroidManifest.xml`
- Modify: `app/src/main/res/xml/shortcuts.xml`
- Create: `app/src/test/java/com/hkm/linkbox/ui/navigation/IntentParserTest.kt`

**Steps:**

1. Write tests for plain shared text, text containing a URL, encoded deep links,
   invalid payloads, and consume-once behavior.
2. Define serializable top-level and child destinations.
3. Derive selected navigation chrome from the active back stack; never maintain a
   competing tab state.
4. Show bottom bar/rail only on top-level destinations and use single-top state
   restoration for tab switching.
5. Route share targets, deep links, and shortcuts through one validated parser.
6. Confirm back, Up, and repeated intent behavior with navigation tests.

## Task 7: Create the production design system

**Files:**

- Modify: `app/src/main/java/com/hkm/linkbox/ui/theme/Theme.kt`
- Modify: `app/src/main/java/com/hkm/linkbox/ui/theme/Type.kt`
- Modify: `app/src/main/java/com/hkm/linkbox/ui/theme/Shapes.kt`
- Create: `app/src/main/java/com/hkm/linkbox/ui/theme/Color.kt`
- Create: `app/src/main/java/com/hkm/linkbox/ui/foundation/Motion.kt`
- Create: `app/src/main/java/com/hkm/linkbox/ui/foundation/Haptics.kt`
- Create: `app/src/main/java/com/hkm/linkbox/ui/foundation/WindowSize.kt`
- Create: `app/src/androidTest/java/com/hkm/linkbox/ui/theme/ThemeSemanticsTest.kt`

**Steps:**

1. Add semantic tests for theme controls and interactive target sizing.
2. Implement accessible fallback light/dark palettes plus Android dynamic color.
3. Apply edge-to-edge transparent bars with correct icon appearance.
4. Centralize duration, easing, spring, reduced-motion, and semantic haptic APIs.
5. Define compact/medium/expanded layout decisions without relying on device type.

## Task 8: Rebuild the adaptive app shell and library UI

**Files:**

- Modify: `app/src/main/java/com/hkm/linkbox/ui/screens/home/HomeScreen.kt`
- Modify: `app/src/main/java/com/hkm/linkbox/ui/components/SearchBar.kt`
- Modify: `app/src/main/java/com/hkm/linkbox/ui/components/LinkCard.kt`
- Modify: `app/src/main/java/com/hkm/linkbox/ui/components/LinkActionBottomSheet.kt`
- Modify: `app/src/main/java/com/hkm/linkbox/ui/components/EmptyState.kt`
- Create: `app/src/main/java/com/hkm/linkbox/ui/components/LinkBoxScaffold.kt`
- Create: `app/src/androidTest/java/com/hkm/linkbox/ui/home/HomeScreenTest.kt`

**Steps:**

1. Write Compose tests for empty/loading/content states, search/filter controls,
   list/card mode, selection, favorite/archive/Undo, and semantics.
2. Implement compact navigation bar and expanded navigation rail shells.
3. Rebuild cards with stable keys, animated placement, restrained press response,
   clear host/title hierarchy, and 48 dp actions.
4. Make filter chips horizontally safe and keyboard/focus behavior predictable.
5. Add useful empty and zero-result states with direct primary actions.
6. Verify no child destination inherits top-level navigation chrome.

## Task 9: Rebuild add and edit flows

**Files:**

- Modify: `app/src/main/java/com/hkm/linkbox/ui/screens/addlink/AddLinkScreen.kt`
- Modify: `app/src/main/java/com/hkm/linkbox/ui/screens/editlink/EditLinkScreen.kt`
- Create: `app/src/main/java/com/hkm/linkbox/ui/components/LinkEditor.kt`
- Create: `app/src/androidTest/java/com/hkm/linkbox/ui/editor/LinkEditorTest.kt`

**Steps:**

1. Write UI tests for validation, duplicate state, metadata loading/failure/retry,
   category/tag editing, IME actions, save, cancel, and direct edit-by-ID.
2. Share one stateful editor component while keeping add/edit screen effects
   separate.
3. Preserve manual content when metadata fails or returns partial fields.
4. Animate field/validation state without fade-only transitions and add semantic
   haptics for validation and save confirmation.
5. Ensure scroll/IME insets expose every field and primary action at large fonts.

## Task 10: Finish favorites, statistics, settings, and backup UI

**Files:**

- Create or modify: `app/src/main/java/com/hkm/linkbox/ui/screens/favorites/FavoritesScreen.kt`
- Modify: `app/src/main/java/com/hkm/linkbox/ui/screens/statistics/StatisticsScreen.kt`
- Modify: `app/src/main/java/com/hkm/linkbox/ui/screens/settings/SettingsScreen.kt`
- Create: `app/src/main/java/com/hkm/linkbox/ui/screens/backup/ImportPreviewScreen.kt`
- Create: `app/src/androidTest/java/com/hkm/linkbox/ui/settings/SettingsScreenTest.kt`

**Steps:**

1. Add tests for empty favorites, statistics arithmetic, preference changes,
   document create/open callbacks, preview summaries, merge, and replace confirmation.
2. Reuse the library card system for favorites.
3. Compute statistics from DAO aggregates instead of recomputing UI lists.
4. Group settings by appearance, behavior, data, and about; keep labels and
   supporting text useful at large fonts.
5. Use SAF contracts for import/export and present validation failures without
   modifying the database.

## Task 11: Produce the adaptive/themed icon

**Files:**

- Modify: `app/src/main/res/drawable/ic_launcher_foreground.xml`
- Modify: `app/src/main/res/drawable/ic_launcher_background.xml`
- Create: `app/src/main/res/drawable/ic_launcher_monochrome.xml`
- Modify: `app/src/main/res/mipmap-anydpi-v26/ic_launcher.xml`
- Modify: `app/src/main/res/mipmap-anydpi-v26/ic_launcher_round.xml`
- Replace: legacy `mipmap-*` launcher raster resources

**Steps:**

1. Generate/choose one original LinkBox mark and inspect it at full resolution.
2. Recreate the final scalable foreground and monochrome silhouette as Android
   vector resources inside the adaptive safe zone.
3. Wire the `monochrome` layer into both adaptive icon XML files.
4. Render/check legacy densities and inspect launcher previews in light, dark, and
   themed modes.

## Task 12: Harden quality, security, and performance

**Files:**

- Modify: `app/proguard-rules.pro`
- Modify: `app/src/main/res/xml/backup_rules.xml`
- Modify: `app/src/main/res/xml/data_extraction_rules.xml`
- Create: `app/src/androidTest/java/com/hkm/linkbox/ui/LayoutMatrixTest.kt`
- Create: `app/src/test/java/com/hkm/linkbox/security/BackupInputLimitsTest.kt`

**Steps:**

1. Add a layout matrix covering narrow/compact/expanded widths, portrait/landscape,
   light/dark, and 1.0x/1.3x/2.0x fonts.
2. Add tests for oversized/untrusted backup input and unsafe metadata schemes.
3. Audit manifest exports, backup policy, network behavior, logs, and dependency
   surface.
4. Confirm stable list keys, no main-thread database/network work, and bounded image
   requests.
5. Run `lintDebug`, unit tests, debug assembly, and available instrumentation tests;
   fix every actionable failure.

## Task 13: Verify a minified signed release

**Files:**

- Generated locally only: release bundle/APK and checksums outside tracked source.

**Steps:**

1. Run a clean minified release build with Java 17 and constrained Gradle workers.
2. Sign the final APK with the existing HKM keystore without writing credentials to
   repository files or process output.
3. Verify APK signing schemes and print the certificate identity with `apksigner`.
4. Install the release on an emulator when available and smoke-test launch, add,
   edit, search, favorite, archive/Undo, import/export, rotation, theme, and back.
5. Calculate and retain SHA-256 plus size/version metadata.

## Task 14: Publish source and artifact

**Files:**

- Modify: `README.md`
- Modify: `CHANGELOG.md`

**Steps:**

1. Replace template documentation with accurate product, build, privacy, backup,
   and release information; record V2 changes.
2. Review the complete diff, tracked files, history, and secret scan.
3. Commit logical checkpoints, push the production branch, fast-forward `main` only
   after all release gates pass, and push `main`.
4. Upload the signed APK to a reputable temporary file host.
5. Download it back to a new file and require exact SHA-256 equality.
6. Send the verified direct download URL and concise version/hash message to ntfy
   topic `sendlink`.
7. Report exact local artifact path, Git commit, test evidence, signature status,
   hash, public URL, and ntfy result; distinguish automated from device evidence.

