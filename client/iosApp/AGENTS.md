# iosApp — Agent Rules

> Core rules: global AGENTS.md (core v1.2). Stack profile: vendored at the bottom of this file.
> Keep this file factual and short. Rules that can be enforced mechanically belong in tooling, not here.

## Project Contract

**Stack profile:** `iOS / Swift v1.0` (vendored below; holds the reusable rules for this kind of stack)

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
| `format` | `swiftlint --fix && swiftlint` |
| `test-fast <scope>` | `swift test --filter <TargetTests>` |
| `verify` | `scripts/verify-architecture.sh && swiftlint --strict && swift test` |

**Architecture**
- Layers/modules: `Feature<Name>{API, Domain, Data, Presentation, UI} + Core/*`
- Allowed dependencies: `UI -> Presentation -> Domain <- Data (features depend only on other features' API)`
- Contracts live in: `API protocols, Domain entities/protocols, Presentation state models`

**Protected paths**
- .swiftlint.yml, scripts/verify-architecture.sh — Guardrails & boundary checks
- **/*.entitlements, **/*.provisionprofile — App signing & entitlements
- .github/workflows/** — CI pipelines
- **/.env* — Secrets

**Conventions (deviations from core/profile only)**
- None yet.

## Known Pitfalls
<!-- Agent mistakes seen in this repo that are not yet mechanized. Each entry should become a check eventually. -->
- None yet.

---

## Stack Profile (vendored: `iOS / Swift v1.0`)
<!-- Paste the profile content here. Do not edit in place; edit the source profile and re-vendor. -->

### 1. Default Architecture & Gate 1 Mapping
Per feature module/target: `Feature<Name>{API, Domain, Data, Presentation, UI}` + shared `Core` packages.
- **Gate 1 Contracts:** `API` protocols/models · `Domain` entities, repository protocols, use-case protocols (`Sendable`) · `Presentation` immutable `State`, `Intent`/`Action`, `Effect`.
- **Banned in Gate 1:** `Codable` network DTOs, SwiftData `@Model` / CoreData `NSManagedObject` subclasses, `URLSession` calls, SwiftUI `View` bodies.

### 2. Swift Concurrency & Platform Traps
- **Strict Concurrency:** Domain and API types crossing concurrency domains must conform to `Sendable`. Avoid detached `Task.detached` unless justified.
- **Cancellation:** Check `try Task.checkCancellation()` or `Task.isCancelled` in async loops; never swallow `CancellationError` in generic `catch` blocks.
- **Layer Purity:** `Domain` imports `Foundation` ONLY (ZERO `SwiftUI`, `UIKit`, `SwiftData`, `CoreData`, `Combine`).
- **Localization:** Zero hardcoded user-facing strings in SwiftUI views; use `String(localized:)` / String Catalogs (`.xcstrings`).

### 3. Testing & Mechanical Railguards
- Prefer **Swift Testing** (`@Test`, `#expect`) or `XCTest` using protocol fakes/stubs (never rely on runtime reflection mocks).
- Wire **SwiftLint** (`--strict`) and module boundary checks into the project's `verify` command.
