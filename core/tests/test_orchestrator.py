import json
import tempfile
import unittest
from pathlib import Path

from core.orchestrator import AgentRegistry, ImprovementGate, TaskOrchestrator, TaskStore


class OrchestratorTests(unittest.TestCase):
    def test_registry_has_exactly_500_profiles(self):
        self.assertEqual(len(AgentRegistry().profiles), 500)

    def test_router_selects_relevant_departments(self):
        chosen = AgentRegistry().route("Build Android app and secure API")
        departments = {agent.department for agent in chosen}
        self.assertIn("engineering", departments)
        self.assertIn("security", departments)

    def test_empty_task_rejected(self):
        with self.assertRaises(ValueError):
            TaskOrchestrator().run(" ")

    def test_pipeline_uses_coordinator_specialists_and_reviewer(self):
        calls = []

        def fake_model(role, prompt):
            calls.append(role)
            return "ok:" + role

        result = TaskOrchestrator(model_call=fake_model).run("Write Python code")
        self.assertEqual(result.status, "completed")
        self.assertEqual(calls[0], "coordinator")
        self.assertEqual(calls[-1], "reviewer")
        self.assertLessEqual(len(calls), 5)

    def test_429_is_blocked_without_retry(self):
        calls = []

        def quota(role, prompt):
            calls.append(role)
            raise RuntimeError("HTTP 429 quota exceeded")

        result = TaskOrchestrator(model_call=quota).run("Research AI")
        self.assertEqual(result.status, "blocked")
        self.assertEqual(len(calls), 1)

    def test_improvement_requires_approval_and_never_applies(self):
        proposal = ImprovementGate().propose(
            "core/example.py", "Fix input validation", "diff --git ..."
        )
        self.assertEqual(proposal.status, "awaiting_owner_approval")

    def test_improvement_rejects_path_traversal(self):
        with self.assertRaises(ValueError):
            ImprovementGate().propose("../secrets.txt", "reason", "patch")

    def test_task_store_keeps_records(self):
        with tempfile.TemporaryDirectory() as directory:
            history_path = Path(directory) / "tasks.json"
            store = TaskStore(str(history_path))
            record = TaskOrchestrator(store=store).run("Explain AI")
            self.assertEqual(record.status, "completed")
            self.assertTrue(history_path.exists())
            saved = json.loads(history_path.read_text(encoding="utf-8"))
            self.assertEqual(len(saved), 1)
            self.assertEqual(saved[0]["task_id"], record.task_id)
            self.assertEqual(saved[0]["task"], "Explain AI")


if __name__ == "__main__":
    unittest.main()
