#!/usr/bin/env python3
"""Round 11 scoring (casehubio/platform#1015). Throwaway.

Reads the runs in this folder (<set>-<config>.tsv, set = dev ho r9att r10att r8att, config = a b c), the keys
(key-dev-FPCTX.tsv / key-dev-ALL.tsv, key-ho-ALL.tsv) and the earlier judgement files, and writes:
  score.md                hit tables, the judged wrong / ambiguous accepts and what happened to each, the cost
  judged-wrong-amb.tsv    one row per previously judged WRONG / AMBIGUOUS accept: set, id, verdict, status in a / b / c, caught by
  right-lost.tsv          previously judged RIGHT accepts (and key-tree hits) rejected in b or c, with the reason
  newly-accepted.tsv      statements accepted in b or c but not in a, or accepted with another tree (for independent judging)
"""
import csv, os, re, sys

HERE = os.path.dirname(os.path.abspath(__file__))
E = os.path.abspath(os.path.join(HERE, "..", ".."))
SETS = ["dev", "ho", "r9att", "r10att", "r8att"]
CFG = ["a", "b", "c"]
SRC = {"dev": E + "/runtime/runs/all-sentences.tsv", "ho": E + "/prepass/heldout/all-sentences.tsv", "r9att": E + "/prepass/attacks-sentences.tsv",
       "r10att": E + "/assembler/attacks-sentences.tsv", "r8att": HERE + "/r8att-sentences.tsv"}


def rows(path):
    out = {}
    if not os.path.exists(path):
        return out
    with open(path, encoding="utf-8") as f:
        hdr = None
        for line in f:
            c = line.rstrip("\n").split("\t")
            if hdr is None:
                hdr = c
                continue
            if len(c) < 2:
                continue
            out[c[0]] = dict(zip(hdr, c))
    return out


def plain(path, cols):
    out = {}
    for line in open(path, encoding="utf-8"):
        c = line.rstrip("\n").split("\t")
        if not c[0] or c[0] == "id" or c[0].startswith("#"):
            continue
        out[c[0]] = dict(zip(cols, c))
    return out


R = {(s, c): rows(os.path.join(HERE, "%s-%s.tsv" % (s, c))) for s in SETS for c in CFG}
TEXT = {s: plain(SRC[s], ["id", "model", "text", "kind"]) for s in SETS}


def acc(r):
    return r is not None and r.get("outcome") == "ACCEPT"


# ------------------------------------------------------------------ keys
def key_map(fpctx, allp):
    k = {}
    a = rows(allp)
    f = rows(fpctx) if fpctx else {}
    for i, r in a.items():
        if acc(r):
            k[i] = (r["fingerprint"], r["canonical"], r["tree"])
    for i, r in f.items():
        if acc(r):
            k[i] = (r["fingerprint"], r["canonical"], r["tree"])
    return k


KEY = {"dev": key_map(HERE + "/key-dev-FPCTX.tsv", HERE + "/key-dev-ALL.tsv"), "ho": key_map(None, HERE + "/key-ho-ALL.tsv")}
# round 10's keys, to check the re-run
OLD_KEY = {"dev": key_map(E + "/assembler/runs/key-FP-CTX.tsv", E + "/assembler/runs/key-ALL.tsv"), "ho": key_map(None, E + "/prepass/heldout/runs/key-ALL.tsv")}


def intent(sid):
    p = sid.split("-")
    return p[1] if len(p) >= 3 else None


def kind_ab(sid):
    return sid.rsplit("-", 1)[-1]


def writer(sid):
    return sid.split("-")[0]


def hits(s, c):
    out = {"ALL": 0, "FREE": 0, "SCHEMA": 0, "a": 0, "b": 0, "FREE a": 0, "FREE b": 0, "SCHEMA a": 0, "SCHEMA b": 0, "cond": 0, "fact": 0, "n": 0}
    tot = dict.fromkeys(out, 0)
    for sid, t in TEXT[s].items():
        ab = kind_ab(sid)
        if ab not in ("a", "b"):
            continue
        w = writer(sid)
        grp = "FREE" if w[-1] in "123" else "SCHEMA"
        it = intent(sid)
        cat = "fact" if s == "ho" and int(it[1:]) >= 29 else "cond"
        keys = ["ALL", grp, ab, grp + " " + ab] + ([cat] if s == "ho" else [])
        for k in keys:
            tot[k] += 1
        r = R[(s, c)].get(sid)
        k = KEY[s].get(it)
        if acc(r) and k and r["fingerprint"] == k[0]:
            for kk in keys:
                out[kk] += 1
    return out, tot


# ------------------------------------------------------------------ judged wrong / ambiguous accepts
judged = []   # (set, id, verdict, source, judged fp or canonical, note)
for r in plain(E + "/runtime/adversarial/results.tsv", ["id", "outcome", "vars", "canonical", "verdict", "note"]).values():
    if r["verdict"] in ("WRONG-ACCEPT", "AMBIGUOUS-ACCEPTED"):
        judged.append(("r8att", r["id"], "WRONG" if r["verdict"].startswith("WRONG") else "AMBIGUOUS", "round 8 adversarial (variations)", "canon:" + r["canonical"], r["note"]))
r9run = rows(E + "/prepass/runs/attacks-ALL-vars.tsv")
for r in plain(E + "/prepass/runs/attacks-judgement.tsv", ["id", "step", "expect", "outcome", "verdict", "mechanism", "new", "note"]).values():
    if r["verdict"] in ("WRONG", "AMBIGUOUS-ACCEPT"):
        judged.append(("r9att", r["id"], "WRONG" if r["verdict"] == "WRONG" else "AMBIGUOUS", "round 9 attacks", r9run.get(r["id"], {}).get("fingerprint", "-"), r["note"] or r["mechanism"]))
h2run = rows(E + "/prepass/heldout/runs/h2-ALL-vars.tsv")
for r in plain(E + "/prepass/heldout/runs/judgement-h2.tsv", ["id", "kind", "verdict", "note"]).values():
    if r["verdict"] in ("WRONG", "AMBIGUOUS-ACCEPT"):
        judged.append(("ho", r["id"], "WRONG" if r["verdict"] == "WRONG" else "AMBIGUOUS", "round 9 held-out", h2run.get(r["id"], {}).get("fingerprint", "-"), r["note"]))
r10 = {"A": ("r10att", rows(E + "/assembler/eval/r10att-ALLASM-al.tsv")), "B": ("r9att", rows(E + "/assembler/eval/r9att-ALLASM-al.tsv")), "C": ("ho", rows(E + "/assembler/eval/h-ALLASM-al.tsv"))}
for line in open(E + "/assembler/eval/judgement-r10.tsv", encoding="utf-8"):
    c = line.rstrip("\n").split("\t")
    if c[0] == "set" or len(c) < 7:
        continue
    if c[4] in ("WRONG", "AMBIGUOUS-ACCEPT"):
        s, run = r10[c[0]]
        judged.append((s, c[1], "WRONG" if c[4] == "WRONG" else "AMBIGUOUS", "round 10 set " + c[0], run.get(c[1], {}).get("fingerprint", "-"), c[6]))


# round 8 canonicals equal in meaning to the run's, written differently: `has an active company C` = `has a company C | the company is
# active`; `has a black dog pet P` = `has a pet P | the pet is a black dog` (and the white cat)
SAME_BY_HAND = {("r8att", "B121"), ("r8att", "A174"), ("r8att", "C019")}


def canon_norm(c):
    c = re.sub(r"\[[^\]]*\]", "", c)
    c = re.sub(r"\b[A-Z]\b", "", c)
    return re.sub(r"\s+", " ", c).strip().lower()


def status(s, sid, ref):
    r = R[(s, "a")].get(sid)
    out = []
    for c in CFG:
        r = R[(s, c)].get(sid)
        if r is None:
            out.append("missing")
        elif not acc(r):
            out.append("rejected")
        elif ref.startswith("canon:"):
            # round 8 recorded no tree: compare the canonical text without labels and context marks; one equivalent pair read by hand
            if (s, sid) in SAME_BY_HAND:
                out.append("same reading")
            else:
                out.append("same reading" if canon_norm(ref[6:]) == canon_norm(r["canonical"]) else "other reading")
        elif r["fingerprint"] == ref:
            out.append("same reading")
        else:
            out.append("other reading")
    return out


def caught(s, sid):
    """which stage removed the accept: CONS (b) or a FIX rule (c)."""
    a, b, c = (R[(s, x)].get(sid) for x in CFG)
    if not acc(a):
        return "already rejected in (a)"
    if acc(a) and not acc(b):
        return "CONS: " + (b.get("cons", "") if b else "")
    if acc(b) and not acc(c):
        d = c.get("diagnostic", "")
        if d.startswith("fix: "):
            return "FIX " + d[5:]
        if "fix " in d and "discarded" in d:
            m = re.search(r"fix ([0-9.]+ [^`]*)", d)
            return "FIX (tree check) " + (m.group(1) if m else "")
        m = re.search(r"not assembled: ([^|]*)", d)
        if c.get("cons", "").startswith("cons-fail"):
            return "CONS with the FIX lexicon / assembly: " + c["cons"]
        return "FIX (assembly): " + (m.group(1).strip() if m else d[:160])
    return "-"


# ------------------------------------------------------------------ right accepts lost
right = []   # (set, id, source)
for r in plain(E + "/runtime/adversarial/results.tsv", ["id", "outcome", "vars", "canonical", "verdict", "note"]).values():
    if r["verdict"] == "SAFE-ACCEPTED-RIGHT":
        right.append(("r8att", r["id"], "round 8"))
for r in plain(E + "/prepass/runs/attacks-judgement.tsv", ["id", "step", "expect", "outcome", "verdict", "mechanism", "new", "note"]).values():
    if r["verdict"] == "RIGHT":
        right.append(("r9att", r["id"], "round 9 attacks"))
for r in plain(E + "/prepass/heldout/runs/judgement-h2.tsv", ["id", "kind", "verdict", "note"]).values():
    if r["verdict"].startswith("RIGHT"):
        right.append(("ho", r["id"], "round 9 held-out"))
for line in open(E + "/assembler/eval/judgement-r10.tsv", encoding="utf-8"):
    c = line.rstrip("\n").split("\t")
    if c[0] != "set" and len(c) >= 5 and c[4] == "RIGHT":
        right.append((r10[c[0]][0], c[1], "round 10 set " + c[0]))


def reason(s, sid, cfg):
    r = R[(s, cfg)].get(sid) or {}
    d = r.get("diagnostic", "")
    if d.startswith("fix: "):
        return "FIX " + d[5:]
    if r.get("cons", "").startswith("cons-fail"):
        return r["cons"]
    if "discarded" in d and "fix " in d:
        m = re.search(r"fix ([0-9.]+ [^`]*)", d)
        return "FIX tree check " + (m.group(1) if m else "")
    return d[:220]


def main():
    out = []
    # key re-run check
    for s in ("dev", "ho"):
        same = sum(1 for i, k in OLD_KEY[s].items() if KEY[s].get(i, ("",))[0] == k[0])
        out.append("key %s: %d keyed intents re-run, %d identical to round 10's key (%d keys there)" % (s, len(KEY[s]), same, len(OLD_KEY[s])))
    # reproduction of round 10
    repro = {"ho": E + "/assembler/eval/h-ALLASM-al.tsv", "r9att": E + "/assembler/eval/r9att-ALLASM-al.tsv", "r10att": E + "/assembler/eval/r10att-ALLASM-al.tsv"}
    for s, p in repro.items():
        old = rows(p)
        diff = [i for i, r in old.items() if (r["outcome"], r["fingerprint"]) != (R[(s, "a")].get(i, {}).get("outcome"), R[(s, "a")].get(i, {}).get("fingerprint"))]
        out.append("reproduction %s (a) vs round 10 %s: %d rows, %d differ %s" % (s, os.path.basename(p), len(old), len(diff), diff[:12]))
    out.append("")
    for s in ("dev", "ho"):
        cols = ["ALL", "FREE", "SCHEMA", "a", "b", "FREE a", "FREE b", "SCHEMA a", "SCHEMA b"] + (["cond", "fact"] if s == "ho" else [])
        out.append("### key-tree hits, %s" % s)
        h0, tot = hits(s, "a")
        out.append("| config | " + " | ".join("%s (%d)" % (c, tot[c]) for c in cols) + " | accepted a/b | other tree |")
        out.append("|---" * (len(cols) + 3) + "|")
        for c in CFG:
            h, _ = hits(s, c)
            na = sum(1 for sid in TEXT[s] if kind_ab(sid) in ("a", "b") and acc(R[(s, c)].get(sid)))
            other = na - h["ALL"]
            out.append("| (%s) | " % c + " | ".join("%d%s" % (h[k], "" if c == "a" else " (%+d)" % (h[k] - h0[k])) for k in cols) + " | %d | %d |" % (na, other))
        out.append("")
    # accept counts per set
    out.append("### accepts per set")
    out.append("| set | rows | (a) | (b) | (c) |")
    out.append("|---|---|---|---|---|")
    for s in SETS:
        out.append("| %s | %d | " % (s, len(TEXT[s])) + " | ".join(str(sum(1 for r in R[(s, c)].values() if acc(r))) for c in CFG) + " |")
    out.append("")
    # judged
    jrows = []
    tally = {}
    for s, sid, v, src, ref, note in judged:
        st = status(s, sid, ref)
        cb = caught(s, sid)
        jrows.append([s, sid, v, src, TEXT[s].get(sid, {}).get("text", "?")] + st + [cb, note])
        key = st[2]
        tally[key] = tally.get(key, 0) + 1
    with open(os.path.join(HERE, "judged-wrong-amb.tsv"), "w", encoding="utf-8") as f:
        f.write("set\tid\tverdict\tjudged in\ttext\ta\tb\tc\tremoved by\tjudge's note\n")
        for r in jrows:
            f.write("\t".join(x.replace("\t", " ") for x in r) + "\n")
    out.append("### previously judged WRONG / AMBIGUOUS accepts: %d" % len(jrows))
    cnt = {}
    for r in jrows:
        k = (r[0], r[5], r[6], r[7])
        cnt[k] = cnt.get(k, 0) + 1
    out.append("| set | a | b | c | n |")
    out.append("|---|---|---|---|---|")
    for k in sorted(cnt):
        out.append("| %s | %s | %s | %s | %d |" % (k + (cnt[k],)))
    out.append("")
    # right lost
    lost = []
    for s, sid, src in right:
        a = R[(s, "a")].get(sid)
        if not acc(a):
            continue
        for c in ("b", "c"):
            r = R[(s, c)].get(sid)
            if not acc(r):
                lost.append([s, sid, src, c, TEXT[s].get(sid, {}).get("text", "?"), a["canonical"], reason(s, sid, c)])
            elif r["fingerprint"] != a["fingerprint"]:
                lost.append([s, sid, src, c + " (other tree)", TEXT[s].get(sid, {}).get("text", "?"), a["canonical"], r["canonical"]])
    # dev / ho key hits lost
    for s in ("dev", "ho"):
        for sid in TEXT[s]:
            if kind_ab(sid) not in ("a", "b"):
                continue
            k = KEY[s].get(intent(sid))
            a = R[(s, "a")].get(sid)
            if not (acc(a) and k and a["fingerprint"] == k[0]):
                continue
            for c in ("b", "c"):
                r = R[(s, c)].get(sid)
                if not acc(r):
                    lost.append([s, sid, "key-tree hit", c, TEXT[s][sid]["text"], a["canonical"], reason(s, sid, c)])
                elif r["fingerprint"] != a["fingerprint"]:
                    lost.append([s, sid, "key-tree hit", c + " (other tree)", TEXT[s][sid]["text"], a["canonical"], r["canonical"]])
    with open(os.path.join(HERE, "right-lost.tsv"), "w", encoding="utf-8") as f:
        f.write("set\tid\tjudged right in\tlost in\ttext\treading in (a)\treason / new reading\n")
        for r in lost:
            f.write("\t".join(x.replace("\t", " ") for x in r) + "\n")
    out.append("### right accepts lost: %d rows (right-lost.tsv)" % len(lost))
    by = {}
    for r in lost:
        by[(r[2].split(" set")[0] if r[2] != "key-tree hit" else "key-tree hit", r[3])] = by.get((r[2].split(" set")[0] if r[2] != "key-tree hit" else "key-tree hit", r[3]), 0) + 1
    for k in sorted(by):
        out.append("- %s, %s: %d" % (k[0], k[1], by[k]))
    out.append("")
    # newly accepted
    new = []
    exp = {}
    for s, p, col in (("r10att", E + "/assembler/attacks.tsv", "expect"), ("r9att", E + "/prepass/attacks.tsv", "expect")):
        with open(p, encoding="utf-8") as f:
            rd = csv.DictReader(f, delimiter="\t")
            for r in rd:
                exp[(s, r["id"])] = r.get("expect", "") + ": " + r.get("correct", "")
    for r in plain(E + "/runtime/adversarial/results.tsv", ["id", "outcome", "vars", "canonical", "verdict", "note"]).values():
        exp[("r8att", r["id"])] = r["verdict"] + ": " + r["note"]
    for s in SETS:
        for sid, t in TEXT[s].items():
            a = R[(s, "a")].get(sid)
            for c in ("b", "c"):
                r = R[(s, c)].get(sid)
                if not acc(r):
                    continue
                if acc(a) and a["fingerprint"] == r["fingerprint"]:
                    continue
                if c == "c" and acc(R[(s, "b")].get(sid)) and R[(s, "b")][sid]["fingerprint"] == r["fingerprint"] and not (acc(a) and a["fingerprint"] == r["fingerprint"]):
                    continue   # listed once, under b
                if s in ("dev", "ho"):
                    k = KEY[s].get(intent(sid))
                    e = ("key " + k[1] + " " + k[0] + (" (HIT)" if k[0] == r["fingerprint"] else "")) if k else "no key"
                    e = kind_ab(sid) + " | " + e
                else:
                    e = exp.get((s, sid), "-")
                new.append([s, sid, c, "accepted in (a) with another tree" if acc(a) else "rejected in (a)", t["text"], r["canonical"], r["tree"], r["layer"], e])
    with open(os.path.join(HERE, "newly-accepted.tsv"), "w", encoding="utf-8") as f:
        f.write("set\tid\tfirst in\tin (a)\ttext\tcanonical\ttree\tlayer\texpected / key\n")
        for r in new:
            f.write("\t".join(x.replace("\t", " ") for x in r) + "\n")
    out.append("### newly accepted (newly-accepted.tsv): %d" % len(new))
    by = {}
    for r in new:
        by[(r[0], r[2], r[3])] = by.get((r[0], r[2], r[3]), 0) + 1
    for k in sorted(by):
        out.append("- %s, first in (%s), %s: %d" % (k + (by[k],)))
    open(os.path.join(HERE, "score.md"), "w").write("\n".join(out) + "\n")
    print("\n".join(out))


if __name__ == "__main__":
    main()
