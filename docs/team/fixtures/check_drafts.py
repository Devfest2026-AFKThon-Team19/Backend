"""Checks an ApplicationResponse right after POST /api/applications/{id}/drafts (AT-04).

Usage: python3 plan/fixtures/check_drafts.py <response.json> <coachingQuestionId> <answer> <number that must appear>
Prints one line per failed rule and exits 1, or prints PASS and exits 0.
"""
import json
import re
import sys
import unicodedata

body = json.load(open(sys.argv[1], encoding="utf-8"))
cq_id, answer, number = sys.argv[2], sys.argv[3], sys.argv[4]
fails = []


def need(cond, msg):
    if not cond:
        fails.append(msg)


def counts(text):
    t = unicodedata.normalize("NFC", text).replace("\r\n", "\n")
    with_spaces = len(t)
    without = sum(1 for ch in t if not (ch.isspace() or unicodedata.category(ch) == "Zs"))
    return with_spaces, without


need(body.get("status") == "DRAFTED" and body.get("statusLabel") == "초안 완료", "status/statusLabel not DRAFTED/초안 완료")
cq = [q for q in body.get("coachingQuestions", []) if q.get("id") == cq_id]
need(len(cq) == 1 and cq[0].get("answer") == answer, "the answer is not stored on the coaching question")

questions = body.get("questions", [])
drafts = body.get("drafts", [])
need([d.get("questionId") for d in drafts] == [q["id"] for q in questions], "not one draft per question in question order")
limits = {q["id"]: (q.get("charLimit"), q.get("limitIncludesSpaces")) for q in questions}
found_answer_sentence = False
for d in drafts:
    qid = d.get("questionId")
    sentences = d.get("sentences", [])
    need(d.get("text") == " ".join(s.get("text", "") for s in sentences), f"{qid}: text is not the sentences joined by one space")
    w, wo = counts(d.get("text", ""))
    need(d.get("charCountWithSpaces") == w, f"{qid}: charCountWithSpaces {d.get('charCountWithSpaces')} != {w}")
    need(d.get("charCountWithoutSpaces") == wo, f"{qid}: charCountWithoutSpaces {d.get('charCountWithoutSpaces')} != {wo}")
    limit, with_sp = limits.get(qid, (None, True))
    over = limit is not None and (w if with_sp else wo) > limit
    need(d.get("charLimit") == limit, f"{qid}: charLimit not copied from the question")
    need(d.get("overLimit") is over, f"{qid}: overLimit {d.get('overLimit')} != {over}")
    need(d.get("blanks") == re.findall(r"\[빈칸:\s*([^\]]+)\]", d.get("text", "")), f"{qid}: blanks do not match the [빈칸: …] in text")
    need(isinstance(d.get("coachingComments"), list), f"{qid}: coachingComments is not a list")
    for s in sentences:
        st = s.get("sourceType")
        need(st in ("CARD", "ANSWER", "NONE"), f"{qid}: sourceType {st!r}")
        if st == "NONE":
            need(s.get("sourceId") is None and s.get("verified") is False and s.get("verifyNote") == "NO_SOURCE", f"{qid}: NONE sentence fields wrong")
        need((s.get("verified") is True) == (s.get("verifyNote") is None), f"{qid}: verified/verifyNote disagree")
        need(s.get("hasBlank") == ("[빈칸:" in s.get("text", "")), f"{qid}: hasBlank wrong")
        if st == "ANSWER" and s.get("sourceId") == cq_id and number in s.get("text", ""):
            found_answer_sentence = True
need(found_answer_sentence, f"no sentence with sourceType ANSWER, sourceId {cq_id} and {number!r} in its text")

if fails:
    print("\n".join("FAIL " + f for f in fails))
    sys.exit(1)
print("PASS")
