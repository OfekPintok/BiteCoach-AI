# BiteCoach-main — Monorepo Agent Rules

> Core rules: global AGENTS.md (core v1.2). Sub-project profiles vendored in each module.
> Keep this file factual and short. Rules that can be enforced mechanically belong in tooling, not here.

## Monorepo Architecture & Sub-Projects
This workspace manages multiple platform modules. Each module has its own dedicated `AGENTS.md` with rules and vendored stack profile:
- **iosApp (ios-swift):** [`client/iosApp/AGENTS.md`](./client/iosApp/AGENTS.md)
- **android-ai-sdk (unknown):** [`android-ai-sdk/AGENTS.md`](./android-ai-sdk/AGENTS.md)

## Root Commands
| Slot | Command |
|---|---|
| `format` | <root format or per-subproject> |
| `test-fast <scope>` | <module fast test command> |
| `verify` | scripts/verify-architecture.sh && <full gate or per-subproject verify> |

## Conventions
- Before making changes in a sub-project, read and follow that sub-project's local `AGENTS.md`.
