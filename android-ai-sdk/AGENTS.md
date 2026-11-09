# android-ai-sdk — Agent Rules

> Core rules: global AGENTS.md (core v1.2). Stack profile: vendored at the bottom of this file.
> Keep this file factual and short. Rules that can be enforced mechanically belong in tooling, not here.

## Project Contract

**Stack profile:** `Pending Stack Discovery v1.0` (vendored below; holds the reusable rules for this kind of stack)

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
| `format` | `<DISCOVER_FROM_REPO>` |
| `test-fast <scope>` | `<DISCOVER_FROM_REPO>` |
| `verify` | `scripts/verify-architecture.sh && <DISCOVER_FROM_REPO>` |

**Architecture**
- Layers/modules: `<DISCOVER_FROM_REPO>`
- Allowed dependencies: `<DISCOVER_FROM_REPO>`
- Contracts live in: `<DISCOVER_FROM_REPO>`

**Protected paths**
- scripts/verify-architecture.sh — Guardrails & boundary checks
- .github/workflows/** — CI pipelines
- **/.env* — Secrets

**Conventions (deviations from core/profile only)**
- None yet.

## Known Pitfalls
<!-- Agent mistakes seen in this repo that are not yet mechanized. Each entry should become a check eventually. -->
- None yet.

---

## Stack Profile (vendored: `Pending Stack Discovery v1.0`)
<!-- Paste the profile content here. Do not edit in place; edit the source profile and re-vendor. -->

<!-- No predefined stack profile selected. Define your stack-specific conventions and invariants here. -->
