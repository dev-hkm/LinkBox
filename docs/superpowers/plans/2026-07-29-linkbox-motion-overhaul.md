# LinkBox Motion Overhaul Implementation Plan

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:subagent-driven-development (recommended) or superpowers:executing-plans to implement this plan task-by-task. Steps use checkbox (`- [ ]`) syntax for tracking.

**Goal:** Replace the current stacked animation behavior with a stable, low-cost motion system that does not flash, jitter, or animate large library changes unnecessarily.

**Architecture:** `LinkBoxMotion` owns all timing, easing, offsets, and reduced-motion behavior. Top-level routes switch without screen transitions; task routes use one small horizontal slide and always paint an opaque surface. Library placement and press feedback use explicit lightweight behavior instead of Compose defaults.

**Tech Stack:** Kotlin 2.3.10, Jetpack Compose BOM 2026.06.00, Material 3, Navigation Compose 2.9.8, JUnit 4, Robolectric Compose testing.

## Global Constraints

- No screen fades, blur, bounce, overshoot, or combined slide-and-scale transitions.
- Normal navigation motion must finish within 200 ms.
- Reduced motion must use immediate `snap()` transitions.
- Existing Material component motion, dynamic color, haptics, and layout behavior remain intact.
- No new dependency or Android permission.

---

### Task 1: Central motion policy

**Files:**
- Modify: `app/src/main/java/com/hkm/linkbox/ui/foundation/Motion.kt`
- Create: `app/src/test/java/com/hkm/linkbox/ui/foundation/LinkBoxMotionTest.kt`

**Interfaces:**
- Produces: `LinkBoxMotion.routeMillis`, `itemMillis`, `forwardOffset(Int)`, `backOffset(Int)`, `routeSpec<T>()`, and nullable `placementSpec()`.

- [ ] **Step 1: Write the failing policy tests**

```kotlin
@Test fun normalMotionIsShortAndSpatiallyBounded() {
    val motion = LinkBoxMotion(reduced = false)
    assertThat(motion.routeMillis).isAtMost(200)
    assertThat(motion.forwardOffset(320)).isEqualTo(20)
    assertThat(motion.backOffset(320)).isEqualTo(-20)
    assertThat(motion.placementSpec()).isNotNull()
}

@Test fun reducedMotionHasNoDurationOffsetOrPlacementAnimation() {
    val motion = LinkBoxMotion(reduced = true)
    assertThat(motion.routeMillis).isEqualTo(0)
    assertThat(motion.forwardOffset(320)).isEqualTo(0)
    assertThat(motion.backOffset(320)).isEqualTo(0)
    assertThat(motion.placementSpec()).isNull()
}
```

- [ ] **Step 2: Run the test and confirm it fails to compile against the old API**

Run: `gradlew.bat --no-daemon --max-workers=1 testDebugUnitTest --tests com.hkm.linkbox.ui.foundation.LinkBoxMotionTest`

- [ ] **Step 3: Implement the policy**

Use `snap()` for reduced motion, `tween(180, easing = FastOutSlowInEasing)` for task routes, and `tween(160, easing = LinearOutSlowInEasing)` for item placement. Cap the route offset at one sixteenth of the full width.

- [ ] **Step 4: Run the focused tests and commit**

Expected: focused test task succeeds with zero failures.

### Task 2: Route transitions and opaque loading

**Files:**
- Modify: `app/src/main/java/com/hkm/linkbox/ui/Navigation.kt`
- Create: `app/src/test/java/com/hkm/linkbox/ui/NavigationMotionPolicyTest.kt`

**Interfaces:**
- Produces: `routeMotionRole(route: Any): RouteMotionRole` with `TOP_LEVEL` and `TASK` roles.

- [ ] **Step 1: Write failing route-role tests**

Assert that library, favorites, statistics, and settings are `TOP_LEVEL`, while add and edit routes are `TASK`.

- [ ] **Step 2: Run the focused test and confirm the missing policy fails**

- [ ] **Step 3: Remove global NavHost transitions**

Give every top-level `composable` `EnterTransition.None` and `ExitTransition.None`. Give Add/Edit only `slideInHorizontally`/`slideOutHorizontally` using the central policy. Do not use scale or fade.

- [ ] **Step 4: Keep every transition frame opaque**

Apply the Material background to the NavHost. Render an opaque loading/missing state while an edit record is loaded instead of producing transparent content.

- [ ] **Step 5: Make duplicate redirection atomic**

Replace the sequential `popBackStack()` plus `navigate(EditLinkRoute)` with one `navigate` call whose `popUpTo<AddLinkRoute> { inclusive = true }` removes the editor being replaced.

- [ ] **Step 6: Run focused tests and commit**

Expected: route policy tests pass and navigation compiles.

### Task 3: Library and press feedback

**Files:**
- Modify: `app/src/main/java/com/hkm/linkbox/ui/components/LinkCard.kt`
- Modify: `app/src/main/java/com/hkm/linkbox/ui/screens/home/HomeScreen.kt`
- Modify: `app/src/test/java/com/hkm/linkbox/ui/components/LinkCardLayoutTest.kt`

**Interfaces:**
- Consumes: `LocalLinkBoxMotion.current.placementSpec()`.

- [ ] **Step 1: Extend the card test to press and release at compact width**

Verify the card remains displayed and clickable during interaction at 240 dp and 2x font scale.

- [ ] **Step 2: Remove press scaling**

Delete `animateFloatAsState`, `Modifier.scale`, and the custom `indication = null`. Use the bounded Material ripple returned by `ripple()` with the existing interaction source.

- [ ] **Step 3: Make item animation explicit**

Use `animateItem(fadeInSpec = null, placementSpec = motion.placementSpec(), fadeOutSpec = null)`. Stable keys remain `Link::id`.

- [ ] **Step 4: Run Compose layout tests and commit**

Expected: all `LinkCardLayoutTest` cases pass without layout exceptions.

### Task 4: Production verification

**Files:**
- Modify: `CHANGELOG.md`

- [ ] **Step 1: Document the motion overhaul**

Add a 2.0.1 unreleased section describing neutral tab navigation, task-route slides, explicit list placement, ripple press feedback, and reduced-motion behavior.

- [ ] **Step 2: Run full verification**

```powershell
$env:JAVA_HOME = 'C:\Program Files\Android\Android Studio\jbr'
.\gradlew.bat --no-daemon --max-workers=1 testDebugUnitTest lintDebug assembleDebug assembleRelease
```

Expected: `BUILD SUCCESSFUL`, zero test failures, and lint reports `No issues found.`

- [ ] **Step 3: Inspect the final diff and commit**

Run `git diff --check`, confirm no signing material or generated APK is staged, then commit the changelog and any final test adjustment.
