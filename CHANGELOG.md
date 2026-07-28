# LinkBox v1.0.0 — Changelog

**Tagline:** Save once. Open instantly.
**Package:** com.hkm.linkbox
**Min SDK:** 26 (Android 8.0) | **Target SDK:** 34 (Android 14)

---

## ✨ Features

### Core
- **Link management**: Add, edit, delete, duplicate links with full metadata
- **Smart URL**: Auto-fetch favicon + page title when entering URL
- **Search**: Realtime search across title, description, URL, tags, notes
- **Categories**: 9 defaults (Work, Study, AI, Development, Social, Entertainment, Finance, Shopping, Other) + custom
- **Tags**: Multi-tag support with chip UI
- **Favorites & Pinned**: Quick filter + always-pinned-first sorting
- **Color Labels**: 8 colors (Red, Blue, Green, Purple, Orange, Teal, Pink, Material You)
- **Notes**: Per-link notes field
- **Open tracking**: Open count + last opened timestamp

### Home Screen
- Card view with favicon, title, description, domain, tags, pinned/favorite badges
- Grid view (adaptive 170dp) and List view with toggle
- Filter chips: All, Favorite, Pinned, Recently Added, Recently Opened
- Filter menu for Category and Tag
- Sort: Newest, Oldest, A-Z, Most Opened, Recently Opened, Favorite, Pinned
- AnimatedContent transitions between empty and content states

### Quick Actions
- Add Link, Search, Random Link, Open Last Link — via bottom sheet

### Long Press Menu
- Copy URL, Share, Edit, Duplicate, Pin/Unpin, Favorite/Unfavorite, Delete

### Statistics
- Total links, favorites, pinned, categories count
- Tag overview with flow layout
- App info card

### Settings
- **Dynamic Color** (Material You) toggle
- **Dark Mode**: System / Light / Dark
- **Default View**: Grid / List
- **Default Sort**: All sort options
- **Export Backup**: JSON with version, date, categories, tags, links
- **Import Backup**: Merge or Overwrite mode
- About section

### Share Target
- App appears in Android Share Sheet
- Auto-fills URL when sharing text from other apps

### App Shortcuts
- Add Link, Search, Favorites (launcher long-press)

### UI/UX Polish
- Dark-first Material 3 theme with premium color system
- Refined typography (tight tracking, semibold hierarchy)
- Custom shapes (rounded 20dp cards, 14dp inputs)
- Haptic feedback on tap and long press
- Animated empty state with floating icon
- Border + surface container colors for depth
- Accent color dots per color label
- Edge-to-edge with transparent status/nav bars

### Technical
- 100% offline, no login, no analytics
- Room database with FTS search
- DataStore preferences
- KSP annotation processing
- R8 minify + resource shrink for release
- APK Signature Scheme v2
- Kotlin Serialization for JSON backup
- Coil for async image loading
- Flow + StateFlow reactive architecture
