import unittest

from core.advanced_finance import (
    AdvancedFinanceAgent, BalanceItem, BudgetLimit, Debt, SavingsGoal,
)
from core.finance_agent import Transaction


class AdvancedFinanceAgentTests(unittest.TestCase):
    def setUp(self):
        self.agent = AdvancedFinanceAgent()
        self.transactions = [
            Transaction("2026-11", "Salary", 50000, "income", "salary"),
            Transaction("2026-11", "Rent", 12000, "expense", "housing"),
            Transaction("2026-11", "Food", 6000, "expense", "food"),
            Transaction("2026-12", "Salary", 50000, "income", "salary"),
            Transaction("2026-12", "Food", 7000, "expense", "food"),
        ]

    def test_budget_cashflow_and_net_worth(self):
        result = self.agent.analyze(
            self.transactions,
            budgets=[BudgetLimit("food", 10000), BudgetLimit("housing", 10000)],
            assets=[BalanceItem("savings", 80000)],
            liabilities=[BalanceItem("loan", 30000)],
        )
        self.assertEqual(result["budget_analysis"][0]["recorded_expenses"], 13000.0)
        self.assertEqual(result["budget_analysis"][0]["status"], "over_budget")
        self.assertEqual(result["cash_flow_by_month"]["2026-11"]["net"], 32000.0)
        self.assertEqual(result["net_worth"]["net_worth"], 50000.0)

    def test_debt_projection(self):
        result = self.agent.analyze([], debts=[Debt("personal loan", 10000, 12, 1000)])
        debt = result["debt_payoff_estimates"][0]
        self.assertEqual(debt["status"], "projected")
        self.assertGreater(debt["months_to_payoff"], 0)

    def test_payment_below_interest_is_flagged(self):
        result = self.agent.analyze([], debts=[Debt("large loan", 100000, 24, 100)])
        self.assertEqual(
            result["debt_payoff_estimates"][0]["status"],
            "payment_not_enough_to_reduce_principal",
        )

    def test_savings_goal_projection(self):
        result = self.agent.analyze(
            [], savings_goals=[SavingsGoal("emergency fund", 50000, 10000, 5000)]
        )
        self.assertEqual(result["savings_goals"][0]["months_to_goal"], 8)

    def test_invalid_budget_rejected(self):
        with self.assertRaises(ValueError):
            self.agent.analyze([], budgets=[BudgetLimit("food", -1)])

    def test_zero_payment_goal_is_not_divided_by_zero(self):
        result = self.agent.analyze(
            [], savings_goals=[SavingsGoal("goal", 1000, 0, 0)]
        )
        self.assertIsNone(result["savings_goals"][0]["months_to_goal"])


if __name__ == "__main__":
    unittest.main()
