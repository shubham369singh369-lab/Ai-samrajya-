from pathlib import Path
import pytest
from core import inspect_candidate, safe_workspace_path, load_json, save_json
from brain import make_plan, remember, recall

def test_safe_workspace_path_accepts_python_file(tmp_path):
    workspace = tmp_path / "workspace"
    workspace.mkdir()
    assert safe_workspace_path(workspace, "demo.py") == workspace / "demo.py"

@pytest.mark.parametrize("bad", ["../escape.py", "/tmp/escape.py", "notes.txt", "a/../../b.py"])
def test_safe_workspace_path_rejects_bad_paths(tmp_path, bad):
    workspace = tmp_path / "workspace"
    workspace.mkdir()
    with pytest.raises(ValueError):
        safe_workspace_path(workspace, bad)

def test_inspect_candidate_accepts_simple_code():
    assert inspect_candidate("def add(a, b):\n    return a + b\n") == []

def test_inspect_candidate_rejects_syntax_error():
    assert "Syntax error" in inspect_candidate("def broken(:\n pass")[0]

def test_inspect_candidate_rejects_dangerous_call():
    assert any("Blocked call: eval" in x for x in inspect_candidate("x = eval('1 + 1')"))

def test_inspect_candidate_rejects_network_import():
    assert any("Blocked import: socket" in x for x in inspect_candidate("import socket"))

def test_plan_has_review_and_test_steps():
    plan = make_plan("Create a calculator")
    assert len(plan) >= 6
    assert any("tests" in step.lower() for step in plan)
    assert any("approval" in step.lower() for step in plan)

def test_plan_rejects_empty_task():
    with pytest.raises(ValueError):
        make_plan("  ")

def test_memory_save_and_recall(tmp_path):
    path = tmp_path / "memory.json"
    remember(path, "Build a calculator module", ["Python", "Coding"])
    remember(path, "Improve test coverage", ["testing"])
    assert len(recall(path, "calculator")) == 1
    assert len(recall(path, "python")) == 1
    assert len(recall(path)) == 2

def test_json_helpers_round_trip(tmp_path):
    path = tmp_path / "nested" / "state.json"
    save_json(path, {"ok": True})
    assert load_json(path, {}) == {"ok": True}
