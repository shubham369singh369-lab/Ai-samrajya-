"""EVOLVE AI Brain: local task planning and persistent searchable notes."""
from __future__ import annotations
from datetime import datetime, timezone
from pathlib import Path
from typing import Any
from core import load_json, save_json

def make_plan(task: str) -> list[str]:
    """Create a conservative local checklist; no model/API is required."""
    cleaned = " ".join(task.split())
    if not cleaned:
        raise ValueError("Task cannot be empty.")
    return [
        f"Clarify the expected result: {cleaned}",
        "Inspect the relevant project files and existing tests.",
        "Design the smallest change that meets the requirement.",
        "Write the change in the isolated workspace.",
        "Run syntax and static safety checks.",
        "Run relevant tests and review failures.",
        "Present the candidate and wait for approval before integration."
    ]

def remember(path: Path, note: str, tags: list[str] | None = None) -> dict[str, Any]:
    clean = " ".join(note.split())
    if not clean:
        raise ValueError("Memory note cannot be empty.")
    data = load_json(path, {"notes": []})
    entry = {
        "id": len(data.get("notes", [])) + 1,
        "created_at": datetime.now(timezone.utc).isoformat(),
        "note": clean,
        "tags": [str(tag).strip().lower() for tag in (tags or []) if str(tag).strip()]
    }
    data.setdefault("notes", []).append(entry)
    save_json(path, data)
    return entry

def recall(path: Path, query: str = "") -> list[dict[str, Any]]:
    data = load_json(path, {"notes": []})
    notes = data.get("notes", [])
    words = [w.lower() for w in query.split() if w.strip()]
    if not words:
        return notes[-30:]
    return [
        item for item in notes
        if all(word in (item.get("note", "") + " " + " ".join(item.get("tags", []))).lower()
               for word in words)
    ][-30:]
