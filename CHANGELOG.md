# Changelog

## 2.0.0 — 2026-07-29

LinkBox 2.0 is a production rebuild of the original prototype.

### Added

- Offline-first Room V2 data model with normalized tags/categories and FTS search.
- Adaptive phone, tablet, and foldable navigation and content layouts.
- Dedicated favorites view and category/tag filtering from the library and stats.
- Archive, undo, restore, and confirmed permanent deletion.
- Versioned JSON backup with validation, preview, duplicate handling, transactional
  merge/replace, input limits, and rollback on failure.
- Optional metadata previews with bounded downloads, redirect validation, and
  private/reserved-network blocking.
- Theme, dynamic color, layout, sort, metadata, haptic, and reduced-motion settings.
- Original adaptive launcher artwork with Android themed-icon monochrome layer.
- Static launcher shortcuts and consume-once handling for share/deep-link intents.
- Automated coverage for persistence, migration, URL handling, backup security,
  navigation intents, query behavior, and compact/large-font Compose layouts.

### Changed

- Replaced the in-memory prototype state with durable reactive flows.
- Rebuilt add/edit screens around a single validated editor.
- Reworked cards, filters, action sheets, settings, statistics, edge-to-edge insets,
  animation timing, and semantic haptics.
- Updated the toolchain to API 37, Java 17, Compose 2026.06.00, Room 2.8.4, and
  Navigation 2.9.8.
- Release builds now enable R8 optimization and resource shrinking.

### Security and reliability

- Rejected unsupported URL schemes and URLs containing embedded credentials.
- Blocked local, private, reserved, multicast, and unsafe redirect destinations in
  metadata fetching; disabled cleartext app network traffic.
- Bounded metadata and backup reads to prevent untrusted-input memory exhaustion.
- Disabled automatic OS backup/device transfer in favor of explicit user export.
- Kept signing credentials and generated APKs outside version control.

## 1.0.0

- Initial LinkBox prototype.
