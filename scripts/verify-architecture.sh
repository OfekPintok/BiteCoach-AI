#!/usr/bin/env bash
# ==============================================================================
# ARCHITECTURE BOUNDARY VERIFICATION
# ==============================================================================
# Fast deterministic pre-check enforcing architectural layer purity and
# multiplatform boundaries with actionable, self-healing error messages.
# ==============================================================================
set -euo pipefail

SCRIPT_DIR="$(cd "$(dirname "${BASH_SOURCE[0]}")" && pwd)"
export REPO_ROOT="$(cd "$SCRIPT_DIR/.." && pwd)"

echo "[guardrail] Checking architectural boundaries..."

python3 - <<'EOF'
import os
import re
import sys

REPO_ROOT = os.path.abspath(os.environ.get("REPO_ROOT", "."))
violations = []

DOMAIN_FORBIDDEN_IMPORT = re.compile(
    r'^\s*import\s+((android\.|androidx\.|io\.ktor\.|kotlinx\.serialization\.)|.*\.data(\.|\*|$)|.*\.ui(\.|\*|$)|.*\.presentation(\.|\*|$))'
)
UI_FORBIDDEN_IMPORT = re.compile(
    r'^\s*import\s+.*\.data(\.|\*|$)'
)
UUID_FORBIDDEN_IMPORT = re.compile(
    r'^\s*import\s+java\.util\.UUID(\.|\*|;|$|\s)'
)
SYSTEM_MILLIS_CALL = re.compile(
    r'System\.currentTimeMillis\(\)'
)
PRODUCTION_DI_FAKE = re.compile(
    r'\b(InMemory[A-Za-z0-9_]+|Fake[A-Za-z0-9_]+)\b'
)
PROJECT_REF = re.compile(
    r'project\(\s*\"([^\"]+)\"\s*\)'
)

def rel_path(path: str) -> str:
    return os.path.relpath(path, REPO_ROOT).replace(os.sep, "/")

for root, dirs, files in os.walk(REPO_ROOT):
    dirs[:] = [d for d in dirs if d not in {".git", "node_modules", ".gradle", "build", ".idea", ".kotlin"}]
    for f in files:
        file_path = os.path.join(root, f)
        norm_path = file_path.replace(os.sep, "/")
        display_path = rel_path(file_path)

        if f.endswith(".kt"):
            is_domain = "/domain/" in norm_path
            is_ui = "/ui/" in norm_path
            is_common_main = "/commonMain/" in norm_path
            is_test_or_mock = any(
                p in norm_path for p in [
                    "/test/", "/commonTest/", "/androidTest/", "/androidUnitTest/",
                    "/iosTest/", "/jvmTest/", "/mock-backend/", "/src/mock/"
                ]
            )
            is_module_file = "Module" in f

            with open(file_path, "r", encoding="utf-8", errors="replace") as fh:
                in_block_comment = False
                for line_num, line in enumerate(fh, 1):
                    stripped = line.strip()

                    # Handle multi-line block comments
                    if in_block_comment:
                        if "*/" in stripped:
                            in_block_comment = False
                            stripped = stripped.split("*/", 1)[1].strip()
                        else:
                            continue

                    if "/*" in stripped:
                        if "*/" in stripped:
                            stripped = re.sub(r'/\*.*?\*/', '', stripped).strip()
                        else:
                            in_block_comment = True
                            stripped = stripped.split("/*", 1)[0].strip()

                    code_line = stripped.split("//")[0].strip()
                    if not code_line:
                        continue

                    # 1. Domain imports check
                    if is_domain:
                        m = DOMAIN_FORBIDDEN_IMPORT.match(code_line)
                        if m:
                            import_target = code_line.replace("import ", "").rstrip(";").strip()
                            violations.append(
                                f"ARCHITECTURE VIOLATION: {display_path}:{line_num} - Domain layer must not import framework or non-domain packages (found '{import_target}'). Fix: Remove the import and keep domain logic pure, or move framework/data/ui concerns to their respective layers."
                            )

                    # 2. UI layer direct data import check
                    if is_ui:
                        m = UI_FORBIDDEN_IMPORT.match(code_line)
                        if m:
                            import_target = code_line.replace("import ", "").rstrip(";").strip()
                            violations.append(
                                f"ARCHITECTURE VIOLATION: {display_path}:{line_num} - UI layer must not import data packages directly (found '{import_target}'). Fix: Route data requests through Presentation (ViewModel/UiState) or Domain use cases, never directly through Data."
                            )

                    # 3. commonMain java.util.UUID and System.currentTimeMillis() checks
                    if is_common_main:
                        if UUID_FORBIDDEN_IMPORT.match(code_line):
                            violations.append(
                                f"ARCHITECTURE VIOLATION: {display_path}:{line_num} - Forbidden java.util.UUID import in commonMain. Fix: Use kotlin.uuid.Uuid or inject a platform-agnostic UUID provider."
                            )
                        if SYSTEM_MILLIS_CALL.search(code_line):
                            violations.append(
                                f"ARCHITECTURE VIOLATION: {display_path}:{line_num} - Forbidden System.currentTimeMillis() call in commonMain. Fix: Use kotlinx.datetime.Clock.System.now() or inject a Clock instance."
                            )

                    # 4. Production DI module InMemory* or Fake* binding check
                    if is_module_file and not is_test_or_mock:
                        m = PRODUCTION_DI_FAKE.search(code_line)
                        if m:
                            fake_name = m.group(1)
                            violations.append(
                                f"ARCHITECTURE VIOLATION: {display_path}:{line_num} - Production DI module binds InMemory* or Fake* class ('{fake_name}'). Fix: In-memory stores and fakes belong only in test code or mock flavor. Use real production implementations and fail-fast invariant checks in production wiring."
                            )

        elif f == "build.gradle.kts" and "/feature/" in norm_path:
            # 5. Feature module dependency boundary checks
            parts = norm_path.split("/feature/")[1].split("/")
            if len(parts) >= 2:
                feature_name = parts[0]
                layer_name = parts[1]
                with open(file_path, "r", encoding="utf-8", errors="replace") as fh:
                    for line_num, line in enumerate(fh, 1):
                        code_line = line.split("//")[0].strip()
                        for match in PROJECT_REF.finditer(code_line):
                            target = match.group(1)
                            # :feature:<name>:domain must not depend on :data, :presentation, or :ui
                            if layer_name == "domain":
                                if any(target.endswith(f":{l}") or f":{l}:" in target for l in ["data", "presentation", "ui"]):
                                    violations.append(
                                        f"ARCHITECTURE VIOLATION: {display_path}:{line_num} - :feature:{feature_name}:domain must have zero dependencies on :data, :presentation, or :ui (found '{target}'). Fix: Invert the dependency or extract shared contracts to :api."
                                    )
                            # :feature:<name>:ui must not depend on :data
                            if layer_name == "ui":
                                if target.endswith(":data") or ":data:" in target:
                                    violations.append(
                                        f"ARCHITECTURE VIOLATION: {display_path}:{line_num} - :feature:{feature_name}:ui must have zero dependencies on :data (found '{target}'). Fix: UI must depend on Presentation, Domain, API, or Core UI, never on Data."
                                    )
                            # Cross-feature check: only depend on :feature:<target>:api
                            if target.startswith(":feature:"):
                                target_parts = target.removeprefix(":feature:").split(":")
                                target_feat = target_parts[0]
                                target_layer = target_parts[1] if len(target_parts) > 1 else None
                                if target_feat != feature_name and target_layer != "api":
                                    violations.append(
                                        f"ARCHITECTURE VIOLATION: {display_path}:{line_num} - :feature:{feature_name}:{layer_name} depends on '{target}'. Fix: Cross-feature dependencies must only depend on :feature:<target>:api."
                                    )

if violations:
    print(f"[guardrail] Found {len(violations)} architecture violation(s):\n")
    for v in violations:
        print(f"  {v}")
    print(f"\n[guardrail] Architecture check FAILED with {len(violations)} violation(s).")
    sys.exit(1)

print("[guardrail] Architecture check passed: all architectural guardrails satisfied.")
sys.exit(0)
EOF
