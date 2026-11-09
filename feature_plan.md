# Feature Plan: Midnight Day-Rollover & Auto-Navigation on Meal Log

## Goal
Fix midnight desynchronization and stale view behavior across the day boundary (00:00:00 local time):
1. **Midnight Day-Rollover & HUD Reset (No Forced Navigation):** At 00:00 local time, only the live feed (`dateIso == null`) transitions to the new day: the Top HUD consumed metrics reset to 0 (0 kcal, 0 ml water, 0g macros) and the timeline refreshes to today's slot. **Never force-navigate the user away at 00:00** if they are viewing a past/historical date.
2. **Auto-Navigation on Log (`ParseAndLogMealUseCase`):** When the user logs a new meal (or water), it is always saved for today. If the user was viewing a past date or stale view, automatically navigate to today (`LogKey()`) upon meal logging so the new meal is immediately visible.
3. **App Resume / Wake-up Resilience:** Detect date changes when returning from background or sleep without jarring navigation interruptions.

---

## Slices

### Slice 1: Reactive Day Rollover & Midnight Boundary Detection
- **Capability:** Provide a reactive `CurrentDateFlowProvider` in `core:common` that emits the current `LocalDate` on subscription and on local midnight crossing (calculating time to next midnight + heartbeat). Pure date tracking only; **no navigation**.
- **Layers Touched:** `core:common` (`ClockProvider.kt`, `CurrentDateFlowProvider.kt`), `core:common:di`.

### Slice 2: Dynamic Live Mode in `FeedViewModel` & Instant HUD / Timeline Reset
- **Capability:** In `FeedViewModel`, when in live mode (`dateIso == null`), reactively observe `CurrentDateFlowProvider`. At 00:00:00, switch HUD and DailyLog observers to the new day, reset consumed metrics to 0, refresh timeline to today's active slot, and trigger a silent remote refresh for today. Does not affect users viewing historical dates.
- **Layers Touched:** `feature:feed:presentation` (`FeedViewModel.kt`, `FeedContract.kt`), `feature:feed:presentation:di`, `feature:feed:ui` (`FeedScreen.kt`).

### Slice 3: Auto-Navigation to Today on `ParseAndLogMealUseCase` Completion
- **Capability:** When `ParseAndLogMealUseCase` (or water logging) finishes saving a meal for today, verify if the currently displayed date matches `savedMeal.date`. If the user is viewing a past date or stale view, emit `FeedEffect.NavigateToToday` to navigate the app (`AppNavigator.switchTopLevel(LogKey())`) to today's live feed and scroll to bottom.
- **Layers Touched:** `feature:feed:presentation` (`FeedViewModel.kt`, `FeedContract.kt`), `feature:feed:ui` (`FeedScreen.kt`), `client:shared` (`App.kt`).

---

## Open Questions & Decisions
1. **No Midnight Auto-Navigation:** Confirmed. At 00:00:00, the user is never forcibly navigated away. Auto-navigation ONLY occurs when the user actively logs a meal via `ParseAndLogMealUseCase` (or water logging).
2. **Historical View Remains Intact:** If a user is reading yesterday's log (`dateIso != null`), crossing midnight does not change their screen or navigate them away.
