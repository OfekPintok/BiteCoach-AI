# Feature Plan: Water Item Card & Meal Stacking Behavior Correction

## TL;DR (Bottom Line)

### 1. What Changed (Plain English)
We are introducing a specialized hydration card widget for water entries, conforming to the exact Stitch design specifications without food macronutrient bars. We are also correcting feed meal behavior so that logging items within the same meal time slot stacks the food and water entries under a single consolidated summary wrapper (summary card, coach tip, and confirmation checkmark), while displaying total accumulated hydration in the summary card.

### 2. Data Flow Diagram
```
User Action (+1 Glass Tap or Chat Prompt) -> Log/Parse Pipeline -> MealRepository -> FeedTimelineMapper -> FeedViewModel (Stacked Slot State) -> FeedScreen (WaterItemCard + Consolidated MealSummary)
```

### 3. New/Modified Contracts Dictionary
| Interface / Model | Role Description |
| :--- | :--- |
| `FeedItemUi.WaterItem` | UI timeline item representing a logged hydration entry with volume, daily goal impact, and container metadata. |
| `FeedTimelineMapper` | Maps daily slotted meals into a single summary per meal slot, stripping intermediate summary wrappers and consolidating totals (including water). |
| `MealSummary` (updated) | Extended to expose accumulated hydration (`waterMl`, glass equivalents) alongside calorie and macronutrient totals. |
| `AddWaterGlassUseCase` (updated) | Creates and saves a timestamped optimistic water meal entry to the active meal slot instead of only mutating standalone counters. |

---

## Stitch UI Asset Extraction & Specification

The Stitch screen assets for **BiteCoach AI - Standalone Water Item Card Widget** (`1ce303f0099a41e3871d07148d781d7e`) have been downloaded and decoded:
- **Screenshot Asset:** [water_card.png](file:///Users/ofekpintok/.gemini/antigravity-cli/brain/612dd290-8a52-4554-b819-721110b39187/stitch/water_card.png) (2560 × 2048 px)
- **HTML Specification:** [water_card.html](file:///Users/ofekpintok/.gemini/antigravity-cli/brain/612dd290-8a52-4554-b819-721110b39187/stitch/water_card.html)

### Stitch Design Tokens & Anatomy
* **Card Container:** `rounded-2xl` (16.dp), `SurfaceContainerLowest` (`#ffffff`), `border border-outline-variant/40` (`#bbcabf40`), subtle elevation (`shadow-sm`).
* **Leading Icon Squircle:** 44×44 dp, `rounded-2xl` (or 14.dp shape), soft gradient `sky-50` to `sky-100` (`#F0F9FF` to `#E0F2FE`), border `sky-200` (`#BAE6FD`), containing `water_full` / `water_drop` in `#0284C7` (Water Blue).
* **Title & Subtitle:** Bold title (e.g. "Glass of Water", "Sports Bottle", "Hydro Flask Jug", "Sparkling Water") with subtitle ("1 serving • 💧 ~250 ml").
* **Volume Pill (replaces Calorie Pill):** Pill badge `rounded-full`, bg `sky-50`, border `sky-200`, text `sky-800` (`#075985`), droplet icon + volume string (`250 ml`, `500 ml`, `1.0 L`).
* **Zero Macro Badges:** Macronutrient bars and pills (protein, carbs, fat) are omitted entirely.
* **Hydration Impact Banner:** Divider line + check circle (`#0284C7`), text "+1 glass toward daily goal" and "X / Y glasses".

---

## Architectural Analysis: Problem & Solution

### Current Behavior (Duplicate Summaries)
Currently, `FeedTimelineMapper` iterates through each `Meal` within a `SlottedMeals` group and unconditionally emits:
`UserMessage -> AiOpening -> FoodItem(s) -> MealSummary -> CoachTip -> LoggedRow`.

When multiple items are logged within the same meal slot (e.g., pizza followed by salad or water):
```
CURRENT BEHAVIOR (DUPLICATE SUMMARIES):
┌───────────────────────────────┐
│ Slot: Lunch                   │
│  ├── User: "i ate pizza"      │
│  ├── AI: "Got it, logged..."  │
│  ├── FoodCard: Pizza          │
│  ├── [!] MealSummary #1       │  <-- DUPLICATED
│  ├── [!] CoachTip #1          │  <-- DUPLICATED
│  ├── [!] LoggedRow #1         │  <-- DUPLICATED
│  ├── User: "glass of water"   │
│  ├── AI: "Hydration logged!"  │
│  ├── FoodCard (shows 0 macros)│  <-- WRONG CARD
│  ├── [!] MealSummary #2       │  <-- DUPLICATED
│  ├── [!] CoachTip #2          │  <-- DUPLICATED
│  └── [!] LoggedRow #2         │  <-- DUPLICATED
└───────────────────────────────┘
```

### Corrected Behavior (Stacked Meal with Single Terminal Summary)
```
CORRECTED BEHAVIOR (STACKED MEAL WITH WATER CARD & SINGLE SUMMARY):
┌────────────────────────────────────────┐
│ Slot: Lunch                            │
│  ├── User: "i ate pizza"               │
│  ├── AI: "Got it, logged..."           │
│  ├── FoodCard: Pizza (600 kcal)        │
│  ├── User: "+1 glass of water"         │  (or from HUD tap)
│  ├── AI: "Logged 1 glass of water."    │
│  ├── WaterItemCard (250 ml, Stitch UI) │
│  └── Consolidated Meal Wrapper:        │
│       ├── MealSummary (600 kcal,       │
│       │    P/C/F + 💧 250 ml Hydration)│
│       ├── CoachTip (Consolidated)      │
│       └── LoggedRow (600 kcal + 250 ml)│
└────────────────────────────────────────┘
* Distinct meal slots (e.g., Breakfast vs Lunch) retain their own independent summaries.
```

---

## Vertical Splits

### Vertical 1: Hydration Item Card UI Component (`WaterItemCard`) & Summary Hydration Display
- Implementation of `WaterItemCard` in CMP conforming strictly to Stitch screen tokens.
- Update `MealSummaryCard` to include a total hydration row / badge displaying `💧 X ml` (and glass equivalent) whenever `totals.waterMl > 0`.
- Formatters for hydration volume and daily goal progress.

### Vertical 2: Slot-Level Meal Stacking & Single Terminal Summary
- Refactor `FeedTimelineMapper`: within any `SlottedMeals` group, strip intermediate summaries, coach tips, and logged rows from earlier meals in the same slot.
- Aggregate totals across all items in that meal slot (calories, protein, carbs, fat, and water).
- Render a single consolidated summary wrapper (`MealSummary`, `CoachTip`, `LoggedRow`) at the end of the slot.
- Guarantee that meals in different meal slots (e.g. Breakfast vs Lunch) do NOT merge and each maintain their own independent summary wrapper.

### Vertical 3: Water Logging Pipeline (Direct Action + AI Parse)
- **Scenario 1 (Direct App / HUD Action):** Update `AddWaterGlassUseCase` and `FeedViewModel.handleAddWaterGlass()` to log an optimistic water `Meal` into `MealRepository` (with standard 250 ml volume, 0 kcal, 💧 emoji, and timestamped slot), causing it to appear as a `WaterItemCard` stacked in the active meal slot.
- **Scenario 2 (LLM / Chat Natural Language):** When the LLM parses natural language water or hydration entries (e.g. "drank 500ml water", "sports bottle"), map items where `macros.calories == 0 && macros.waterMl > 0` directly to `FeedItemUi.WaterItem`.

---

## Implementation Phases & Verification Gates

```mermaid
flowchart TD
    subgraph Gate1["Gate 1: Domain, Contracts, Stacking Logic & TDD"]
        G1_1["1.1 Update FeedContract (FeedItemUi.WaterItem, MealSummary hydration)"]
        G1_2["1.2 Refactor FeedTimelineMapper (Slot-level stacking & single summary)"]
        G1_3["1.3 Update AddWaterGlassUseCase (Persist optimistic water meal to slot)"]
        G1_4["1.4 FeedTimelineMapperTest & FeedViewModelTest Verification"]
        G1_1 --> G1_2 --> G1_3 --> G1_4
    end

    subgraph Gate2["Gate 2: Compose UI, Stitch Styling & End-to-End Validation"]
        G2_1["2.1 Implement WaterItemCard Composable (Stitch tokens, squircle, pill)"]
        G2_2["2.2 Update MealSummaryCard Composable (Add hydration indicator)"]
        G2_3["2.3 Integrate WaterItem into FeedScreen LazyColumn"]
        G2_4["2.4 Run full Gradle test suites & verify both scenarios"]
        G2_1 --> G2_2 --> G2_3 --> G2_4
    end

    Gate1 --> Gate2
```

### Gate 1: Domain Models, Contracts, Stacking Logic & Unit Tests (TDD)
1. **Contracts & Models:**
   - Add `FeedItemUi.WaterItem` to `FeedContract.kt` containing:
     - `mealClientId: String`
     - `item: MealItem`
     - `volumeMl: Int`
     - `glassesAdded: Double`
     - `totalDayGlassesConsumed: Double`
     - `glassGoal: Int`
   - Ensure `FeedItemUi.MealSummary` passes slot-aggregated `totals.waterMl`.
2. **Timeline Stacking Logic (`FeedTimelineMapper`):**
   - In `FeedTimelineMapper.kt`:
     - Iterate through `slottedMeals`.
     - For each `slot`:
       - Emit `SlotHeader`.
       - For each `meal in slotted.meals`:
         - Emit `UserMessage` & `AiOpening` (if present).
         - For each `item in meal.items`:
           - If item is hydration (`macros.calories == 0 && macros.waterMl > 0`), emit `FeedItemUi.WaterItem`.
           - Otherwise, emit `FeedItemUi.FoodItem`.
       - **At the end of the slot:** compute aggregated `slotTotals = sum(meal.totals)` and emit ONE `MealSummary`, ONE `CoachTip` (latest non-blank tip), and ONE `LoggedRow`.
3. **Optimistic Water Logging:**
   - Update `AddWaterGlassUseCase.kt` to construct an optimistic `Meal` for 250 ml water and persist it via `mealRepository.saveOptimisticMeal(meal)`.
4. **Verification for Gate 1:**
   - Write unit tests in `FeedTimelineMapperTest` and `FeedViewModelTest.kt` verifying:
     - Logging pizza then salad in the same slot results in 1 user message + 1 opening + 1 food card, followed by the next message + opening + card, terminated by exactly ONE combined `MealSummary`.
     - Logging items across 2 different slots (e.g. Lunch and Dinner) produces distinct summaries for each slot.
     - Direct "+1 glass" creates a `WaterItem` stacked in the current slot.
     - LLM natural language "water" input creates a `WaterItem` with exact volume.

### Gate 2: Compose UI Implementation, Stitch Styling & Integration
1. **`WaterItemCard` Composable:**
   - Implement `WaterItemCard(item: FeedItemUi.WaterItem, modifier: Modifier)` in `FeedScreen.kt`:
     - 44×44 dp squircle with soft sky gradient and water drop icon.
     - Dynamic volume pill badge (`250 ml`, `500 ml`, etc.) replacing the calorie badge.
     - Subtle hydration impact banner (`+X glass(es) toward daily goal` & `X / Y glasses`).
2. **`MealSummaryCard` Hydration Integration:**
   - In `FeedScreen.kt`, if `item.totals.waterMl > 0`, render a hydration indicator pill/row (`💧 250 ml` / `💧 500 ml`) alongside the macronutrient pills and ratio bar.
3. **Feed Integration & Verification:**
   - Register `is FeedItemUi.WaterItem -> WaterItemCard(...)` in `FeedScreen`'s `LazyColumn`.
   - Run `./client/gradlew -p client testMockDebugUnitTest` and `:feature:feed:presentation:allTests` to ensure 100% build and test pass.
