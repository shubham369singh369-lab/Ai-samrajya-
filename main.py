"""EVOLVE AI v1.2 — independent Python coding agent with local brain and memory."""
from __future__ import annotations
import json, os, subprocess, sys, time, urllib.request
from pathlib import Path
from brain import make_plan, remember, recall
from core import inspect_candidate, load_json, safe_workspace_path, save_json

ROOT = Path(__file__).resolve().parent
WORKSPACE = ROOT / "workspace"
TESTS = ROOT / "tests"
CONFIG_FILE = ROOT / "config.json"
STATE_FILE = ROOT / "agent_memory.json"
MEMORY_FILE = ROOT / "knowledge_memory.json"
DEFAULT_CONFIG = {
    "api_base": "https://api.openai.com/v1",
    "model": "gpt-4.1-mini",
    "api_key_env": "OPENAI_API_KEY",
    "max_test_runs": 10,
    "request_timeout_seconds": 90
}
SYSTEM_PROMPT = """You are EVOLVE AI, a careful Python coding agent.
Return ONLY valid JSON with keys summary, filename, code.
Write one small, self-contained Python module. filename must be a relative .py
path. Do not use eval, exec, compile, subprocess, sockets, network access,
dynamic imports, or filesystem writes. Do not include secrets. Add type hints
and concise docstrings. The candidate will be statically inspected and held for
manual review; do not claim that it was executed or proven safe.
"""

def call_model(task: str, config: dict) -> dict:
    key = os.getenv(config["api_key_env"], "").strip()
    if not key:
        raise RuntimeError(
            f"API key missing: set environment variable {config['api_key_env']}. "
            "No cloud model can generate code until a provider is configured."
        )
    url = config["api_base"].rstrip("/") + "/chat/completions"
    payload = {
        "model": config["model"], "temperature": 0.2,
        "messages": [{"role": "system", "content": SYSTEM_PROMPT},
                     {"role": "user", "content": task}]
    }
    req = urllib.request.Request(
        url, data=json.dumps(payload).encode("utf-8"),
        headers={"Authorization": f"Bearer {key}", "Content-Type": "application/json"},
        method="POST"
    )
    with urllib.request.urlopen(req, timeout=int(config["request_timeout_seconds"])) as res:
        body = json.loads(res.read().decode("utf-8"))
    content = body["choices"][0]["message"]["content"].strip()
    if content.startswith("```"):
        content = content.split("\n", 1)[1].rsplit("```", 1)[0].strip()
    result = json.loads(content)
    if not all(k in result for k in ("summary", "filename", "code")):
        raise ValueError("Model response must contain summary, filename and code.")
    if not all(isinstance(result[k], str) for k in ("summary", "filename", "code")):
        raise ValueError("Model returned invalid field types.")
    return result

def run_core_tests(config: dict) -> tuple[bool, str, int, int]:
    runs = min(max(int(config.get("max_test_runs", 10)), 1), 10)
    command = [sys.executable, "-m", "pytest", "-q", str(TESTS)]
    passed = 0
    output = ""
    for index in range(runs):
        try:
            result = subprocess.run(
                command, cwd=ROOT, capture_output=True, text=True,
                timeout=45, shell=False
            )
            output = (result.stdout + "\n" + result.stderr)[-6000:]
            if result.returncode != 0:
                return False, f"Run {index + 1}/{runs} failed:\n{output}", passed, runs
            passed += 1
        except Exception as exc:
            return False, str(exc), passed, runs
    return True, output, passed, runs

def plan_task() -> None:
    task = input("Task to plan: ").strip()
    try:
        for i, step in enumerate(make_plan(task), 1):
            print(f"{i}. {step}")
    except ValueError as exc:
        print(exc)

def add_memory() -> None:
    note = input("Memory note: ").strip()
    tags = input("Tags (comma separated, optional): ").split(",")
    try:
        item = remember(MEMORY_FILE, note, tags)
        print(f"Saved memory #{item['id']}.")
    except ValueError as exc:
        print(exc)

def show_memory() -> None:
    query = input("Search memory (blank = recent): ").strip()
    found = recall(MEMORY_FILE, query)
    if not found:
        print("No matching notes.")
    for item in found:
        print(f"#{item['id']} [{', '.join(item['tags'])}] {item['note']}")

def improve(config: dict, state: dict) -> None:
    task = input("Describe the Python feature to build/improve: ").strip()
    if not task:
        print("No task entered."); return
    print("\n[1/4] Local Brain plan:")
    for i, step in enumerate(make_plan(task), 1):
        print(f"  {i}. {step}")
    print("\n[2/4] Generating candidate with configured model...")
    result = call_model(task, config)
    target = safe_workspace_path(WORKSPACE, result["filename"])
    findings = inspect_candidate(result["code"])
    if findings:
        print("\nCandidate rejected by static review:")
        for finding in findings: print(" -", finding)
        return
    target.parent.mkdir(parents=True, exist_ok=True)
    target.write_text(result["code"], encoding="utf-8")
    print("[3/4] Candidate saved; syntax and basic static checks passed.")
    print("[4/4] Running EVOLVE AI's own test suite up to 10 times.")
    ok, output, passed, total = run_core_tests(config)
    record = {
        "time": time.strftime("%Y-%m-%d %H:%M:%S"),
        "task": task, "summary": result["summary"],
        "candidate": str(target.relative_to(ROOT)),
        "core_test_runs_passed": passed, "core_test_runs_requested": total,
        "core_tests_passed": ok,
        "note": "Core tests do not execute or prove the generated candidate."
    }
    state.setdefault("history", []).append(record)
    save_json(STATE_FILE, state)
    remember(MEMORY_FILE, f"Requested: {task}. Candidate: {target.name}. "
             f"Summary: {result['summary']}. Core test result: {passed}/{total}.",
             ["code-generation", "project-history"])
    print(f"\nCandidate: {target}")
    print(f"Core test runs: {passed}/{total}")
    print("Candidate is NOT automatically executed or integrated.")
    print("Review it before moving it into a real project.")
    if not ok:
        print(output)

def main() -> None:
    WORKSPACE.mkdir(exist_ok=True)
    config = load_json(CONFIG_FILE, DEFAULT_CONFIG)
    state = load_json(STATE_FILE, {"history": []})
    print("\n=== EVOLVE AI v1.2 — Brain + Memory ===")
    print("1. Plan a coding task (works offline)")
    print("2. Save a memory note (works offline)")
    print("3. Search memory (works offline)")
    print("4. Generate and inspect code (needs configured AI model)")
    print("5. Run core tests (works offline)")
    print("6. Show improvement history")
    print("7. Exit")
    choice = input("Choose: ").strip()
    try:
        if choice == "1": plan_task()
        elif choice == "2": add_memory()
        elif choice == "3": show_memory()
        elif choice == "4": improve(config, state)
        elif choice == "5":
            ok, output, passed, total = run_core_tests(config)
            print(f"Core tests: {passed}/{total} {'PASS' if ok else 'FAIL'}\n{output}")
        elif choice == "6":
            print(json.dumps(state.get("history", [])[-20:], indent=2, ensure_ascii=False))
        else: print("Goodbye.")
    except Exception as exc:
        print(f"[ERROR] {type(exc).__name__}: {exc}")

if __name__ == "__main__":
    main()
