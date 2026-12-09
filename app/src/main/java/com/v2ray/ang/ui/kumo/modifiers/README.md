# KUMO UI Modifiers

## Overview
Shared Compose `Modifier` extensions implementing KUMO's tactile click/toggle interaction feedback (touch press scaling, pointer hover tint, keyboard/D-pad focus rings, reduced-motion compliance) and obsidian inset-grouped card surface styling.

## Interface
- `[AppleClickable.kt:appleClickable]`: `Modifier.appleClickable(...)` multi-modal clickable modifier providing animated press scale/alpha, hover/press surface overlays, high-contrast keyboard/D-pad focus ring, and semantic `Role` / `onClickLabel`.
- `[AppleClickable.kt:kumoToggleable]`: `Modifier.kumoToggleable(...)` single-node toggleable modifier combining hover/press overlays, focus ring drawing, and `toggleable` semantics for switch and checkbox rows.
- `[AppleClickable.kt:kumoCard]`: `Modifier.kumoCard(...)` surface modifier applying continuous rounded clipping, obsidian background fill, and hairline border stroke.

## Invariants
- `[AppleClickable.kt:appleClickable]`: Respects `LocalReducedMotion.current` by suppressing press scale-down and switching animations to `snap()`; dims disabled controls to `0.45f` alpha; suppresses default Material ripple (`indication = null`); draws `KumoColor.FocusRing` (`KumoBorder.focus`) only when `isFocused && enabled`.
- `[AppleClickable.kt:kumoToggleable]`: Shares a single `MutableInteractionSource` across `hoverable` and `toggleable` with `indication = null`, uses `snap()` animation specs under `LocalReducedMotion.current`, and draws the focus ring only when `isFocused && enabled`.
- `[AppleClickable.kt:kumoCard]`: Applies `clip`, `background`, and `border` using the same `shape` parameter.

## Side Effects
- None

## Verification
- Run: `./gradlew :app:testPlaystoreDebugUnitTest`
