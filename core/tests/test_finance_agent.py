import unittest

from core.finance_agent import (
    FinanceAgent,
    Transaction,
    calculate_self_employment_summary,
    monthly_breakdown,
)


class FinanceAgentTests(unittest.TestCase):
    def setUp(self):
        self.transactions = [
            Transaction("2026-11", "Client UI retainer", 120000, "income", "consulting"),
            Transaction("2026-11", "Laptop stand & software", 14000, "expense", "equipment"),
            Transaction("2026-12", "Web app milestone", 180000, "income", "development"),
            Transaction("2026-12", "Cloud hosting & internet", 9500, "expense", "operations"),
        ]

    def test_sample_summary(self):
        self.assertEqual(
            calculate_self_employment_summary(self.transactions),
            {
                "gross_income": 300000.0,
                "total_expenses": 23500.0,
                "net_profit": 276500.0,
                "tax_reserve": 55300.0,
                "take_home": 221200.0,
            },
        )

    def test_monthly_breakdown(self):
        result = monthly_breakdown(self.transactions)
        self.assertEqual(result["2026-11"]["net"], 106000.0)
        self.assertEqual(result["2026-12"]["net"], 170500.0)

    def test_loss_is_preserved(self):
        txs = [Transaction("2026-12", "Sales", 10, "income"),
               Transaction("2026-12", "Costs", 25, "expense")]
        result = calculate_self_employment_summary(txs)
        self.assertEqual(result["net_profit"], -15.0)
        self.assertEqual(result["tax_reserve"], 0.0)
        self.assertEqual(result["take_home"], -15.0)

    def test_invalid_amount_rejected(self):
        with self.assertRaises(ValueError):
            calculate_self_employment_summary([
                Transaction("2026-12", "bad", -1, "expense")
            ])

    def test_invalid_month_rejected(self):
        with self.assertRaises(ValueError):
            monthly_breakdown([Transaction("2026-13", "bad", 1, "income")])

    def test_invalid_tax_rate_rejected(self):
        with self.assertRaises(ValueError):
            calculate_self_employment_summary([], tax_reserve_rate=1.5)

    def test_finance_agent_returns_notice(self):
        result = FinanceAgent().summarize(self.transactions)
        self.assertEqual(result["summary"]["take_home"], 221200.0)
        self.assertIn("not an Indian income-tax calculation", result["notice"])


if __name__ == "__main__":
    unittest.main()
