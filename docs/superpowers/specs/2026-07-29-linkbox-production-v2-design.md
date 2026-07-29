# LinkBox Production V2 Design

**Status:** Approved on 2026-07-29  
**Product:** LinkBox for Android  
**Package:** `com.hkm.linkbox`

## 1. Product intent

LinkBox is an offline-first personal link library. Saving, finding, organizing,
opening, importing, and exporting links must remain useful without an account or
network connection. Network access is optional and is used only to enrich a saved
link with page metadata.

V2 replaces the repository's fragile prototype internals while preserving its
useful surface area: categories, tags, favorites, archive, statistics, sharing,
shortcuts, backup, and Material You styling.

## 2. Goals

- Never lose a valid saved link during normal use, process death, navigation, or a
  failed import.
- Keep the primary save/open/search flows fast and understandable on compact,
  medium, and expanded Android windows.
- Eliminate known navigation, inset, keyboard, font-scale, and bottom-bar layout
  defects.
- Provide refined motion and semantic haptic feedback without fades, blur, or
  decorative animation that delays the user.
- Support accessible light, dark, and Android dynamic-color themes.
- Produce a reproducible, minified, signed release whose uploaded bytes are
  verified against the local artifact.

## 3. Non-goals for this release

- Accounts, cloud synchronization, remote analytics, advertising, and social
  features.
- A desktop or web client.
- Background crawling or periodic metadata refresh.
- Any secret, signing credential, or user data committed to Git.

## 4. Technical foundation

- Android Gradle Plugin 9.2.1 with Gradle 9.4.1 and AGP built-in Kotlin.
- Java 17 bytecode for all Java and Kotlin compilation tasks.
- Jetpack Compose with the stable 2026.06.00 BOM and Material 3.
- Room 2.8.4 with exported schemas, normalized relationships, FTS-backed search,
  and explicit migrations.
- DataStore Preferences 1.2.1 for theme, dynamic color, list density, default
  category, metadata-fetch preference, and reduced-motion preference.
- Navigation Compose 2.9.8 with serializable, type-safe destinations.
- Coil 3 for image loading with restrained memory/disk behavior and deterministic
  placeholders.

Dependencies remain version-catalogued and pinned. Release shrinking and resource
shrinking stay enabled.

## 5. Data model

### Link

- Stable generated ID.
- Original URL and canonical normalized URL.
- User-editable title, description, and notes.
- Optional thumbnail URL and favicon URL stored separately.
- Category ID, created timestamp, modified timestamp, last-opened timestamp, and
  open count.
- Favorite, pinned, and archived flags.

### Category

- Stable ID, unique normalized name, display name, color token, sort order, and
  creation timestamp.

### Tag

- Stable ID, unique normalized name, display name, and creation timestamp.

### Relationships and search

- A many-to-many `LinkTagCrossRef` replaces comma-separated tag storage.
- An FTS entity indexes title, normalized URL, description, and notes.
- DAO queries expose reactive paging-independent lists for the current dataset and
  perform filtering in SQLite rather than in the ViewModel.
- Duplicate detection keys on canonical URL while retaining the original display
  URL.

Room migrations must preserve all V1 links, categories, tags, timestamps, and
flags. Legacy comma-separated tags are split, trimmed, deduplicated, and linked in
the migration.

## 6. Save and edit behavior

- Input is trimmed, repaired with `https://` when a scheme is omitted, normalized,
  and validated before persistence.
- Existing canonical URLs show a clear duplicate state and offer to open or update
  the existing item instead of silently duplicating it.
- Add and edit screens work from repository records by ID, never from whichever
  filtered list happens to be visible.
- Metadata fetching is debounced, cancellable, time-bounded, retryable, and never
  blocks manual saving.
- Thumbnail and favicon results are mapped to their own fields.
- Successful create, update, archive, and delete actions provide Undo where the
  operation is reversible.

## 7. Backup and restore

- JSON backups contain a schema version, export timestamp, app version, links,
  categories, tags, and relationships.
- Export and import use the Android Storage Access Framework; no broad storage
  permission is requested.
- Import first parses and validates into memory, then displays a summary of valid,
  duplicate, and rejected records.
- Merge deduplicates by canonical URL and normalized category/tag names.
- Replace runs as one Room transaction only after validation. A parse or database
  failure leaves the existing library untouched.
- Unknown future schema versions are rejected with a useful message.

## 8. Navigation and Android entry points

Top-level destinations are Library, Favorites, Statistics, and Settings. Only
top-level destinations show navigation chrome. Compact windows use a navigation
bar; expanded windows use a navigation rail.

Add, edit, details, search, and import-preview are child destinations. Their app
bars own back navigation, and system back returns predictably without stale tab
selection.

Shared text, `linkbox://add` deep links, and launcher shortcuts are parsed through
one URL intake path. Payloads are URI-encoded, consumed once, and restored safely
across process recreation.

## 9. Visual and interaction design

- Material 3 edge-to-edge window with transparent system bars and correct light /
  dark system icon contrast.
- A calm surface hierarchy, 16–24 dp corner radii, readable spacing, and one clear
  primary action per screen.
- Compact list cards prioritize title, host, tags, and status. Expanded layouts use
  a list-detail arrangement where useful.
- Motion is limited to directional slide, shared-axis scale, expand/collapse, and
  spring placement. No fade-only transitions and no blur.
- List changes animate placement; pressed states use short scale/shape responses;
  navigation transitions remain below 300 ms.
- Semantic haptics distinguish selection, confirmation, warning, and destructive
  actions. Haptics never fire for scrolling or passive animation.
- Reduced-motion mode removes nonessential movement while retaining state clarity.

## 10. Accessibility and layout guarantees

- All actionable icons have meaningful labels or are explicitly decorative.
- Touch targets are at least 48 dp and important state is not conveyed by color
  alone.
- Text supports Android font scaling; controls reflow instead of clipping at 1.3x
  and 2.0x.
- Screens handle gesture and three-button navigation, display cutouts, IME insets,
  landscape, split screen, and narrow widths.
- Contrast and hierarchy are checked in light, dark, and representative dynamic
  palettes.

## 11. Adaptive app icon

The icon is a distinctive LinkBox mark built from a container and linked-card
motif. It includes:

- vector foreground with safe-zone padding;
- solid background layer;
- monochrome vector layer for Android themed icons;
- round and legacy raster fallbacks generated from the same source artwork.

The mark must remain recognizable at launcher size and cannot depend on text.

## 12. Error handling and privacy

- User-facing failures are concise and actionable; technical details stay out of
  UI copy.
- Metadata HTTP work accepts only `http` and `https`, uses bounded redirects,
  response-size limits, and explicit timeouts.
- Backup files are treated as untrusted input with size and field-length limits.
- No telemetry is added. Link content remains on-device unless the user opens the
  link or explicitly requests metadata.
- Logs, backups, signing files, credentials, and built APKs are excluded from Git.

## 13. Verification and release gates

A release is allowed only when all applicable checks pass:

- unit tests for URL normalization, duplicate handling, filtering, backup parsing,
  and ViewModel state;
- Room DAO and migration tests;
- Compose UI tests for primary flows, navigation chrome, keyboard behavior, and
  accessibility semantics;
- layout/screenshot coverage for compact and expanded widths, light/dark themes,
  and large font scales;
- `lint`, debug build, unit tests, connected tests when an emulator is available,
  and minified release build;
- APK signature/certificate verification and SHA-256 calculation;
- upload, download-back, and SHA-256 equality check;
- Git secret scan and clean tracked working tree before push.

Passing automated checks is not described as proof of every possible device. The
release report must distinguish compiler/test evidence from emulator or physical
device evidence.

