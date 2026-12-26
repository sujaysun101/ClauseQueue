
import unittest,sys; sys.path.insert(0,"tools")
from risk_score import score_clause, flag
class T(unittest.TestCase):
 def test_score(self):
  out=score_clause("Party agrees to indemnify and accepts unlimited liability")
  self.assertEqual(out["score"],8); self.assertTrue(flag("Party agrees to indemnify and accepts unlimited liability"))
 def test_clean(self): self.assertEqual(score_clause("Payment due in 30 days")["score"],0)
if __name__=="__main__": unittest.main()
