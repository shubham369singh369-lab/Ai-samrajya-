from pathlib import Path
import pytest
from core import inspect_candidate, safe_workspace_path, load_json


def test_safe_workspace_path_accepts_python_file(tmp_path):
    path = safe_workspace_path(tmp_path, "demo.py")
    assert path == tmp_path.resolve() / "demo.py"


def test_safe_workspace_path_rejects_parent_escape(tmp_path):
    with pytest.raises(ValueError):
        safe_workspace_path(tmp_path, "../escape.py")


def test_safe_workspace_path_rejects_non_python(tmp_path):
    with pytest.raises(ValueError):
        safe_workspace_path(tmp_path, "notes.txt")


def test_inspect_candidate_accepts_simple_code():
    assert inspect_candidate("def add(a, b):\n    return a + b\n") == []


def test_inspect_candidate_reports_syntax_error():
    assert "Syntax error" in inspect_candidate("def broken(:\n pass") [0]


def test_inspect_candidate_blocks_dangerous_call():
    assert any("eval" in x for x in inspect_candidate("x = eval('1+1')"))


def test_inspect_candidate_blocks_network_module():
    assert any("socket" in x for x in inspect_candidate("import socket"))


def test_load_json_fallback_for_missing_file(tmp_path):
    assert load_json(tmp_path / "missing.json", {"ok": True}) == {"ok": True}
