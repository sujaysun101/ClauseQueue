import unittest,sys; sys.path.insert(0,"tools")
from intake import validate,sla_status,renewal_risk
from datetime import date
class T(unittest.TestCase):
 def test_missing_owner(self): self.assertIn("missing owner",validate({"counterparty":"Acme"}))
 def test_sla(self): self.assertEqual(sla_status({"due":"2026-12-13"},date(2026,12,12)),"at_risk")
 def test_renewal_without_owner(self):
  c=[{"counterparty":"Acme","renewal":"2027-01-15","owner":""}]
  self.assertEqual(renewal_risk(c,date(2026,12,12)),["Acme"])
if __name__=="__main__": unittest.main()
