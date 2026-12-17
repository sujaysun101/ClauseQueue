import sys,os; sys.path.insert(0,os.path.join(os.path.dirname(__file__),"..","tools"))
from clause_risk import *
CLEAN="Limitation of liability: liability cap is 12 months fees. Confidential information and data protection under GDPR apply. Payment Net 30."
def test_clean_contract_low_risk():
    r=flag_clauses(CLEAN); assert r["flags"]==[] and r["missing_clauses"]==[] and r["route_to"]=="standard_review"
def test_high_risk_flags_with_evidence():
    r=flag_clauses(CLEAN+" The vendor has unlimited liability and this agreement will automatically renew.")
    rules={f["rule"] for f in r["flags"]}; assert {"uncapped_liability","auto_renewal"}<=rules
    assert all(f["evidence"] for f in r["flags"])
def test_missing_clauses_named():
    r=flag_clauses("Payment Net 90.")
    assert set(r["missing_clauses"])=={"limitation of liability","data protection","confidentiality"}
    assert r["route_to"] in ("legal_ops","senior_counsel")
