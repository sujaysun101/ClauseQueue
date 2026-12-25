"""Contract intake triage: completeness, SLA risk, renewal exposure."""
from datetime import date
REQUIRED=["counterparty","type","value","owner","requested_by","due"]
def validate(req):
    return [f"missing {f}" for f in REQUIRED if req.get(f) in (None,"")]
def sla_status(req,today=None):
    today=today or date.today()
    due=date.fromisoformat(req["due"]); days=(due-today).days
    if days<0: return "overdue"
    if days<=2: return "at_risk"
    return "on_track"
def renewal_risk(contracts,today=None,window_days=90):
    today=today or date.today(); out=[]
    for c in contracts:
        d=(date.fromisoformat(c["renewal"])-today).days
        if 0<=d<=window_days and not c.get("owner"): out.append(c["counterparty"])
    return out
