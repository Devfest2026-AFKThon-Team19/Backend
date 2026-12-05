"""Checks an ApplicationResponse right after POST /api/applications (AT-01).

Usage: python3 plan/fixtures/check_analysis.py <response.json> <expected deadline YYYY-MM-DD or none> <expected limits, e.g. 500,700>
Prints one line per failed rule and exits 1, or prints PASS and exits 0.
"""
import datetime
import json
import sys
import zoneinfo

body = json.load(open(sys.argv[1], encoding="utf-8"))
expected_deadline = None if sys.argv[2] == "none" else sys.argv[2]
expected_limits = [int(x) for x in sys.argv[3].split(",")] if len(sys.argv) > 3 and sys.argv[3] else []
fails = []


def need(cond, msg):
    if not cond:
        fails.append(msg)


need(isinstance(body.get("id"), int), "id is not a number")
need(body.get("deadline") == expected_deadline, f"deadline {body.get('deadline')!r} != {expected_deadline!r}")
if expected_deadline:
    today = datetime.datetime.now(zoneinfo.ZoneInfo("Asia/Seoul")).date()
    n = (datetime.date.fromisoformat(expected_deadline) - today).days
    label = "D-DAY" if n == 0 else (f"D-{n}" if n > 0 else f"D+{-n}")
    need(body.get("daysLeft") == n, f"daysLeft {body.get('daysLeft')} != {n}")
    need(body.get("ddayLabel") == label, f"ddayLabel {body.get('ddayLabel')!r} != {label!r}")
else:
    need(body.get("daysLeft") is None, "daysLeft is not null")
    need(body.get("ddayLabel") == "마감일 미정", f"ddayLabel {body.get('ddayLabel')!r} != '마감일 미정'")
need(body.get("status") == "ANALYZED" and body.get("statusLabel") == "분석 완료", "status/statusLabel not ANALYZED/분석 완료")

qs = body.get("questions") or []
need([q.get("charLimit") for q in qs] == expected_limits, f"charLimits {[q.get('charLimit') for q in qs]} != {expected_limits}")
need([q.get("id") for q in qs] == [f"q{i}" for i in range(1, len(qs) + 1)], "question ids are not q1..qn in order")
need([q.get("order") for q in qs] == list(range(1, len(qs) + 1)), "question order is not 1..n")
need(all(q.get("limitIncludesSpaces") is True and q.get("origin") == "POSTING" for q in qs), "limitIncludesSpaces/origin wrong")

reqs = body.get("requirements") or []
need(len(reqs) >= 1, "no requirements")
need(all(r.get("category") in ("REQUIRED", "PREFERRED") for r in reqs), "requirement category outside the enum")
cards = body.get("cards") or []
card_ids = {c["id"] for c in cards}
need(len(cards) >= 1, "no cards")
need(all(set(r.get("matchedCardIds", [])) <= card_ids for r in reqs), "matchedCardIds names an unknown card")

cqs = body.get("coachingQuestions") or []
fields = {"situation": "SITUATION", "role": "ROLE", "action": "ACTION", "result": "RESULT"}
expected_pairs = sorted((c["id"], f) for c in cards for k, f in fields.items() if c.get(k) is None)
actual_pairs = sorted((q.get("cardId"), q.get("field")) for q in cqs)
need(expected_pairs == actual_pairs, f"coaching questions {actual_pairs} != one per null field {expected_pairs}")
need(any(q.get("field") == "RESULT" for q in cqs), "no coaching question with field RESULT")
need(all(q.get("answer") is None for q in cqs), "an answer is already set")
need(body.get("drafts") == [], "drafts is not []")

if fails:
    print("\n".join("FAIL " + f for f in fails))
    sys.exit(1)
print("PASS")
