"""EVOLVE AI core: guarded file paths, candidate inspection and JSON helpers."""
from __future__ import annotations
import ast
import json
from pathlib import Path
from typing import Any

BLOCKED_CALLS = {"eval", "exec", "compile", "__import__", "open", "system", "popen"}
BLOCKED_MODULES = {
    "subprocess", "socket", "requests", "urllib", "http", "ftplib",
    "ctypes", "multiprocessing"
}

def safe_workspace_path(workspace: Path, relative: str) -> Path:
    rel = Path(relative)
    if rel.is_absolute() or ".." in rel.parts or rel.suffix != ".py":
        raise ValueError("Only relative .py paths inside workspace are allowed.")
    root = workspace.resolve()
    target = (root / rel).resolve()
    if target == root or root not in target.parents:
        raise ValueError("Candidate path escapes workspace.")
    return target

def inspect_candidate(source: str) -> list[str]:
    """Basic AST denylist review; not a substitute for OS-level sandboxing."""
    try:
        tree = ast.parse(source)
    except SyntaxError as exc:
        return [f"Syntax error at line {exc.lineno}: {exc.msg}"]
    findings: list[str] = []
    for node in ast.walk(tree):
        if isinstance(node, ast.Import):
            for alias in node.names:
                root = alias.name.split(".")[0]
                if root in BLOCKED_MODULES:
                    findings.append(f"Blocked import: {alias.name} (line {node.lineno})")
        elif isinstance(node, ast.ImportFrom):
            root = (node.module or "").split(".")[0]
            if root in BLOCKED_MODULES:
                findings.append(f"Blocked import: {node.module} (line {node.lineno})")
        elif isinstance(node, ast.Call) and isinstance(node.func, ast.Name):
            if node.func.id in BLOCKED_CALLS:
                findings.append(f"Blocked call: {node.func.id} (line {node.lineno})")
    return findings

def load_json(path: Path, fallback: Any) -> Any:
    try:
        return json.loads(path.read_text(encoding="utf-8")) if path.exists() else fallback
    except (OSError, json.JSONDecodeError):
        return fallback

def save_json(path: Path, value: Any) -> None:
    path.parent.mkdir(parents=True, exist_ok=True)
    path.write_text(json.dumps(value, indent=2, ensure_ascii=False), encoding="utf-8")
