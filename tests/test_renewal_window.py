import sys, unittest
from datetime import date
sys.path.insert(0, "tools")
from renewal_window import Contract, days_to_auto_renew, renewal_status, urgent_contracts

TODAY = date(2026, 12, 25)
C = [
    Contract("saas-a", date(2027, 2, 1), 30),
    Contract("saas-b", date(2027, 1, 5), 30),
    Contract("saas-c", date(2026, 12, 20), 30),
    Contract("saas-d", date(2027, 6, 1), 60),
]

class T(unittest.TestCase):
    def test_days(self):
        self.assertEqual(days_to_auto_renew(C[0], TODAY), 8)
        self.assertEqual(days_to_auto_renew(C[1], TODAY), -19)
    def test_status(self):
        self.assertEqual(renewal_status(C[0], TODAY), "urgent")
        self.assertEqual(renewal_status(C[1], TODAY), "locked-in")
        self.assertEqual(renewal_status(C[3], TODAY), "distant")
    def test_urgent(self):
        self.assertEqual([c.name for c in urgent_contracts(C, TODAY)], ["saas-a"])

if __name__ == "__main__":
    unittest.main()
