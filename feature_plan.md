# Feature Plan: Offline-First Reactive Stats & Tab Focus Sync

## Goal
Transform the Stats tab from a remote-cache-only screen into a fully offline-first reactive feature aligned with the Feed architecture:
1. **Offline-First DB Observation:** Back `StatsRepositoryImpl` with `MealHistoryReader` (Room SQLite Flow) so that local meal and macro logs immediately update Stats charts, streaks, and activity without requiring a server round-trip.
2. **Seamless Tab Focus & Lifecycle Update:** Ensure `StatsViewModel` and `StatsRoute` immediately render the latest state upon tab navigation / focus return, with Pull-to-Refresh acting as a background server sync.
3. **Mock Backend Macro Fix:** Correct the macro property keys in `MockBackendRouter` so Protein, Carbs, and Fat metrics chart actual values.

---

## Slices

### Slice 1: Offline-First Reactive Stats Repository & Mock Backend Fix
- **Capability:** `StatsRepositoryImpl` observes live local SQLite meals & hydration via `MealHistoryReader`, overlaying local daily totals onto the active range (7D/30D) and updating today's activity tier; `MockBackendRouter` macro keys are fixed.
- **Layers Touched:** `:feature:stats:data`, `:mock-backend`, `:feature:feed:api`.

### Slice 2: Screen Focus Lifecycle & Presentation Reactive Refresh
- **Capability:** `StatsRoute` and `StatsViewModel` handle screen focus / tab entry to refresh stats in background while immediately rendering up-to-date state from the hot `StateFlow`, with manual pull-to-refresh invoking server sync.
- **Layers Touched:** `:feature:stats:presentation`, `:feature:stats:ui`.

---

## Architectural Decisions & Open Questions
1. **Cross-Module API Dependency:** `:feature:stats:data` depends on `:feature:feed:api` (via `MealHistoryReader`), strictly adhering to architectural boundary rules (`features depend only on other features' api`).
2. **Local Precedence & Overlay:** Local SQLite entries for today always overlay/supplement the remote series point for today, ensuring instant feedback upon logging meals offline.
