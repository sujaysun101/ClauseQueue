import sys; sys.path.insert(0, "tools")
from datetime import date
from deadline_digest import Deadline, days_until, bucket, build_digest, digest_counts, urgent

TODAY = date(2026, 12, 25)
D = [Deadline("M1", "past filing", date(2026, 12, 20)),
     Deadline("M2", "today filing", date(2026, 12, 25)),
     Deadline("M3", "soon filing", date(2026, 12, 30)),
     Deadline("M4", "far filing", date(2027, 2, 1)),
     Deadline("M5", "closed filing", date(2026, 12, 20), done=True)]

def test_days_and_bucket():
    assert days_until(D[0], TODAY) == -5
    assert bucket(D[0], TODAY) == "overdue"
    assert bucket(D[1], TODAY) == "today"
    assert bucket(D[2], TODAY) == "this_week"
    assert bucket(D[3], TODAY) == "later"
    assert bucket(D[4], TODAY) == "done"

def test_digest_counts():
    assert digest_counts(build_digest(D, TODAY)) == {
        "overdue": 1, "today": 1, "this_week": 1, "later": 1, "done": 1}

def test_urgent_order():
    assert [d.title for d in urgent(D, TODAY)] == ["past filing", "today filing"]
