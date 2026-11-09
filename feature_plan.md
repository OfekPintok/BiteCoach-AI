# Feature Plan: Epic 6 — Stats (Trends, Streaks & Achievements)

## Goal
Implement Epic 6: the Stats tab (third bottom bar navigation tab) as a read-only analytics and achievements hub:
1. **Trend & Goal Charting:** Dynamic 7D vs 30D timeframe toggle, 5 metric filters (Calories, Protein, Carbs, Fat, Water) with benchmark goal lines, rendering a custom Compose `Canvas` vertical bar chart for 7D and smooth Bezier area/line chart for 30D.
2. **3-Tier Streaks & 7-Day Activity Strip:** Streak calculation engine (Bronze = logging, Silver = 100%+ water, Gold = calories within ±15% of goal) with today-in-progress handling and tier precedence, accompanied by a 7-day visual activity strip showing the highest achieved tier per day.
3. **Metallic Pill Badges & Offline-First Persistence:** Achievement progress cards with metallic tier styling (Gold, Silver, Bronze gradients), unlocked states and progress fractions (`x/y`), backed by offline caching and computed in `mock-backend`.

---

## Slices

### Slice 1: Timeframe Trends & Custom Canvas Charting (7D Bar / 30D Area)
- **Capability:** Fetch and cache stats series for 7D and 30D across Calories, Protein, Carbs, Fat, and Water; support timeframe and metric selection; render custom `Canvas` vertical bar chart (7D) and smooth Bezier area/line chart (30D) with target goal line and pull-to-refresh.
- **Layers Touched:** `:core:designsystem`, `:mock-backend`, `:feature:stats:{api, domain, data, presentation, ui}`, `:shared` (`App.kt`, `AppModule.kt`).

### Slice 2: 3-Tier Streaks Engine & 7-Day Activity Strip
- **Capability:** Implement and test `StreakRules` across Bronze (>=1 entry), Silver (water >= 100%), and Gold (calories within ±15%) with today-in-progress rules and tier precedence; render 3 streak overview tiles and the 7-day interactive activity strip.
- **Layers Touched:** `:feature:stats:{domain, data, presentation, ui}`, `:mock-backend`.

### Slice 3: Metallic Pill Badges & Milestone Progress
- **Capability:** Track and display tier-colored metallic pill badges (Bronze, Silver, Gold gradients, flame icon, 50% opacity for locked + progress counters) with milestone evaluation and empty/error state resilience.
- **Layers Touched:** `:feature:stats:{domain, data, presentation, ui}`, `:mock-backend`.

---

## Architectural Decisions & Open Questions
1. **Mock Backend Computation:** `GET /api/v1/stats?range=7D|30D` in `MockBackendRouter` computes daily series, streaks, activity strip, and badge achievements directly from existing in-memory meals, water logs, and profile goals.
2. **Offline-First Persistence:** Cache the latest fetched stats payload in DataStore (`PreferencesStore`) to ensure instant offline launch with background refresh on tab open or pull-to-refresh.
3. **Zero Third-Party Chart Dependencies:** Custom `Canvas` implementations using native Compose Multiplatform primitives for exact Stitch design alignment and zero extra dependencies.
4. **Navigation Integration:** Connect `StatsKey` in `client/shared/App.kt` to `StatsRoute` while maintaining clean bottom-bar state synchronization.
