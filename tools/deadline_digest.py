"""Legal deadline digest builder."""
from dataclasses import dataclass
from datetime import date

@dataclass
class Deadline:
    matter: str
    title: str
    due: date
    owner: str = ""
    done: bool = False

def days_until(deadline, today):
    return (deadline.due - today).days

def bucket(deadline, today):
    if deadline.done:
        return "done"
    d = days_until(deadline, today)
    if d < 0:
        return "overdue"
    if d == 0:
        return "today"
    if d <= 7:
        return "this_week"
    return "later"

def build_digest(deadlines, today):
    groups = {"overdue": [], "today": [], "this_week": [], "later": [], "done": []}
    for dl in sorted(deadlines, key=lambda d: (d.due, d.matter, d.title)):
        groups[bucket(dl, today)].append(dl)
    return groups

def digest_counts(digest):
    return {k: len(v) for k, v in digest.items()}

def urgent(deadlines, today):
    digest = build_digest(deadlines, today)
    return digest["overdue"] + digest["today"]
