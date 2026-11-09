# server — Agent Rules

> Core rules: global AGENTS.md (core v1.2). Stack profile: vendored at the bottom of this file.
> Keep this file factual and short. Rules that can be enforced mechanically belong in tooling, not here.

## Project Contract

**Stack profile:** `Backend Service v1.0` (vendored below; holds the reusable rules for this kind of stack)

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
| `format` | `<e.g., npm run format | ruff format .>` |
| `test-fast <scope>` | `<e.g., npm test -- <file> | pytest <file>>` |
| `verify` | `<e.g., npm run verify | pytest>` |

**Architecture**
- Layers/modules: `api/routes -> domain/services -> data/repositories`
- Allowed dependencies: `Routes -> Domain Services -> Repositories`
- Contracts live in: `OpenAPI schemas, domain models, service & repository interfaces`

**Protected paths**
- migrations/**, prisma/migrations/** — Database migration integrity
- openapi.yaml, schema.graphql — API contract definitions
- .github/workflows/**, Dockerfile — CI/CD & deployment
- **/.env* — Secrets

**Conventions (deviations from core/profile only)**
- None yet.

## Known Pitfalls
<!-- Agent mistakes seen in this repo that are not yet mechanized. Each entry should become a check eventually. -->
- None yet.

---

## Stack Profile (vendored: `Backend Service v1.0`)
<!-- Paste the profile content here. Do not edit in place; edit the source profile and re-vendor. -->

### 1. Default Architecture & Gate 1 Mapping
Layered module structure: `api/routes` (transport) -> `domain/services` (business logic) -> `data/repositories` (persistence/external IO).
- **Gate 1 Contracts:** OpenAPI/schema definitions, domain models, service interfaces, repository interfaces, typed domain errors.
- **Banned in Gate 1:** HTTP framework handlers (`req`/`res`), SQL/ORM queries, 3rd-party SDK wiring, migration scripts.

### 2. Backend Integrity & Concurrency Traps
- **Layer Purity:** Domain services never import HTTP request/response objects or raw ORM/database row entities.
- **Idempotency & Transactions:** Multi-step writes must run inside an atomic DB transaction; external mutation endpoints should support idempotency keys where applicable.
- **Security & Observability:** Validate all external inputs at the transport boundary; never log credentials, tokens, or raw PII.

### 3. Testing & Mechanical Railguards
- Test domain services with fast unit tests against repository fakes; test repositories against real local/ephemeral DB instances.
- Wire static typecheck (`tsc --noEmit` / `mypy` / `go vet`), linter, and dependency-boundary checks into `verify`.
