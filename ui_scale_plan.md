# Feature Plan: UI Scale & Responsiveness Overhaul (Multi-Device Adaptability)

## Goal
Resolve real-device UI scaling, wrapping, and layout glitches across all screen sizes (small to large, including accessibility font scaling and RTL/Hebrew), fix the jarring Onboarding Step 2 -> 3 "Maybe Later" screen push, and restore the visual fidelity of the Stitch design across Onboarding, Feed/Log, Navigation, and Modals.

---

## Slices

### Slice 1: Onboarding Visual Hierarchy, Chart Alignment & Stable Step Transitions
- **Capability:** Stabilize Onboarding footer height across all 3 steps so swiping between Step 2 and Step 3 never shifts or pushes the screen content up; eliminate top-bar "Ski\np" wrapping on Step 2; fix the weekly calorie bar chart so the Sunday bar never collides with the target label; make card heights and spacing adaptively scale for small and tall screens.
- **Layers Touched:** `:feature:onboarding:ui`, `:feature:onboarding:presentation`.

### Slice 2: Feed / Log Screen Layout, Macro Pill Responsiveness & Shell Insets
- **Capability:** Remove the erroneous 42dp artificial indentation on `UnifiedMealCard` and AI cards (reclaiming 42dp of width); eliminate `MacroPillBar` overflow and right-edge clipping so food titles and macros display without truncation; prevent awkward text wrapping on `Macronutrient Breakdown` ("P") and `Remaining Today`; fix bottom bar navigation insets so tabs are never squashed on gesture/button navbars, and add keyboard `imePadding` to chat input.
- **Layers Touched:** `:feature:feed:ui`, `:shared` (`App.kt`), `:core:designsystem`.

### Slice 3: Small-Device & Font-Scaling Hardening across Sheets & Cards
- **Capability:** Add vertical scrolling and bounds protection to `BodyMetricsWizardContent`, `EditPortionsSheet`, and `AddNoteSheet` to prevent content cut-off on compact screens and when virtual keyboards open; audit and add `TextOverflow.Ellipsis` and single-line constraints to Stats streak tiles, Profile metric steppers, and HUD macro labels.
- **Layers Touched:** `:feature:profile:ui`, `:feature:feed:ui`, `:feature:stats:ui`.

---

## Architectural Decisions & Open Questions
1. **Footer Stability in Onboarding:** Instead of conditionally inserting "Maybe Later" only on the last step (which expands the footer from ~78dp to ~135dp and abruptly shrinks the pager's height), the footer maintains a constant layout height across all 3 steps with a reserved secondary slot. Swiping between pages has zero vertical layout jitter.
2. **Top Bar Header on Step 2:** In the Stitch design (`onboarding.html`), the "🔥 Active Streaks" badge was shown only on the milestone streaks step, while "Skip" was present on earlier steps. We will give "Skip" `maxLines = 1, softWrap = false` and ensure the top bar never cramps the logo or actions regardless of screen width.
3. **Feed Card Indentation:** In `FeedScreen.kt`, `padding(start = 42.dp)` was applied to `UnifiedMealCard`, but there is no avatar beside the card. Removing this restores 42dp of critical horizontal width, immediately solving macro pill clipping and summary text wrapping.
4. **Bottom Bar Navigation Insets:** Instead of chaining `.navigationBarsPadding().height(64.dp)` on the `Row` (which subtracts navigation bar height from 64dp, leaving tabs squashed to 16-30dp), `.navigationBarsPadding()` is placed on the outer `Surface` with a minimum content height of 60dp for the tabs row.
