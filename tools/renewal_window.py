"""Contract renewal window finder (days to auto-renew)."""
from dataclasses import dataclass
from datetime import date, timedelta

@dataclass
class Contract:
    name: str
    end_date: date
    notice_days: int

    @property
    def notice_deadline(self):
        return self.end_date - timedelta(days=self.notice_days)

def days_to_auto_renew(contract, today):
    """Days until the notice deadline passes and the contract auto-renews."""
    return (contract.notice_deadline - today).days

def renewal_status(contract, today):
    days = days_to_auto_renew(contract, today)
    if days < 0:
        return "locked-in"
    if days <= 14:
        return "urgent"
    if days <= 45:
        return "open"
    return "distant"

def urgent_contracts(contracts, today):
    due = [c for c in contracts if renewal_status(c, today) in ("urgent", "open")]
    return sorted(due, key=lambda c: days_to_auto_renew(c, today))
