
"""Clause risk scoring against simple playbook weights."""
WEIGHTS={"unlimited liability":5,"auto-renew":2,"indemnify":3,"termination for convenience":2}
def score_clause(text):
    t=(text or "").lower(); hits={k:w for k,w in WEIGHTS.items() if k in t}
    return {"score": sum(hits.values()), "hits": sorted(hits)}
def flag(text, threshold=5): return score_clause(text)["score"]>=threshold
