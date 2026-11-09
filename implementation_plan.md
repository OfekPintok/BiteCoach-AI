# BiteCoach Client: End-to-End App Implementation Plan (v3)

**Target:** Android first, using KMP + Compose Multiplatform. Code goes in `commonMain` unless it is platform-bound.
**Repos touched:** [android-ai-sdk/](file:///Users/ofekpintok/dev/BiteCoach-main/android-ai-sdk) (Epic S) and [client/](file:///Users/ofekpintok/dev/BiteCoach-main/client) (Epics 0–9)
**Process:** Epics → Phases → strict TDD gates. Each gate needs your approval before work continues.
**Scope (v3):** The whole app, end to end: first-run onboarding carousel → authentication → profile goal setup (onboarding mode) → main shell with **3 bottom tabs (Log / Profile / Stats)** and a **hamburger drawer** (daily chat history + Settings gateway).

````carousel
![3-Step Onboarding Carousel](/Users/ofekpintok/.gemini/antigravity-cli/brain/b588a9c2-2c9d-4f0d-b4b4-a9103b6fcbde/designs/onboarding.png)
<!-- slide -->
![Authentication (Sign Up / Log In)](/Users/ofekpintok/.gemini/antigravity-cli/brain/b588a9c2-2c9d-4f0d-b4b4-a9103b6fcbde/designs/auth.png)
<!-- slide -->
![Profile & Goals](/Users/ofekpintok/.gemini/antigravity-cli/brain/b588a9c2-2c9d-4f0d-b4b4-a9103b6fcbde/designs/profile_closed.png)
<!-- slide -->
![Daily Feed – full screen](/Users/ofekpintok/.gemini/antigravity-cli/brain/b588a9c2-2c9d-4f0d-b4b4-a9103b6fcbde/designs/feed.png)
<!-- slide -->
![Empty State Assistant Card](/Users/ofekpintok/.gemini/antigravity-cli/brain/b588a9c2-2c9d-4f0d-b4b4-a9103b6fcbde/designs/empty.png)
<!-- slide -->
![Settings](/Users/ofekpintok/.gemini/antigravity-cli/brain/b588a9c2-2c9d-4f0d-b4b4-a9103b6fcbde/designs/settings.png)
````

## 0. Decisions Log

| # | Decision |
|---|---|
| Q1 | **Fix the SDK first** (Epic S), before any client work |
| Q2 | **Swappable mock backend.** It works at the HTTP-engine level, and a product flavor picks mock or real, so switching never touches feature code (§2.5). |
| Q3 | **Navigation 3** |
| Q4 | **Room as the offline-first SSOT**, with optimistic UI and background sync |
| Q5 | **Composite build** (`includeBuild("../android-ai-sdk")`) |
| Q6 | **Fixed 250ml glass.** "+ Glass" logs water locally with **no LLM call**. Any other amount ("half a bottle") goes through the LLM as free text. The hydration bar is drawn in glass segments. |
| Q7 | **A history day opens its full feed in read-only mode** |
| Q8 | **FCM push notifications** sent by the server (the SSOT). This is the **last epic**. The client no longer uses SSE `/coach/stream`. The onboarding "Enable Smart Nudges" step only requests the OS permission (Android 13+ `POST_NOTIFICATIONS`); token registration lands in the Push epic. |
| Q9 | ~~Dev JWT~~ → **Real session from Epic 2 (Auth).** `SessionTokenProvider` is backed by DataStore. A 401 from any API clears the session and routes back to Auth. The dev JWT stays only as the mock-flavor seed user. |
| Q10 | **Navigation (v3):** 3 bottom tabs — **Log**, **Profile**, **Stats** — plus a top-left **hamburger drawer** holding past daily chat threads (Today, Yesterday, older dates → read-only feed) and a fixed bottom **Settings (gear icon)** entry. |
| Q11 | **First-run gate:** `Onboarding carousel` (once per install) → `Auth` → `Profile (onboarding mode)` (only while `goalsConfigured == false`) → `Main shell`. The start destination is computed from persisted state, so killing the app mid-flow resumes at the right step. |
| Q12 | **Stats is read-only and server-computed** (`GET /api/v1/stats`): 7D/30D trends, 3-tier streaks (Bronze = logging, Silver = 100%+ water, Gold = calories within ±15%), 7-day activity strip and badge progress. The mock backend computes the same from its in-memory meals. Stats never drills into individual meal logs. |
| Q13 | **Google Sign-In in Epic 2 (Auth):** Implemented via Android Credential Manager (`GoogleIdTokenProvider` interface in `:feature:auth:domain` / platform adapter in `androidMain`, fake token provider in `mock` flavor & unit tests) + `POST /auth/google` (`{idToken}` → session JWT). The "Continue with Apple" button is hidden on Android. |
| Q14 | **Onboarding & Stats Emojis vs. Vectors:** Original emojis from the Stitch HTML and PRD (`🔥` Active Streaks & Metallic Pill Badges, `🥇🥈🥉` streak medals, `💧` Hydration Check, `🥗` Proactive Coach, `🥚🍞` food `EmojiAvatar`s) are kept as emojis; all structural UI icons (`auto_awesome`, `notifications_active`, `arrow_forward`, `mail`, `lock`, `visibility`, `info`, `check_circle`, etc.) use `BiteCoachIcons` vectors. |
| Q15 | **Epic Order:** Onboarding + Auth runs next as **Epic 2** (before **Epic 3: Daily Feed**) so root navigation, session management, and 401 handling are in place for all subsequent screens. |
| Q16 | **Metric Units Locked for MVP:** Per PRD §4, the MVP is strictly locked to Metric units (`cm`, `kg`, `g`, `ml`, `L`). Settings focuses on Proactive Coach Notifications, App & Coach Language (`System` / `English` / `עברית`), About & Support, and Account Actions (`Log Out` + `Delete Account`). |

---

## 1. Epic Roadmap

```mermaid
flowchart LR
    S["ES SDK Alignment ✅"] --> E0["E0 Foundation ✅"] --> E1["E1 Profile ✅"] --> E2["E2 Onboarding + Auth"] --> E3["E3 Feed"] --> E4["E4 Quick Suggestions"] --> E5["E5 Drawer: History + Settings gateway"] --> E6["E6 Stats"] --> E7["E7 Settings"] --> E8["E8 Hardening"] --> E9["E9 Push (FCM)"]
```

---

## 2. Architecture

### 2.1 Module Structure

```
client/
├── build-logic/convention/      # Convention plugins (all build config in one place)
├── androidApp/                  # Android entry point; flavors: mock | real (dimension "backend")
├── shared/                      # App shell (CMP): theme root, NavDisplay, bottom bar, drawer host, DI graph
├── mock-backend/                # In-process fake server (MockEngine routes + in-memory DB + FakeMealParser)
├── core/
│   ├── common/        # AppResult/AppError, DispatcherProvider, Clock/TimeZone provider, IdGenerator
│   ├── model/         # Shared value types: MacroNutrients, MealSlot, DailyGoals, Hydration constants
│   ├── network/       # HttpClient factory (engine injected!), auth plugin, safeApiCall, error mapping
│   ├── database/      # Room KMP DB, entities, DAOs, migrations
│   ├── datastore/     # DataStore KMP (session token, prefs)
│   ├── sync/          # SyncScheduler contract (common) + WorkManager impl (androidMain)
│   ├── ai-parser/     # MealParser contract (common) + BiteCoachSdkClient adapter (androidMain)
│   ├── designsystem/  # Theme (Stitch tokens), typography (Inter / Plus Jakarta Sans), atoms
│   ├── ui/            # Formatters, preview fixtures, shared UI utils
│   ├── navigation/    # NavKey base, Navigator contract, entry-provider registration
│   └── testing/       # Fakes, TestClock, TestDispatcherProvider, fixtures, MockEngine helpers
└── feature/
    ├── onboarding/    { api, domain, data, presentation, ui }   # 3-step carousel, first-run flag     (E2)
    ├── auth/          { api, domain, data, presentation, ui }   # Sign Up / Log In, session           (E2)
    ├── profile/       { api, domain, data, presentation, ui }   # Goals & Targets, dual-mode          (E1 ✅, onboarding mode in E2)
    ├── feed/          { api, domain, data, presentation, ui }   #                                      (E3)
    ├── suggestions/   { api, domain, data, presentation, ui }   #                                      (E4)
    ├── history/       { api, domain, data, presentation, ui }   # Hamburger drawer: daily threads + Settings entry (E5)
    ├── stats/         { api, domain, data, presentation, ui }   # Trends, streaks, badges             (E6)
    ├── settings/      { api, domain, data, presentation, ui }   # Notifications, language, about, account (E7)
    └── notifications/ { api, domain, data, presentation, ui }   # FCM                                 (E9)
```

### 2.2 Dependency Rules (encapsulation through contracts)

```mermaid
flowchart TD
    subgraph FeatureX["feature:X"]
        UI["ui"] --> PRES["presentation (ViewModel)"]
        PRES --> DOM["domain"]
        DATA["data"] --> DOM
        DOM --> API["api (public contract)"]
    end
    OTHER["feature:Y (any layer)"] -->|"only via"| API
    DATA --> CORE["core:network / database / datastore / sync / ai-parser"]
    UI --> DS["core:designsystem / core:ui"]
    SHELL["shared (app shell)"] --> UI
    SHELL --> DATA
    APP["androidApp (flavor)"] -->|"mock flavor only"| MOCK["mock-backend"]
    APP --> SHELL
```

| Rule | How it's enforced |
|---|---|
| Features depend on each other **only** through `:feature:*:api` | A convention-plugin check fails the build otherwise |
| `api` holds only the public surface: nav keys, read/command interfaces, a few models | Example: `profile:api.DailyGoalsProvider`, `feed:api.MealLogger`, `feed:api.MealHistoryReader` |
| `domain` is pure Kotlin and owns entities, repository interfaces and use cases. `data` implements them. | No Ktor, Room or Compose in `domain` |
| Implementation classes are `internal`. Each layer exposes only its Koin `Module`. | `explicitApi()` is on for `api` and `domain` |
| Only `shared` and `androidApp` wire everything together | DI graph, Navigation 3 entry providers, flavor bindings |

### 2.3 Tech Stack

| Concern | Choice |
|---|---|
| DI | Koin 4 (KMP, `koin-compose-viewmodel`) |
| Networking | Ktor Client 3 + kotlinx.serialization. **The `HttpClientEngine` is injected by DI.** |
| Local SSOT | **Room KMP**: the UI reads only from Room, and writes go to Room first |
| Background sync | `SyncScheduler` contract → WorkManager (androidMain), with network constraint and exponential backoff |
| Key–value | DataStore KMP |
| Navigation | **Navigation 3 (CMP)**: `@Serializable` NavKeys, back stack owned by the shell |
| Date/time | kotlinx-datetime, with an injected `Clock` and `TimeZone` |
| Images | Coil 3 (avatar only) |
| Push | Firebase Cloud Messaging (Epic 6) |
| Tests | kotlin.test, coroutines-test, Turbine, Ktor MockEngine, in-memory Room (host tests), hand-written fakes first |

### 2.4 ViewModel Standard (UDF)

```kotlin
internal class FeedViewModel(/* use cases */) : ViewModel() {
    private val transient = MutableStateFlow(FeedTransientState())        // input text, open sheets
    val uiState: StateFlow<FeedUiState> = combine(
        observeHud(date), observeDailyLog(date), observeParseProgress(), transient,
    ) { hud, log, progress, t -> FeedUiStateMapper.map(mode, hud, log, progress, t) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), FeedUiState.Loading)

    private val _effects = Channel<FeedEffect>(Channel.BUFFERED)          // one-off events
    val effects = _effects.receiveAsFlow()

    fun onAction(action: FeedAction) { /* single entry point */ }
}
```
State is immutable and built only by `combine`. The mapper is a pure function. Screens are split into a stateful `Route` and a stateless `Screen(state, onAction)`.

### 2.5 Mock ↔ Real Backend Switch (Q2)

```mermaid
flowchart LR
    DS["Feature RemoteDataSources (Ktor)"] --> HC["HttpClient (core:network)"]
    HC --> ENG{"HttpClientEngine (DI)"}
    ENG -->|"real flavor"| OK["OkHttp engine → server"]
    ENG -->|"mock flavor"| ME["MockEngine → mock-backend routes → in-memory DB"]
    MP["MealParser (core:ai-parser)"] --> MPB{"DI binding"}
    MPB -->|"real"| SDK["BiteCoachSdkClient adapter"]
    MPB -->|"mock"| FMP["FakeMealParser"]
```

- **One switch:** the product flavor (`mockDebug`, `realDebug`, `realRelease`). Each flavor has its own `BackendModule.kt` that binds just two things: `HttpClientEngine` and `MealParser`.
- **Same code path in both modes.** Serialization, the auth header, error mapping, Room and sync all run identically. Only the transport changes.
- **The mock is cut off from release builds.** It comes in via `mockImplementation(project(":mock-backend"))`, so release builds don't contain it.
- **The mock backend implements the contract in §5.** It has seed fixtures (the design data: Avocado Toast, Oatmeal & 2 Eggs, a 7-day history) and a debug-only **chaos config** for latency, failure rate and forced 401/500. That lets you exercise the optimistic UI, retry and offline paths without a server.
- `FakeMealParser` returns keyword-based fixtures ("apple", "coffee", "water"…). It can also emit hallucination and network errors.

### 2.6 Offline-first & Optimistic UI (Q4)

```mermaid
sequenceDiagram
    participant UI
    participant Repo as MealRepository
    participant Room
    participant Sync as SyncScheduler/Worker
    participant API
    UI->>Repo: save(parsedMeal)
    Repo->>Room: insert(clientId=UUID, status=PENDING)
    Room-->>UI: Flow emits → card shown immediately
    Repo->>Sync: enqueue(clientId)
    Sync->>API: POST /meals (Idempotency: clientId)
    API-->>Sync: 201 {id}
    Sync->>Room: status=SYNCED, serverId=id
    Room-->>UI: "✓ Saved to Log"
```
- Every meal has a **client-generated `clientId`** (idempotency key), so a retry can never create a duplicate.
- Edits made while a meal is still `PENDING` are folded into the pending POST. Edits after sync become a PATCH.
- `FAILED` rows stay visible with a retry affordance. The worker retries automatically when the network comes back.
- `refresh(date)` merges server data but **never overwrites local `PENDING` or `FAILED` rows**.

### 2.7 Hydration Model (Q6)

- `WATER_GLASS_ML = 250` is a domain constant, not configurable.
- `glassGoal = ceil(goalMl / 250)`. The PRD default of 2500ml gives **10 glasses**. The design shows 8, so the bar will follow the goal instead.
- **Segmented bar:** one segment per glass. Partial amounts from free text (for example 1650ml) fill a fraction of the next segment. Label: "Hydration (6 of 10 glasses)" and "1.5L / 2.5L".
- **"+ Glass"** makes a manual meal holding one item ("Water", 💧, 250ml, 0 kcal). It's saved locally right away and synced with no LLM. Any other drink is logged as free text and the LLM reports its `water` ml.

---

## 3. TDD Workflow (applies to every epic)

```mermaid
flowchart LR
    A["Contracts: data classes + interfaces"] --> B["Write tests (red)"]
    B --> G1{"Your approval"}
    G1 --> C["Implement → green"]
    C --> G2{"Layer review"}
    G2 --> D["Next layer"]
```

| Phase | Step "a": contracts + tests (you approve) | Step "b": implementation |
|---|---|---|
| **1. Data** | Domain entities and repository interfaces (data implements them, so they come first), DTOs, data-source interfaces, mapper signatures, **mock-backend routes for the feature**. Tests: mappers, repositories, sync rules. | DTOs, data sources, mappers, repository implementations, mock routes, Koin module |
| **2. Domain** | Use-case signatures and their tests | Use cases |
| **3. Presentation** | `UiState`, `Action`, `Effect`, mapper signatures. Tests: ViewModel with Turbine, plus the pure mapper. | ViewModel and mapper |
| **4. UI** | Screen breakdown and previews list for review *(no UI tests for now)* | Composables, previews, nav wiring |

Definition of Done for each phase: all tests green, no `TODO()`s, `explicitApi` clean, the app runs in the `mock` flavor. **An epic closes only when you approve it.**

> [!IMPORTANT]
> **UI Asset & Localization Rules:**
> 1. **Vectors vs. Emojis:** Across all UI stages, always use the original vector icons (`ImageVector` matching the Stitch `material-symbols-outlined` icons such as `auto_awesome`, `check_circle`, `water_drop`, `tune`, `directions_walk`, `unfold_more`, `menu`, `close`, `check`, `add`, `remove`) — **never** substitute emojis or Unicode characters for UI icons unless explicitly specified (e.g., food item `EmojiAvatar`).
> 2. **No Hardcoded Strings:** Never use hardcoded user-facing strings in UI Composables. All UI strings must live in [`strings.xml`](file:///Users/ofekpintok/dev/BiteCoach-main/client/core/designsystem/src/commonMain/composeResources/values/strings.xml) and be resolved via `stringResource(Res.string.*)` so Hebrew localization can be added cleanly.

---

## 4. Epics

### Epic S: SDK Alignment (`android-ai-sdk`) ⟵ starts first
*Goal:* the SDK returns everything the feed needs, in one LLM round trip, matching PRD §5.2.

The SDK is a headless library, so its phases are **Contracts+Tests → Implementation → Integration**:

**S.1 Contracts and tests (you approve)**
- New public API (breaking change; version bumps to `0.2.0`):
  ```kotlin
  public data class MacroNutrients(val calories: Int, val protein: Double, val carbs: Double, val fat: Double, val waterMl: Int)
  public data class MealItem(val name: String, val emoji: String, val portionDescription: String, val grams: Int, val macros: MacroNutrients)
  public data class MealData(val openingText: String, val items: List<MealItem>, val totals: MacroNutrients, val coachTip: String)
  ```
- New wire contract (`ParseMealResponse` v2): `opening_text`, `coach_tip`, `items[].{name, emoji, portion, grams, cal, pro, carb, fat, water}`, with **macros as `Double`**.
- Test updates and additions:
  - `MealRequestTest`: maps every new field; the physics check uses Doubles (tolerance max(15 kcal, 20%)); negative or NaN macros → `HallucinationException`; `grams ≤ 0` → Hallucination
  - Proposed **lenient rules** (for your approval): blank `emoji` → "🍽️"; blank `opening_text` / `coach_tip` → `""` (the host decides what to show), not an exception
  - Totals are **recomputed from items** and the server's totals are ignored, so drift is impossible. Protein, carbs and fat round to 1 dp.
  - `DefaultMealCacheRepositoryTest`: the cache stores the full `MealData` (opening text and tip included); `MealCacheConstants.VERSION` 1→2 throws away old entries; a corrupt row is deleted
  - `BiteCoachSdkClientImplTest`: on a cache hit, stream and REST return the new model; SSE accumulates and decodes the v2 payload
- **S.2 Implementation:** DTOs, validation, cache serialization (store the full payload JSON), version bump
- **S.3 Integration:** update the sample app; add `docs/sdk-parse-contract.md` (the JSON schema for the backend team); set Maven coordinates (`com.bitecoach:bitecoach-sdk`) so the client's composite build can substitute it

---

### Epic 0: Foundation, Core Modules and Mock Backend
*Goal:* the app runs in the `mock` flavor and shows the empty shell (bottom nav Log / Profile, theme, DI). Every core module is ready.

| Phase | Scope | Tests (to approve) |
|---|---|---|
| 0.1 Build | `build-logic` convention plugins, version catalog, module-boundary check, `mock`/`real` flavors, `includeBuild("../android-ai-sdk")` with dependency substitution | The boundary check fails on a feature→feature-impl dependency |
| 0.2 common / model | `AppException`, `MacroNutrients` math, `MealSlot`, `DailyGoals` (no defaults), hydration constants | Sum/scale/round; calorie ratio 50 C / 0.4 F / 1.1 P → **96/2/2**; slot windows; `glassGoal(2500)=10`, `glassGoal(2600)=11`, `glassesConsumed(1650)=6.6` |
| 0.3 network | HttpClient factory (engine injected), bearer auth via `SessionTokenProvider` (dev JWT), `safeApiCall` (`Result<T>`) | MockEngine: 2xx / 401 / 5xx / timeout / malformed JSON → the right `AppException`; auth header present |
| 0.4 database / datastore / sync | Room DB skeleton, DataStore, `SyncScheduler` contract + WorkManager impl | DataStore round-trip; scheduler enqueues unique work per key |
| 0.5 ai-parser | `MealParser` contract + SDK adapter | SDK `MealData` → `ParsedMeal`; each `BiteCoachException` → `AppException`; stream events mapped |
| 0.6 mock-backend | Route-table framework, in-memory DB, seed loader, chaos config, `FakeMealParser`, flavor `BackendModule`s | An unknown route → 404; chaos failure rate respected (seeded RNG); the fixture parser is deterministic |
| 0.7 designsystem / ui / navigation | Stitch tokens, type scale, atoms (`BcCard`, `MacroPill`, `LinearMeter`, `SegmentedMeter`, `CalorieRing`, `KcalBadge`, `SuggestionChip`, `EmojiAvatar`, `ChatBubble`), Navigation 3 shell (`LogKey`, `ProfileKey`) | Formatters: `1299`→"1,299", `0.4`→"0.4g", `1800`→"1.8L" |

---

### Epic 1: Profile & Goals (Interactive Targets & Body Metrics Wizard) ✅ Closed
*Scope on this screen:* The **Profile & Goals** screen ([profile_closed.png](file:///Users/ofekpintok/.gemini/antigravity-cli/brain/b588a9c2-2c9d-4f0d-b4b4-a9103b6fcbde/designs/profile_closed.png), [profile_wizard.png](file:///Users/ofekpintok/.gemini/antigravity-cli/brain/b588a9c2-2c9d-4f0d-b4b4-a9103b6fcbde/designs/profile_wizard.png)), bidirectional Calorie $\leftrightarrow$ Macro target configuration, Daily Hydration goal stepper/slider, the **Body Metrics & Baseline** bottom sheet wizard (Mifflin-St Jeor TDEE calculator in Metric units) and `DailyGoalsProvider` feeding the Daily Feed HUD.

- **1.1 Data & API (`:feature:profile:api`, `:feature:profile:domain` contracts, `:feature:profile:data`, `:mock-backend`)**:
  - **`profile:api`**: `UserSummary` (with `initials`), `DailyGoalsProvider`, `UserSummaryProvider`.
  - **Domain Contracts**: `BiologicalSex`, `ActivityLevel`, `TargetObjective`, `BodyMetrics` (Age in `yrs`, Height in `cm`, Weight in `kg`), `UserProfile`, `ProfileRepository` (`observeProfile()`, `refreshProfile()`, `updateGoals(dailyGoals, bodyMetrics)`).
  - **Data**: `UserDto`, `DailyGoalsDto`, `BodyMetricsDto`, `UpdateGoalsRequestDto`, `UserDtoMapper` (mandatory `DailyGoals` > 0 with no default values), `ProfileRemoteDataSource` (`GET /api/v1/users/me`, `PUT /api/v1/users/me/goals`), `ProfileLocalDataSource` (`PreferencesStore`), `ProfileRepositoryImpl`, and mock routes on `MockBackendRouter`.
  - **Tests**: DTO validation (missing/$\le 0$ goals $\rightarrow$ `AppException.ValidationException`), cache emitted before remote, failed refresh preserves cache, `updateGoals` persists to local store and updates mock server state.
- **1.2 Domain Use Cases & Calculators (`:feature:profile:domain`)**:
  - `ObserveProfileUseCase`, `ObserveDailyGoalsUseCase`, `ObserveUserSummaryUseCase`, `RefreshProfileUseCase`, `SaveProfileGoalsUseCase`.
  - **`MacroTargetCalculator` (Bidirectional Calorie $\leftrightarrow$ Macro Coupling)**:
    - *Calorie slider changed*: scales `proteinGrams`, `carbsGrams`, and `fatGrams` proportionally according to the active percentage split (`4 kcal/g` Protein, `4 kcal/g` Carbs, `9 kcal/g` Fat).
    - *Individual macro slider changed (`proteinGrams`, `carbsGrams`, or `fatGrams`)*: keeps the other two macro gram targets unchanged, recalculates total `calories = round(proteinGrams * 4 + carbsGrams * 4 + fatGrams * 9)`, and recomputes the percentage split (`proteinPct`, `carbsPct`, `fatPct` always summing to `100%`).
  - **`CalculateBaselineGoalsUseCase` (Mifflin-St Jeor TDEE Wizard)**:
    - Computes BMR from metric `BodyMetrics` (`ageYears`, `heightCm`, `weightKg`, `sex`), applies `ActivityLevel` multiplier and `TargetObjective` delta (`Lose = -500`, `Maintain = 0`, `Gain = +300`), clamps to `[1200, 3500]` rounded to `25 kcal` steps, applies default `30% / 45% / 25%` macro split, and calculates daily water target (`weightKg * 35ml` rounded to `250ml` glass steps in `[1000ml, 5000ml]`).
  - **Tests**: Bidirectional calorie/macro scaling & percentage normalization (`100%` sum invariant), Mifflin-St Jeor TDEE + objective + rounding math, hydration step clamping, use case streams.
- **1.3 Presentation (`:feature:profile:presentation`)**:
  - `ProfileUiState` (`isLoading`, `isRefreshing`, `isError`, `initials`, draft `DailyGoals`, `splitPercentages`, `waterGlassesEquivalent`, `hasUnsavedChanges`, `isSaving`, `wizardSheet`), `ProfileAction`, `ProfileEffect` (`ShowSnackbar`), `ProfileViewModel` (`combine` + `stateIn`).
  - Error UX rule: cached data is always shown if available; if no cache and initial load fails $\rightarrow$ inline empty/error state with retry; manual pull-to-refresh or save failure $\rightarrow$ `ProfileEffect.ShowSnackbar`.
  - **Tests (Turbine)**: Initial load, pull-to-refresh error snackbar with preserved cache, bidirectional calorie & macro slider actions unlocking `hasUnsavedChanges`, water stepper/slider, opening/applying Body Metrics wizard, `SaveChanges` persisting and resetting `hasUnsavedChanges = false`.
- **1.4 UI & Wiring (`:feature:profile:ui`, `:shared`)**:
  - `ProfileRoute` & `ProfileScreen` with `PullToRefreshBox`, `SmartTargetsBannerCard` (`✨ Calculate for Me`), `MacroSlidersCard` (`Daily Budget`, 3-color `Macro Split` bar, `Protein`/`Carbohydrates`/`Fats` sliders, `Daily Hydration` stepper + slider), `Save Changes` footer button, `BodyMetricsWizardSheet` modal bottom sheet, and `@Preview`s for all states.
  - Wired into `:shared` (`AppModule` and `App.kt` `ProfileKey` tab).

---

### Epic 2: Onboarding, Authentication & First-Run Gate
*Designs:* [onboarding.png](file:///Users/ofekpintok/.gemini/antigravity-cli/brain/b588a9c2-2c9d-4f0d-b4b4-a9103b6fcbde/designs/onboarding.png) · [auth.png](file:///Users/ofekpintok/.gemini/antigravity-cli/brain/b588a9c2-2c9d-4f0d-b4b4-a9103b6fcbde/designs/auth.png)
*Scope:* the 3-step carousel, Sign Up / Log In, the real session (replaces the dev JWT), the Profile screen's **onboarding mode**, and the shell's start-destination gate.

```mermaid
flowchart LR
    START(["App start"]) --> G{"AppStartResolver"}
    G -->|"!onboardingCompleted"| OB["OnboardingKey (carousel)"]
    G -->|"no session"| AU["AuthKey (Sign Up / Log In)"]
    G -->|"session && !goalsConfigured"| PS["ProfileKey(mode = Onboarding)"]
    G -->|"session && goalsConfigured"| MAIN["Main shell: LogKey / ProfileKey / StatsKey"]
    OB -->|"Get Started / Skip"| AU
    AU -->|"success"| G
    PS -->|"Continue (PUT goals)"| MAIN
    MAIN -->|"401 anywhere / Log out"| AU
```

**Navigation keys (`:core:navigation`)**: `OnboardingKey`, `AuthKey(initialTab: AuthTab = SIGN_UP)`, `ProfileKey(mode: ProfileMode = TAB)`, `LogKey(dateIso?)`, `StatsKey`, `SettingsKey` (E7). Bottom bar and drawer are shown only for the main-shell keys.

**2.1 Data**
- **`onboarding`**: `OnboardingRepository` (`observeOnboardingCompleted(): Flow<Boolean>`, `markCompleted()`, `observeNudgesChoice()`, `setNudgesChoice(NudgesChoice { ENABLED, DECLINED, UNSET })`) backed by DataStore. Tests: defaults to `false`/`UNSET`; round-trip persists.
- **`auth`**: domain contracts `Session(userId, email, accessToken)`, `AuthCredentials(email, password)`, `GoogleIdTokenProvider` (`suspend fun requestGoogleIdToken(): Result<String>`), `AuthRepository` (`signUp`, `logIn`, `signInWithGoogle(idToken)`, `logOut`, `observeSession(): Flow<Session?>`). Data: `SignUpRequestDto`, `LogInRequestDto`, `GoogleAuthRequestDto(idToken)`, `AuthResponseDto(accessToken, user{id,email,goalsConfigured})`, `AuthRemoteDataSource` (`POST /auth/register`, `POST /auth/login`, `POST /auth/google`), `SessionLocalDataSource` (DataStore), and a DataStore-backed `SessionTokenProvider` bound in `:core:network`. Mock routes with an in-memory user table.
  - Tests: sign-up stores the session; duplicate email → `409` → `AppException.ValidationException` / conflict; wrong password → `401` → `AppException.UnauthorizedException` and nothing stored; Google sign-in exchanges `idToken` via `POST /auth/google` and stores the session (`goalsConfigured = false` on first sign-in, `true` on returning user); log-out clears the session; the token provider returns the stored token (so the auth header carries it); a 401 on any authenticated call clears the session.
- **`profile` amendment**: `UserDto.goalsConfigured: Boolean`; the server seeds default goals at registration, so the "mandatory `DailyGoals`" invariant from Epic 1 still holds. `PUT /users/me/goals` sets `goalsConfigured = true`. Tests: mapper reads the flag; save flips it.

**2.2 Domain**
- `onboarding`: `CompleteOnboardingUseCase`, `RecordNudgesChoiceUseCase`.
- `auth`: `ValidateCredentialsUseCase` (email format; password ≥ 8 chars on Sign Up only; trimmed email, lower-cased), `SignUpUseCase`, `LogInUseCase`, `SignInWithGoogleUseCase` (invokes `GoogleIdTokenProvider.requestGoogleIdToken()` then `AuthRepository.signInWithGoogle(idToken)`), `LogOutUseCase` (clears session + local profile cache).
- `shell`: `AppStartResolver` → `StartDestination { Onboarding, Auth, ProfileSetup, Main }` combining onboarding flag, session and `goalsConfigured`.
- Tests: validation matrix (blank / malformed email / 7-char password / 8-char password / Log In mode skips length rule); use cases never call the repository on invalid input; Google sign-in propagates token-provider cancellation/failure without calling remote; every combination of the resolver's three inputs maps to the right destination.

**2.3 Presentation**
- `OnboardingViewModel`: `OnboardingUiState(page: 0..2, pages, nudgesChoice)`, actions `Next`, `Skip`, `PageSettled(index)`, `EnableNudges`, `MaybeLater`, `GetStarted`; effects `RequestNotificationPermission`, `NavigateToAuth`. Tests: Next advances; Skip and Get Started mark completion and navigate; Enable Smart Nudges emits the permission effect, then records `ENABLED`/`DECLINED` from the permission result and advances; Maybe Later records `DECLINED` and advances.
- `AuthViewModel`: `AuthUiState(tab, email, password, isPasswordVisible, emailError?, passwordError?, isSubmitting, canSubmit)`, actions `SelectTab`, `EmailChanged`, `PasswordChanged`, `TogglePasswordVisibility`, `Submit`, `ContinueWithGoogle`, `OpenTerms`, `OpenPrivacy`; effects `NavigateNext`, `ShowSnackbar`, `OpenUrl(url)`. Tests: switching tabs keeps the email and clears errors; errors show only after the first submit; submit disabled while submitting; `ContinueWithGoogle` triggers Google sign-in and emits `NavigateNext` on success or `ShowSnackbar` on error; 409/401/network map to the right message; success emits `NavigateNext`.
- `ProfileViewModel` amendment: `ProfileMode.ONBOARDING` → footer CTA becomes "Continue", it's enabled without edits (the defaults are a valid choice), and success emits `NavigateToMain`.

**2.4 UI**
- `OnboardingScreen`: `HorizontalPager` with three pages — (1) Smart Parser preview card + "Log meals in seconds." + **Next**; (2) Hydration Check / Proactive Coach notification cards + "AI Proactive Coach in your pocket." + **Enable Smart Nudges** / Maybe Later; (3) streak tiles + weekly calorie zone mini chart + "Build Bronze, Silver & Gold streaks." + **Get Started**. Top bar: logo + "BiteCoach" + Skip (pages 1–2) / "🔥 Active Streaks" pill (page 3). Animated pill page indicator. Keeps original Stitch emojis (`🔥`, `🥇🥈🥉`, `💧`, `🥗`, `🥚🍞`) inside the illustration cards and uses `BiteCoachIcons` vectors for all UI icons.
- `AuthScreen`: cookie logo vector, "Welcome to BiteCoach AI", segmented Sign Up / Log In, **Continue with Google** button (Apple button hidden on Android), "OR CONTINUE WITH EMAIL" divider, email field (`mail` vector), password field (`lock` vector + `visibility`/`visibility_off` toggle), helper "Must be at least 8 characters." (`info` vector, Sign Up), CTA "Create Account →" / "Log In →", Terms / Privacy footer.
- Platform: `rememberNotificationPermissionLauncher()` (expect/actual in `:core:ui`; Android 13+ requests `POST_NOTIFICATIONS`, older versions return granted); Android `CredentialManagerGoogleIdTokenProvider` in `real` flavor and deterministic `FakeGoogleIdTokenProvider` in `mock` flavor.
- Assets: cookie logo and Google "G" logo converted from the Stitch SVGs to Compose `ImageVector`s in `BiteCoachIcons`; Material icons `arrow_forward`, `notifications_active`, `mail`, `lock`, `visibility`, `visibility_off`, `info` added to `BiteCoachIcons`. All strings in `strings.xml`.
- Shell: `AppStartResolver`-driven root `NavDisplay`; bottom bar gains the **Stats** tab (placeholder screen until E6).

---

### Epic 3: Daily Feed (core of the screen)
*Scope:* top bar, HUD (calorie ring, macro meters, **segmented hydration + "+ Glass"**), timeline (slot headers, user bubble, AI opening, food item cards, meal summary, coach tip, "Logged to … +N kcal" with sync state), chat input, empty-state card, Edit Portions and Add Note sheets. Two modes: `Live(today)` and `ReadOnly(date)`; the second is used by Epic 5 (drawer).

- **`feed:api`**: `LogKey(date: LocalDate? = null)`, `MealLogger.logFromText(text)`, `MealHistoryReader.observeMeals(range)`

**3.1 Data**
- Contracts: `Meal(clientId, serverId?, timestamp, rawInput, openingText, items, totals, coachTip, note, source {AI, MANUAL, MANUAL_EDITED}, syncStatus {PENDING, SYNCED, FAILED})`, `MealItem` (`baseGrams` and `baseMacros` kept for rescaling), `DailyLog`, `MealRepository`, `HydrationRepository`
- `MealDto`, `CreateMealRequest(clientId…)`, `PatchMealRequest`, `MealEntity` / `MealItemEntity`, remote + local data sources, `MealSyncWorker`, mock routes (`GET /meals?date`, `POST`, `PATCH`)
- Tests:
  - Mappers round-trip (DTO ↔ domain ↔ entity)
  - `observeDailyLog(date)` filters by the user's local day (23:59 / 00:01 timezone edge)
  - Optimistic save: inserted as `PENDING` → POST ok → `SYNCED` + serverId; POST fails → `FAILED`; retry → `SYNCED`; **a duplicate retry with the same clientId doesn't duplicate**
  - Editing a `PENDING` meal updates the queued POST, so no PATCH is sent; editing a `SYNCED` meal → PATCH and `MANUAL_EDITED`; PATCH fails → `FAILED`, local values kept
  - `refresh(date)` doesn't overwrite `PENDING` / `FAILED`
  - `addGlass()` → a water-only manual meal of 250ml, `PENDING`, and **the parser is never called**

**3.2 Domain**
- `ParseAndLogMealUseCase`, `ObserveDailyLogUseCase`, `ObserveHudUseCase`, `RescaleMealItemUseCase`, `UpdateMealPortionsUseCase`, `AddMealNoteUseCase`, `AddWaterGlassUseCase`, `RetrySyncUseCase`, `GroupMealsBySlotUseCase`
- Tests: rescale 360g/190kcal → 180g = 95kcal (1 dp, linear, 0g rejected); HUD progress clamped plus an over-goal flag, glasses = water/250 against `glassGoal`; blank input → no parser call; hallucination or network errors → typed failure with nothing saved; success → exactly one save; slot labels; note trimmed, max length, empty clears it; a read-only date refuses mutations

**3.3 Presentation**
- `FeedUiState { mode, hud, timeline: List<FeedItemUi>, input, isSending, emptyState?, editSheet?, noteSheet? }`
- `FeedItemUi`: `SlotHeader`, `UserMessage`, `AiOpening`, `FoodItem`, `MealSummary`, `CoachTip`, `LoggedRow(syncState)`, `Parsing(status)`, `ParseError(retry)`
- `FeedAction` / `FeedEffect` as in v1, plus `RetrySync(clientId)`
- Tests (Turbine): Loading → Content; empty day → empty state; Send → `Parsing` → meal items or `ParseError`; the edit sheet previews live totals; `AddGlass` adds one segment immediately (optimistic); `ReadOnly` mode has no input and no edit/note actions; the mapper produces the ordering `[UserMessage, AiOpening, FoodItem×n, MealSummary, CoachTip, LoggedRow]`

**3.4 UI**
`FeedRoute`/`FeedScreen`, `NutritionHud` (segmented hydration), `FoodItemCard`, `MealSummaryCard`, `CoachTipCard`, `LoggedRow` (Saved / syncing / retry), `EmptyStateAssistantCard`, `ChatInputBar` with a `quickSuggestions` slot, `EditPortionsSheet`, `AddNoteSheet`, previews for every state. The top bar stays in the shell `Scaffold`.

---

### Epic 4: Quick Suggestions
*Scope:* the chips above the input and the empty-state quick-start chips.

- **`suggestions:api`**: a `QuickSuggestionsSlot` composable that the shell injects into `feed:ui`, so `feed` doesn't depend on `suggestions`
- **Data**: reads `feed:api.MealHistoryReader` plus a static defaults catalog. Tests: frequency buckets by time of day; defaults when there's no history.
- **Domain**: `GetQuickSuggestionsUseCase(now)`: ±90 min window over 14 days, deduplicated, top 3, water included when hydration is behind schedule. Tests: an 08:00 coffee habit appears at 08:10 but not at 15:00; ties go to the most recent; max 3. The **"+ 1 glass of water" chip goes to `AddWaterGlass` (no LLM)**.
- **Presentation**: tapping a chip calls `MealLogger.logFromText` (the SDK cache makes repeats instant). "Daily remaining" sends an info effect. Tests: logger called once per tap; chip disabled while logging.
- **UI**: `QuickSuggestionsRow`, `QuickStartSuggestions`

---

### Epic 5: Hamburger Drawer (Daily Chat History + Settings Gateway)
*Scope:* the top-left drawer listing chronological daily chat threads (Today highlighted, Yesterday, older dates with kcal) and a **fixed bottom Settings (gear icon) entry**. Tapping a day opens that day's full feed in read-only mode (`LogKey(date)` → `FeedMode.ReadOnly`); tapping Settings navigates to `SettingsKey` (screen delivered in E7, placeholder until then).

- **`history:api`**: `HistoryDrawerContent(onDaySelected, onSettingsClick)` that the shell hosts in a `ModalNavigationDrawer`
- **Data**: `DailySummaryDto` (`GET /api/v1/meals/summary?from&to`) + mock route, cached in Room; the past day's meals come through feed's `GET /meals?date` (offline-first). Tests: mapping and sorting; cache first, then refresh; days with no entries are omitted.
- **Domain**: `ObserveDailyThreadsUseCase`. Tests: "Today" / "Yesterday" / localized long-date labels; ordering newest first; today always present even when empty.
- **Presentation / UI**: `HistoryViewModel`, `DailyHistoryDrawer`. The read-only feed reuses Epic 3's screen. *(Drawer design assets to be provided; the 7-day average / "On Track" badge moves to Stats.)*

---

### Epic 6: Stats (Trends, Streaks & Achievements)
*Scope:* the third bottom tab. Read-only; never drills into individual meals.

- **`stats:api`**: `StatsKey` entry only.
- **Data**: `StatsDto` from `GET /api/v1/stats?range=7D|30D` → `{ series: [{date, calories, protein, carbs, fat, waterMl}], goals, streaks: {bronze, silver, gold}, activityStrip: [{date, tier: NONE|BRONZE|SILVER|GOLD}] (7 days), badges: [{id, tier, title, description, unlocked, progress, target}] }`; cached in DataStore/Room for offline display; the mock backend computes it from its in-memory meals using the same rules. Tests: mapping; cache first, then refresh; failed refresh keeps the cache.
- **Domain**: `ObserveStatsUseCase(range, metric)`, `StreakRules` (shared with the mock so both agree): Bronze = ≥1 food or water entry; Silver = water ≥ 100% of goal; Gold = calories within ±15% of goal; a day's strip tier = highest achieved; streak = consecutive qualifying days ending today (today doesn't break a streak until it's over). Tests: ±15% boundaries (84.9% / 85% / 115% / 115.1%); streak continuity across a missing day; today-in-progress rule; tier precedence.
- **Presentation**: `StatsUiState(range, metric, chart: ChartModel, streaks, activityStrip, badges)`; actions `SelectRange(7D|30D)`, `SelectMetric(Calories|Protein|Carbs|Fat|Water)`, `Refresh`. Tests: switching range swaps bar ↔ area chart model; goal line value per metric; locked badges carry progress text.
- **UI**: timeframe toggle, metric chips, custom `Canvas` **vertical bar chart (7D)** and **smooth area/line chart (30D)** with a goal line, 3 streak tiles, 7-day activity strip, metallic pill badges (🔥 icon, tier-colored metallic gradient, 1-line description, locked = 50% opacity + "x/y"). *(Stats design assets to be provided.)*

---

### Epic 7: Settings
*Design:* [settings.png](file:///Users/ofekpintok/.gemini/antigravity-cli/brain/b588a9c2-2c9d-4f0d-b4b4-a9103b6fcbde/designs/settings.png)
*Scope:* Secondary screen (`SettingsKey`, no bottom navigation bar) reached from the Hamburger Drawer's fixed bottom Settings (`⚙️`) gateway. Organized into 4 cards:
1. **Proactive Coach Notifications**: `Skipped Meal Reminders` toggle, `Hydration Alerts` toggle, and `Quiet Hours` time window pill (`bedtime` vector icon, e.g., `22:00 – 08:00`) synced with `timezone_settings`.
2. **Preferences (App & Coach Language)**: 3-option segmented pill control (`System` / `English` / `עברית`) controlling UI layout direction (`LTR` / `RTL`), Compose resource locale (`values` vs `values-iw`/`values-he`), and the backend LLM output language (`en` / `he`) for `openingText`, food item names, and `coachTip`. (Unit toggles are deferred to Post-MVP per PRD §4; MVP is strictly Metric).
3. **About & Support**: `Send Feedback / Report a Bug` (`mail` + `chevron_right` → `mailto:` trigger), `Privacy Policy` (`chevron_right`), `Terms of Service` (`chevron_right`), and `App Version` (`v1.0.0` monospace badge).
4. **Account Actions**: Logged-in identity row (initial circle, email address, and provider pill badge `Email Account` / `Google Account`), outlined `Log Out` button (`logout` vector icon), and destructive `Delete Account` button with confirmation dialog.

- **7.1 Data (`:feature:settings:api`, `:feature:settings:domain` contracts, `:feature:settings:data`, `:mock-backend`)**:
  - **`settings:api`**: `AppLanguage { SYSTEM, ENGLISH, HEBREW }`, `LanguagePreferenceProvider` (`observeAppLanguage(): Flow<AppLanguage>`).
  - **Domain Contracts**: `QuietHoursWindow(startTime: String, endTime: String)` (24h `"HH:mm"`, default `"22:00"` to `"08:00"`), `NotificationPreferences(skippedMealsEnabled: Boolean, hydrationAlertsEnabled: Boolean, quietHours: QuietHoursWindow)`, `UserSettings(notifications: NotificationPreferences, language: AppLanguage, timezoneId: String)`, `SettingsRepository` (`observeSettings()`, `updateNotificationPreferences(prefs)`, `updateLanguage(language)`, `deleteAccount()`).
  - **Data**: `UserSettingsDto`, `PatchUserSettingsRequestDto`, `SettingsRemoteDataSource` (`PATCH /api/v1/users/settings`, `DELETE /api/v1/users/me`), `SettingsLocalDataSource` (`PreferencesStore`), `SettingsRepositoryImpl`, and mock routes on `MockBackendRouter`.
  - **Tests**: Optimistic local persistence + `PATCH /api/v1/users/settings` sync; `deleteAccount()` calls `DELETE /api/v1/users/me` and clears session + local stores; failed `DELETE` returns typed error without clearing session.
- **7.2 Domain (`:feature:settings:domain`)**:
  - `ObserveSettingsUseCase`, `UpdateNotificationPreferencesUseCase`, `UpdateAppLanguageUseCase`, `LogOutFromSettingsUseCase`, `DeleteAccountUseCase`.
  - **Tests**: Quiet hours validation (`HH:mm` format), toggling individual notification flags preserves other settings, language update emits immediately to `LanguagePreferenceProvider`, `DeleteAccountUseCase` cascades cleanup on success.
- **7.3 Presentation (`:feature:settings:presentation`)**:
  - `SettingsUiState` (`isLoading`, `email`, `initial`, `authProvider`, `skippedMealsEnabled`, `hydrationAlertsEnabled`, `quietHours`, `language`, `appVersion`, `isQuietHoursDialogOpen`, `isDeleteDialogOpen`, `isDeletingAccount`), `SettingsAction`, `SettingsEffect` (`NavigateBack`, `NavigateToAuth`, `OpenMailClient`, `OpenUrl`, `ShowSnackbar`), `SettingsViewModel` (`combine` + `stateIn`).
  - **Tests (Turbine)**: Initial state combines session + settings; toggling Skipped Meals / Hydration Alerts updates state and calls `PATCH`; changing language updates `AppLanguage`; tapping `Delete Account` opens confirmation dialog, confirming calls `DeleteAccountUseCase` and emits `NavigateToAuth`.
- **7.4 UI (`:feature:settings:ui`, `:shared`)**:
  - `SettingsRoute` & `SettingsScreen` matching [settings.png](file:///Users/ofekpintok/.gemini/antigravity-cli/brain/b588a9c2-2c9d-4f0d-b4b4-a9103b6fcbde/designs/settings.png) (`SettingsTopBar` with `arrow_back` vector, `ProactiveCoachNotificationsCard` with emerald switches and `bedtime` Quiet Hours pill + time picker dialog, `LanguagePreferencesCard` 3-way segmented control, `AboutAndSupportCard`, `AccountActionsCard` with `logout` vector and Delete Account confirmation dialog).
  - Shell integration in `App.kt`: wraps root `CompositionLocalProvider(LocalLayoutDirection provides ...)` driven by `LanguagePreferenceProvider` so switching between `English` (`LTR`) and `עברית` (`RTL`) updates layout and strings (`values-iw/strings.xml`) live.

---

### Epic 8: Hardening
- Switch to `real`: point the flavor at the deployed server, run an end-to-end smoke test, and confirm the mock and real contracts match (contract tests run the same fixtures against both).
- Process death (draft input and onboarding/auth form state in `SavedStateHandle`), accessibility (content descriptions, 48dp targets, font scale), offline banner, baseline profiles, Hebrew (RTL) pass, final check against the Stitch designs.

---

### Epic 9: Push Notifications (FCM) ⟵ last
*The server is the only SSOT.* It detects deficits and skipped meals and sends FCM. The client registers and displays.

- **`notifications:api`**: `PushTokenRegistrar` (called after the session starts or ends)
- **Data**: `PushTokenRepository`: fetches the FCM token, `POST /api/v1/devices {token, platform, timezone}`, re-registers on `onNewToken`, unregisters on logout; parses payloads (`type: hydration|skipped_meal|macro_deficit`, title, body, `deeplink_date`); mock route. Tests: register is idempotent, a token change re-registers, malformed or unknown payload types are dropped.
- **Domain**: `RegisterPushTokenUseCase`, `MapPushToNotificationUseCase` (type → channel and importance). Tests: mapping per type; missing title falls back to a default.
- **Presentation**: permission state machine reuses the onboarding "Enable Smart Nudges" choice; Settings can re-request (rationale, denied, permanently denied → open system settings). Tests: state machine transitions.
- **UI / Platform** (androidMain): `BiteCoachMessagingService`, notification channels (Hydration, Meal reminders, Coach insights), and a notification tap that deep-links to `LogKey(date)`.
- Setup: a Firebase project with a `google-services.json` per flavor. The mock flavor gets a stubbed token provider.

---

## 5. Backend Contract the Client Will Expect
*The mock backend implements this contract. It's shared with the server team as `docs/client-api-contract.md`.*

| Method | Endpoint | Notes |
|---|---|---|
| POST | `/auth/register` | `{email, password}` → `{accessToken, user{id, email, goalsConfigured=false}}`; seeds default goals; `409` on duplicate email — **new** |
| POST | `/auth/login` | `{email, password}` → same response; `401` on bad credentials |
| POST | `/auth/google` | `{idToken}` → `{accessToken, user{id, email, goalsConfigured}}`; creates user with default goals if first time — **new** |
| GET | `/api/v1/users/me` | Profile, `dailyGoals` (cal/pro/carb/fat/water), optional `bodyMetrics`, **`goalsConfigured`** |
| PUT | `/api/v1/users/me/goals` | Persists `dailyGoals` and optional `bodyMetrics`; sets `goalsConfigured = true` |
| PATCH | `/api/v1/users/settings` | Updates `notificationPreferences` (`skippedMeals`, `hydrationAlerts`, `quietHours`), `languagePreference` (`en`/`he`/`system`), and `timezone` — **new** |
| DELETE | `/api/v1/users/me` | Permanently deletes user account and cascades across `Meals` and `CoachInsights` — **new** |
| GET | `/api/v1/meals?date=YYYY-MM-DD` | Generalizes `/meals/today`, needed for read-only history — **new** |
| POST | `/api/v1/meals` | Body includes **`client_id` (idempotency key)** and `source` (`AI`/`MANUAL`) |
| PATCH | `/api/v1/meals/:id` | Portion and note edits → `MANUAL_EDITED` |
| GET | `/api/v1/meals/summary?from&to` | Per-day kcal totals for the drawer — **new** |
| GET | `/api/v1/stats?range=7D\|30D` | Trends, 3-tier streaks, 7-day activity strip, badge progress |
| POST / DELETE | `/api/v1/devices` | FCM token registration — **new**. Replaces the client's use of `/coach/stream`. |
| POST | `/sdk/v1/ai/parse` (+ `-stream`) | **v2 schema** from Epic S |

---

> [!IMPORTANT]
> **Next step after you approve this plan revision:** Epic 2, phase 2.1 (Data) — onboarding/auth contracts, DTOs, mock routes and test cases, presented for approval before any implementation.
