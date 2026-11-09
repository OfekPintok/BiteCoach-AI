# androidApp — Agent Rules

> Core rules: global AGENTS.md (core v1.2). Stack profile: vendored at the bottom of this file.
> Keep this file factual and short. Rules that can be enforced mechanically belong in tooling, not here.

## Project Contract

**Stack profile:** `Kotlin Multiplatform / Android v1.0` (vendored below; holds the reusable rules for this kind of stack)

**Tech stack** (this repo's actual choices; the profile says how to apply them)
| Concern | Choice | Source of truth |
|---|---|---|
| Language / runtime | <language + version> | <file> |
| Framework / UI | <framework + version> | <file> |
| Package / build manager | <tool> | <file> |
| Test stack | <tools> | <file> |
| Data / network | <libraries> | <file> |
| Platforms / targets | <targets> | <file> |
<!-- Add a row only if it changes how code is written here. Versions come from lockfiles or build files, never from memory. -->

**Commands**
| Slot | Command |
|---|---|
| `format` | `./gradlew detekt` |
| `test-fast <scope>` | `./gradlew :<module>:testDebugUnitTest` |
| `verify` | `./gradlew check` |

**Architecture**
- Layers/modules: `:feature:<name>:{api, domain, data, presentation, ui} + :core:*`
- Allowed dependencies: `UI -> Presentation -> Domain <- Data (features depend only on other features' API)`
- Contracts live in: `:feature:<name>:api, :feature:<name>:domain, and presentation state models`

**Protected paths**
- gradle/wrapper/** — Build wrapper & integrity
- **/detekt-baseline.xml, **/lint-baseline.xml — Verification baselines & thresholds
- .github/workflows/** — CI pipelines
- **/.env*, **/*.jks, **/*.keystore, **/local.properties — Signing keys & secrets

**Conventions (deviations from core/profile only)**
- None yet.

## Known Pitfalls
<!-- Agent mistakes seen in this repo that are not yet mechanized. Each entry should become a check eventually. -->
- None yet.

---

## Stack Profile (vendored: `Kotlin Multiplatform / Android v1.0`)
<!-- Paste the profile content here. Do not edit in place; edit the source profile and re-vendor. -->

### 1. Default Architecture & Gate 1 Mapping
Per feature: `:feature:<name>:{api, domain, data, presentation, ui}` + shared `:core:*`.
- **Gate 1 Contracts:** `api` interfaces/models · `domain` models, repository interfaces, use-case signatures · `presentation` `UiState` / `UiIntent` / `UiEffect`.
- **Banned in Gate 1:** DTOs, mappers, DAOs, Ktor/DB implementations, Composables, Koin/Hilt modules, mock servers.

### 2. Multiplatform & Coroutine Traps
- `commonMain` first. ZERO `java.*` / `android.*` in `commonMain` (inject `Clock`, use `kotlin.uuid.Uuid`).
- `runCatching`, `catch (e: Exception)`, and `catch (e: Throwable)` MUST rethrow `CancellationException`.
- Inject dispatchers; never hardcode `Dispatchers.IO`/`Main` in testable classes.
- Expose immutable `StateFlow`; never expose `MutableStateFlow`.

### 3. Testing & Mechanical Railguards (`./gradlew check`)
- `kotlin.test` + `kotlinx-coroutines-test` (`runTest`) + Turbine in `commonTest`. No JVM-only `MockK` in `commonTest`.
- Enforce layer purity with **Konsist** (`domain` imports no Android/Ktor/DB/Compose; `ui` never imports `data`) and style with **Detekt** + **Android Lint**.
