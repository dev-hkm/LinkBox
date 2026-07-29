# LinkBox Motion Overhaul Design

**Status:** Approved by the user's standing execute-without-questions instruction  
**Date:** 2026-07-29  
**Scope:** App-wide Compose motion and transition behavior

## Problem

The current navigation transition combines screen translation and scaling for every
route. Enter and exit durations differ, which makes the outgoing and incoming
surfaces move out of phase and can expose the host background. The scale transform
also re-rasterizes text and icons. In the library, default `animateItem()` behavior
adds fade and placement animations to every visible card during search, filtering,
and sorting. A separate press scale compounds the amount of concurrent work.

The result can feel busy, flash between surfaces, and stutter on devices with less
GPU headroom even though each animation is individually small.

## Motion principles

- One motion owner per interaction; never stack screen scale, slide, and fade.
- Top-level navigation is spatially neutral and switches atomically.
- Add and edit are forward tasks and use one short horizontal translation only.
- Back navigation mirrors the forward translation.
- No screen fades, blur, bounce, overshoot, or animated background exposure.
- Large library updates never animate opacity; stable items may animate placement.
- Press feedback uses Material ripple and haptics, not content scaling.
- Reduced motion uses immediate state changes through `snap()`.
- Built-in Material component motion remains for dialogs, sheets, switches, chips,
  navigation indicators, and snackbars.

## Architecture

`LinkBoxMotion` becomes the single policy object for duration, easing, navigation
offset, and list placement. It exposes named specs instead of generic arbitrary
tweens. Navigation transitions are declared per route: top-level destinations use
`EnterTransition.None` and `ExitTransition.None`; editor destinations use the
policy's short slide. The `NavHost` no longer owns a global transition.

`LinkCard` removes its graphics scale animation and restores a bounded Material
ripple. Library items provide explicit `animateItem` specs with opacity animation
disabled. Reduced-motion mode disables placement animation as well.

The app host and every full-screen destination continue painting an opaque Material
surface, so no window background is visible during a route change.

## Performance boundaries

- Navigation animation duration is at most 200 ms.
- Translation is capped to a small fraction of screen width.
- No infinite animations or animation-driven network/data work.
- No per-frame allocation outside Compose animation primitives.
- Stable item keys remain mandatory.

## Verification

- Unit tests assert normal and reduced motion policies.
- Compose tests verify card interaction remains clickable without scale transforms.
- Existing compact-width and large-font layout tests remain green.
- Run the full unit suite, lint with warnings as errors, debug assembly, and
  minified release assembly.
- Device/emulator frame pacing remains a separate physical-runtime check when an
  Android target is available.
