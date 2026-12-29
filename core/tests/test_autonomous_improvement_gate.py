import tempfile
import unittest
from pathlib import Path

from core.autonomous_improvement_gate import (
    AutonomousImprovementGate,
    FileChange,
)


class AutonomousImprovementGateTests(unittest.TestCase):
    def setUp(self):
        self.gate = AutonomousImprovementGate()

    def test_requires_ten_checks_and_test_runner(self):
        result = self.gate.inspect(
            [FileChange("core/example.py", "VALUE = 1\n")], None
        )
        self.assertEqual(len(result.checks), 10)
        self.assertFalse(result.passed)

    def test_rejects_path_traversal_and_out_of_scope(self):
        result = self.gate.inspect(
            [FileChange("../outside.py", "VALUE = 1\n")],
            lambda root: True,
        )
        self.assertFalse(result.passed)

    def test_rejects_dangerous_code(self):
        result = self.gate.inspect(
            [FileChange("core/example.py", "eval('1 + 1')\n")],
            lambda root: True,
        )
        self.assertFalse(result.passed)

    def test_applies_when_all_checks_and_tests_pass(self):
        with tempfile.TemporaryDirectory() as directory:
            result = self.gate.apply(
                directory,
                [FileChange("core/example.py", "VALUE = 42\n")],
                lambda root: (root / "core/example.py").read_text() == "VALUE = 42\n",
            )
            self.assertTrue(result.passed)
            self.assertEqual(
                (Path(directory) / "core/example.py").read_text(),
                "VALUE = 42\n",
            )

    def test_rolls_back_when_project_tests_fail(self):
        with tempfile.TemporaryDirectory() as directory:
            target = Path(directory) / "core/example.py"
            target.parent.mkdir()
            target.write_text("VALUE = 1\n")
            result = self.gate.apply(
                directory,
                [FileChange("core/example.py", "VALUE = 2\n")],
                lambda root: False,
            )
            self.assertFalse(result.passed)
            self.assertEqual(target.read_text(), "VALUE = 1\n")


if __name__ == "__main__":
    unittest.main()
