"""GOD AI orchestration foundation.

500 logical specialist profiles are routing identities, not 500 separate models.
Only selected specialists are invoked for a task. Generated code is never executed
or applied automatically; improvements are proposals requiring owner approval.
"""
from __future__ import annotations

from dataclasses import asdict, dataclass
from pathlib import Path
from typing import Callable, Optional
from core.finance_agent import FinanceAgent, Transaction
from core.advanced_finance import (
    AdvancedFinanceAgent, BalanceItem, BudgetLimit, Debt, SavingsGoal,
)
import json
import re
import time
import uuid


DEPARTMENTS = {
    "engineering": ("software", "coding", "debug", "api", "app", "android", "python"),
    "research": ("research", "source", "evidence", "internet", "compare", "study"),
    "security": ("security", "defensive", "privacy", "audit", "permission", "secure"),
    "business": ("business", "marketing", "sales", "customer", "strategy", "startup", "finance", "income", "expense", "profit", "tax"),
    "data": ("data", "database", "analytics", "statistics", "csv", "sql"),
    "writing": ("write", "content", "article", "script", "translate", "hindi"),
    "science": ("science", "physics", "chemistry", "biology", "experiment"),
    "design": ("design", "ui", "ux", "image", "layout", "accessibility"),
    "learning": ("learn", "teach", "explain", "course", "lesson", "practice"),
    "operations": ("plan", "workflow", "automation", "organize", "schedule", "support"),
}


@dataclass(frozen=True)
class AgentProfile:
    agent_id: str
    name: str
    department: str
    specialty_number: int
    keywords: tuple[str, ...]


class AgentRegistry:
    """Builds exactly 10 departments x 50 = 500 logical profiles."""

    def __init__(self) -> None:
        profiles = []
        for department, keywords in DEPARTMENTS.items():
            for number in range(1, 51):
                profiles.append(AgentProfile(
                    agent_id=f"{department[:3].upper()}-{number:03d}",
                    name=f"{department.title()} Specialist {number:02d}",
                    department=department,
                    specialty_number=number,
                    keywords=keywords,
                ))
        self.profiles = tuple(profiles)
        if len(self.profiles) != 500:
            raise RuntimeError("Agent registry must contain exactly 500 profiles")

    def route(self, task: str, limit: int = 3) -> list[AgentProfile]:
        if not isinstance(task, str) or not task.strip():
            raise ValueError("Task cannot be empty")
        if limit < 1 or limit > 5:
            raise ValueError("Specialist limit must be between 1 and 5")
        words = set(re.findall(r"[a-z0-9]+", task.lower()))
        scored = []
        for department, keywords in DEPARTMENTS.items():
            score = sum(1 for keyword in keywords if keyword in words)
            if score:
                scored.append((score, department))
        scored.sort(key=lambda item: (-item[0], item[1]))
        selected = []
        for _, department in scored[:limit]:
            selected.append(next(p for p in self.profiles if p.department == department))
        if not selected:
            selected = [self.profiles[-1]]
        return selected


@dataclass
class TaskRecord:
    task_id: str
    task: str
    status: str
    created_at: float
    selected_agents: list[str]
    result: str = ""
    error: str = ""


class TaskStore:
    """Small local JSON task ledger; callers choose a private storage location."""

    def __init__(self, path: str = "data/task_history.json") -> None:
        self.path = Path(path)

    def save(self, record: TaskRecord) -> None:
        self.path.parent.mkdir(parents=True, exist_ok=True)
        records = []
        if self.path.exists():
            try:
                records = json.loads(self.path.read_text(encoding="utf-8"))
                if not isinstance(records, list):
                    records = []
            except (OSError, json.JSONDecodeError):
                records = []
        records.append(asdict(record))
        # Keep a bounded history to prevent unbounded local growth.
        self.path.write_text(
            json.dumps(records[-200:], ensure_ascii=False, indent=2),
            encoding="utf-8",
        )


class TaskOrchestrator:
    """Coordinator -> up to 3 specialists -> reviewer (max 5 model calls)."""

    def __init__(self, model_call: Optional[Callable[[str, str], str]] = None,
                 store: Optional[TaskStore] = None) -> None:
        self.registry = AgentRegistry()
        self.model_call = model_call
        self.store = store

    def run_finance(self, transactions: list[Transaction], tax_reserve_rate: float = 0.20) -> dict:
        """Run the deterministic finance specialist without consuming an AI API call."""
        return FinanceAgent().summarize(transactions, tax_reserve_rate)

    def run_advanced_finance(self, transactions: list[Transaction], budgets: list[BudgetLimit] | None = None, debts: list[Debt] | None = None, savings_goals: list[SavingsGoal] | None = None, assets: list[BalanceItem] | None = None, liabilities: list[BalanceItem] | None = None) -> dict:
        """Run full deterministic finance analysis without an AI API call."""
        return AdvancedFinanceAgent().analyze(
            transactions=transactions,
            budgets=budgets or [],
            debts=debts or [],
            savings_goals=savings_goals or [],
            assets=assets or [],
            liabilities=liabilities or [],
        )

    def run(self, task: str) -> TaskRecord:
        if not isinstance(task, str) or not task.strip():
            raise ValueError("Task cannot be empty")
        agents = self.registry.route(task, limit=3)
        record = TaskRecord(
            task_id=uuid.uuid4().hex[:12],
            task=task.strip(),
            status="planned",
            created_at=time.time(),
            selected_agents=[agent.agent_id for agent in agents],
        )
        try:
            if self.model_call is None:
                record.result = (
                    "Plan created. Connect a model provider to execute it. "
                    f"Selected departments: {', '.join(a.department for a in agents)}."
                )
            else:
                plan = self.model_call(
                    "coordinator",
                    "Create a concise task plan. Do not claim actions were performed. "
                    "Task: " + task,
                )
                specialist_outputs = []
                for agent in agents:
                    specialist_outputs.append(self.model_call(
                        agent.department,
                        f"Task: {task}\nCoordinator plan: {plan}\n"
                        "Return a concise result, assumptions and uncertainties.",
                    ))
                review = self.model_call(
                    "reviewer",
                    "Review this work for errors, unsupported claims, omissions and "
                    "safety. Do not add hidden reasoning.\nTask: " + task
                    + "\nPlan: " + plan
                    + "\nSpecialist results:\n" + "\n".join(specialist_outputs),
                )
                record.result = (
                    "PLAN\n" + plan + "\n\nSPECIALISTS\n"
                    + "\n".join(specialist_outputs) + "\n\nREVIEW\n" + review
                )
            record.status = "completed"
        except Exception as exc:
            message = str(exc)
            record.status = "blocked" if "429" in message or "quota" in message.lower() else "failed"
            record.error = message[:500]
            record.result = (
                "Quota limit reached. Stop and wait for quota reset; no automatic retry."
                if record.status == "blocked" else "Task failed; inspect the error and retry manually."
            )
        if self.store:
            self.store.save(record)
        return record


@dataclass
class ImprovementProposal:
    proposal_id: str
    file_path: str
    rationale: str
    patch_text: str
    status: str = "awaiting_owner_approval"


class ImprovementGate:
    """Accepts bounded proposals only; never writes files or executes patches."""

    ALLOWED_PREFIXES = ("core/", "GOD-AI-DOCS/", "tests/")

    def propose(self, file_path: str, rationale: str, patch_text: str) -> ImprovementProposal:
        normalized = file_path.replace("\\", "/")
        parts = Path(normalized).parts
        if normalized.startswith("/") or ".." in parts:
            raise ValueError("Unsafe file path")
        if not normalized.startswith(self.ALLOWED_PREFIXES):
            raise ValueError("File path is outside the approved project areas")
        if not rationale.strip() or not patch_text.strip():
            raise ValueError("Rationale and patch are required")
        if len(patch_text) > 20000:
            raise ValueError("Patch exceeds the 20,000 character limit")
        return ImprovementProposal(
            proposal_id=uuid.uuid4().hex[:12],
            file_path=normalized,
            rationale=rationale.strip(),
            patch_text=patch_text,
        )


if __name__ == "__main__":
    system = TaskOrchestrator()
    item = system.run("Build and test a secure Android AI app")
    print(json.dumps(asdict(item), ensure_ascii=False, indent=2))
