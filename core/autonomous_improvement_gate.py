"""Ten-check gate for AI-generated GOD AI source changes.

A caller must supply the project's test runner. Changes are rolled back if
that runner fails. This is a guardrail, not a sandbox for hostile code.
"""
from __future__ import annotations

import ast
import re
import tempfile
from dataclasses import dataclass
from pathlib import Path
from typing import Callable

ALLOWED_PREFIXES = ("core/", "app/src/main/java/com/godai/")
MAX_FILES = 8
MAX_FILE_BYTES = 64_000
MAX_TOTAL_BYTES = 200_000

SECRET_PATTERNS = (
    re.compile(r"AIza[0-9A-Za-z_-]{30,}"),
    re.compile(r"gh[pousr]_[A-Za-z0-9]{30,}"),
    re.compile(r"-----BEGIN (?:RSA |EC |OPENSSH )?PRIVATE KEY-----"),
    re.compile(r"""(?i)(api[_-]?key|password|secret)\s*[:=]\s*['"][^'"]{12,}['"]"""),
)
DANGEROUS_PATTERNS = (
    re.compile(r"\beval\s*\("),
    re.compile(r"\bexec\s*\("),
    re.compile(r"shell\s*=\s*True"),
)


@dataclass(frozen=True)
class FileChange:
    path: str
    content: str


@dataclass(frozen=True)
class CheckResult:
    name: str
    passed: bool
    detail: str


@dataclass(frozen=True)
class GateResult:
    passed: bool
    checks: tuple[CheckResult, ...]


class AutonomousImprovementGate:
    """Apply only bounded source changes that pass ten checks and project tests."""

    def inspect(
        self,
        changes: list[FileChange],
        test_runner: Callable[[Path], bool] | None,
    ) -> GateResult:
        checks: list[CheckResult] = []

        def add(name: str, passed: bool, detail: str) -> None:
            checks.append(CheckResult(name, passed, detail))

        add("change-count", 0 < len(changes) <= MAX_FILES,
            f"{len(changes)} files; limit {MAX_FILES}")

        normalized = [(c.path.replace("\\", "/"), c.content) for c in changes]
        safe_paths = all(
            not p.startswith("/") and ".." not in Path(p).parts and bool(Path(p).parts)
            for p, _ in normalized
        )
        add("path-traversal", safe_paths, "No absolute paths or parent traversal")

        scope_ok = all(p.startswith(ALLOWED_PREFIXES) for p, _ in normalized)
        add("approved-scope", scope_ok, "Only approved source folders may change")

        unique = len({p for p, _ in normalized}) == len(normalized)
        add("unique-paths", unique, "No duplicate file paths")

        size_ok = all(len(c.encode("utf-8")) <= MAX_FILE_BYTES for _, c in normalized)
        add("file-size", size_ok, f"Each file <= {MAX_FILE_BYTES} bytes")

        total = sum(len(c.encode("utf-8")) for _, c in normalized)
        add("total-size", total <= MAX_TOTAL_BYTES,
            f"{total} bytes; limit {MAX_TOTAL_BYTES}")

        secret_hits = any(
            pattern.search(content)
            for _, content in normalized for pattern in SECRET_PATTERNS
        )
        add("secret-scan", not secret_hits, "No obvious credentials detected")

        dangerous_hits = any(
            pattern.search(content)
            for _, content in normalized for pattern in DANGEROUS_PATTERNS
        )
        add("dangerous-code-scan", not dangerous_hits,
            "No eval/exec/shell=True patterns detected")

        syntax_ok = True
        syntax_detail = "Python syntax valid for changed Python files"
        for path, content in normalized:
            if path.endswith(".py"):
                try:
                    ast.parse(content, filename=path)
                except SyntaxError as exc:
                    syntax_ok = False
                    syntax_detail = f"{path}: {exc.msg}"
                    break
        add("python-syntax", syntax_ok, syntax_detail)

        add("test-runner-required", test_runner is not None,
            "Project test runner must be supplied before apply")

        return GateResult(all(c.passed for c in checks), tuple(checks))

    def apply(
        self,
        root: str | Path,
        changes: list[FileChange],
        test_runner: Callable[[Path], bool] | None,
    ) -> GateResult:
        result = self.inspect(changes, test_runner)
        if not result.passed or test_runner is None:
            return result

        base = Path(root).resolve()
        targets: list[tuple[Path, str]] = []
        for change in changes:
            target = (base / change.path).resolve()
            if base not in target.parents:
                return GateResult(False, result.checks + (
                    CheckResult("resolved-path", False, "Path escaped project root"),
                ))
            targets.append((target, change.content))

        backups: dict[Path, bytes | None] = {}
        try:
            for target, content in targets:
                backups[target] = target.read_bytes() if target.exists() else None
                target.parent.mkdir(parents=True, exist_ok=True)
                with tempfile.NamedTemporaryFile(
                    mode="w", encoding="utf-8", dir=target.parent, delete=False
                ) as handle:
                    handle.write(content)
                    temporary_path = Path(handle.name)
                temporary_path.replace(target)

            if not test_runner(base):
                raise RuntimeError("Project test runner failed")
        except Exception as exc:
            for target, previous in backups.items():
                if previous is None:
                    target.unlink(missing_ok=True)
                else:
                    target.parent.mkdir(parents=True, exist_ok=True)
                    target.write_bytes(previous)
            return GateResult(False, result.checks + (
                CheckResult("apply-and-test", False, str(exc)[:300]),
            ))

        return GateResult(True, result.checks + (
            CheckResult("apply-and-test", True, "Changes applied; project tests passed"),
        ))
