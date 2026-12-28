"""Finance agent for income, expense, profit and planning summaries.

The tax reserve is a user-configurable planning estimate, not a tax calculation.
"""
from __future__ import annotations

from dataclasses import dataclass
from math import isfinite
import re
from typing import Dict, List, Literal, TypedDict

TxType = Literal["income", "expense"]


@dataclass(frozen=True)
class Transaction:
    month: str
    description: str
    amount: float
    tx_type: TxType
    category: str = "general"


class FinancialSummary(TypedDict):
    gross_income: float
    total_expenses: float
    net_profit: float
    tax_reserve: float
    take_home: float


def _validate_transaction(tx: Transaction) -> None:
    if tx.tx_type not in ("income", "expense"):
        raise ValueError(f"Unknown transaction type: {tx.tx_type}")
    if not isfinite(tx.amount) or tx.amount < 0:
        raise ValueError(f"Invalid amount for transaction: {tx.description}")
    if not re.fullmatch(r"\\d{4}-(0[1-9]|1[0-2])", tx.month):
        raise ValueError(f"Month must use YYYY-MM format: {tx.month}")


def calculate_self_employment_summary(
    transactions: List[Transaction],
    tax_reserve_rate: float = 0.20,
) -> FinancialSummary:
    if not isfinite(tax_reserve_rate) or not 0 <= tax_reserve_rate <= 1:
        raise ValueError("tax_reserve_rate must be between 0 and 1")

    gross_income = 0.0
    total_expenses = 0.0
    for tx in transactions:
        _validate_transaction(tx)
        if tx.tx_type == "income":
            gross_income += tx.amount
        else:
            total_expenses += tx.amount

    # Preserve a negative operating result instead of hiding a loss.
    net_profit = gross_income - total_expenses
    tax_reserve = max(0.0, net_profit) * tax_reserve_rate
    take_home = net_profit - tax_reserve
    return {
        "gross_income": round(gross_income, 2),
        "total_expenses": round(total_expenses, 2),
        "net_profit": round(net_profit, 2),
        "tax_reserve": round(tax_reserve, 2),
        "take_home": round(take_home, 2),
    }


def monthly_breakdown(
    transactions: List[Transaction],
) -> Dict[str, Dict[str, float]]:
    months: Dict[str, Dict[str, float]] = {}
    for tx in transactions:
        _validate_transaction(tx)
        bucket = months.setdefault(
            tx.month, {"income": 0.0, "expense": 0.0, "net": 0.0}
        )
        bucket[tx.tx_type] += tx.amount
        bucket["net"] = bucket["income"] - bucket["expense"]
    return {
        month: {key: round(value, 2) for key, value in values.items()}
        for month, values in sorted(months.items())
    }


class FinanceAgent:
    """Small deterministic finance specialist; does not need an LLM/API key."""

    name = "Finance Agent"

    def summarize(
        self,
        transactions: List[Transaction],
        tax_reserve_rate: float = 0.20,
    ) -> dict:
        return {
            "summary": calculate_self_employment_summary(
                transactions, tax_reserve_rate
            ),
            "monthly_breakdown": monthly_breakdown(transactions),
            "notice": (
                "Tax reserve is only a planning estimate, not an Indian income-tax "
                "calculation. Actual tax depends on the person's full tax situation."
            ),
        }


if __name__ == "__main__":
    sample_txs = [
        Transaction("2026-11", "Client UI retainer", 120000, "income", "consulting"),
        Transaction("2026-11", "Laptop stand & software", 14000, "expense", "equipment"),
        Transaction("2026-12", "Web app milestone", 180000, "income", "development"),
        Transaction("2026-12", "Cloud hosting & internet", 9500, "expense", "operations"),
    ]
    import json
    print(json.dumps(FinanceAgent().summarize(sample_txs), indent=2))
