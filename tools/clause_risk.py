"""Flag risky contract clauses against a simple playbook. Flags only; humans decide."""
import re
RULES=[
 ("uncapped_liability","high",r"unlimited liability|liability shall not be capped"),
 ("uncapped_indemnity","high",r"indemnif\w+[^.]{0,80}(all|any and all) (claims|losses)"),
 ("auto_renewal","medium",r"automatically renew"),
 ("unilateral_termination","medium",r"(vendor|supplier|provider) may terminate[^.]{0,60}(at any time|for convenience)"),
 ("unilateral_price_change","medium",r"may (increase|change) (the )?(fees|price)[^.]{0,40}(at any time|in its sole discretion)"),
 ("broad_ip_assignment","high",r"all intellectual property[^.]{0,60}(assign|belong|vest)"),
 ("long_payment_terms","low",r"net\s*(60|90|120)\b"),
]
REQUIRED={"limitation of liability":r"limitation of liability|liability[^.]{0,40}cap",
          "data protection":r"data protection|personal data|gdpr",
          "confidentiality":r"confidential"}
def flag_clauses(text):
    low=text.lower(); flags=[]
    for name,level,pat in RULES:
        m=re.search(pat,low)
        if m: flags.append({"rule":name,"level":level,"evidence":text[m.start():m.end()]})
    missing=[name for name,pat in REQUIRED.items() if not re.search(pat,low)]
    score=sum({"high":40,"medium":20,"low":10}[f["level"]] for f in flags)+15*len(missing)
    return {"flags":flags,"missing_clauses":missing,"risk_score":min(100,score),
            "route_to":"senior_counsel" if score>=60 else "legal_ops" if score>=25 else "standard_review"}
