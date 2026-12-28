"""Advanced deterministic finance analysis for GOD AI.

This module performs arithmetic and planning estimates only. It is not a bank,
investment, lending, or tax-advice service.
"""
from __future__ import annotations

from dataclasses import dataclass
from math import ceil, isfinite
from typing import Iterable

from core.finance_agent import Transaction, monthly_breakdown


@dataclass(frozen=True)
class BudgetLimit:
    category: str
    monthly_limit: float


@dataclass(frozen=True)
class Debt:
    name: str
    principal: float
    annual_interest_rate: float  # percentage, e.g. 12.5 means 12.5%
    monthly_payment: float


@dataclass(frozen=True)
class SavingsGoal:
    name: str
    target_amount: float
    current_amount: float
    monthly_contribution: float


@dataclass(frozen=True)
class BalanceItem:
    name: str
    value: float


def _amount(value: float, label: str) -> float:
    if isinstance(value, bool) or not isinstance(value, (int, float)):
        raise ValueError(f"{label} must be a number")
    if not isfinite(value) or value < 0:
        raise ValueError(f"{label} must be finite and non-negative")
    return float(value)


def _name(value: str, label: str) -> str:
    if not isinstance(value, str) or not value.strip():
        raise ValueError(f"{label} cannot be empty")
    return value.strip()


def _debt_projection(debt: Debt) -> dict:
    principal = _amount(debt.principal, "debt principal")
    payment = _amount(debt.monthly_payment, "monthly payment")
    rate = _amount(debt.annual_interest_rate, "annual interest rate")
    if rate > 1000:
        raise ValueError("annual interest rate is outside supported range")
    if principal == 0:
        return {"name": _name(debt.name, "debt name"), "months_to_payoff": 0,
                "total_interest_estimate": 0.0, "status": "paid"}
    monthly_rate = rate / 1200.0
    first_month_interest = principal * monthly_rate
    if payment <= first_month_interest:
        return {"name": _name(debt.name, "debt name"), "months_to_payoff": None,
                "total_interest_estimate": None,
                "status": "payment_not_enough_to_reduce_principal"}
    balance = principal
    total_interest = 0.0
    months = 0
    while balance > 0.005 and months < 1200:
        interest = balance * monthly_rate
        total_interest += interest
        balance = max(0.0, balance + interest - payment)
        months += 1
    if balance > 0.005:
        return {"name": _name(debt.name, "debt name"), "months_to_payoff": None,
                "total_interest_estimate": None, "status": "over_100_years"}
    return {"name": _name(debt.name, "debt name"), "months_to_payoff": months,
            "total_interest_estimate": round(total_interest, 2), "status": "projected"}


class AdvancedFinanceAgent:
    """Budget, cash-flow, debt, savings and net-worth analysis without an LLM."""

    name = "Advanced Finance Agent"

    def analyze(
        self,
        transactions: Iterable[Transaction],
        budgets: Iterable[BudgetLimit] = (),
        debts: Iterable[Debt] = (),
        savings_goals: Iterable[SavingsGoal] = (),
        assets: Iterable[BalanceItem] = (),
        liabilities: Iterable[BalanceItem] = (),
    ) -> dict:
        txs = list(transactions)
        budget_items = list(budgets)
        debt_items = list(debts)
        goal_items = list(savings_goals)
        asset_items = list(assets)
        liability_items = list(liabilities)

        category_spend: dict[str, float] = {}
        for tx in txs:
            if not isinstance(tx, Transaction):
                raise ValueError("transactions must contain Transaction items")
            # Reuse the canonical validator and monthly aggregation.
            monthly_breakdown([tx])
            if tx.tx_type == "expense":
                category = _name(tx.category, "transaction category")
                category_spend[category] = category_spend.get(category, 0.0) + tx.amount

        budget_report = []
        for item in budget_items:
            category = _name(item.category, "budget category")
            limit = _amount(item.monthly_limit, "monthly budget")
            spent = category_spend.get(category, 0.0)
            budget_report.append({
                "category": category, "monthly_limit": round(limit, 2),
                "recorded_expenses": round(spent, 2),
                "remaining": round(limit - spent, 2),
                "status": "over_budget" if spent > limit else "within_budget",
            })

        debt_report = [_debt_projection(item) for item in debt_items]
        savings_report = []
        for goal in goal_items:
            target = _amount(goal.target_amount, "savings target")
            current = _amount(goal.current_amount, "current savings")
            contribution = _amount(goal.monthly_contribution, "monthly contribution")
            remaining = max(0.0, target - current)
            months = 0 if remaining == 0 else (
                ceil(remaining / contribution) if contribution > 0 else None
            )
            savings_report.append({
                "name": _name(goal.name, "savings goal"),
                "target_amount": round(target, 2),
                "current_amount": round(current, 2),
                "remaining": round(remaining, 2),
                "months_to_goal": months,
                "status": "achieved" if remaining == 0 else (
                    "on_track_estimate" if months is not None else "no_contribution_set"
                ),
            })

        total_assets = sum(_amount(x.value, "asset value") for x in asset_items)
        total_liabilities = sum(_amount(x.value, "liability value") for x in liability_items)
        return {
            "cash_flow_by_month": monthly_breakdown(txs),
            "budget_analysis": budget_report,
            "debt_payoff_estimates": debt_report,
            "savings_goals": savings_report,
            "net_worth": {
                "total_assets": round(total_assets, 2),
                "total_liabilities": round(total_liabilities, 2),
                "net_worth": round(total_assets - total_liabilities, 2),
            },
            "disclaimer": (
                "Planning estimates only. Debt projections assume a constant rate and "
                "payment with no fees or new borrowing. Budget results use the supplied "
                "transactions; savings projections exclude interest. Not tax, investment, "
                "credit, or legal advice."
            ),
        }
