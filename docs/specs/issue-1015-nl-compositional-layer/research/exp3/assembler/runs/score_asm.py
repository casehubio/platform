#!/usr/bin/env python3
"""Score round 10 runs against the intent key (casehubio/platform#1015). Throwaway; adapted from prepass/score_prepass.py.

Usage: score_asm.py <run.tsv> [--list prefix] [--unknown N] [--base other-run.tsv]

Key: the intent key run through this harness with FP + CTX (runs/key-FP-CTX.tsv); key items it rejects take their
fingerprint from the all-stage run (runs/key-ALL.tsv), as round 9 did. A statement W?-<item>-a/b is a hit when it is
accepted with its item's key fingerprint.
--list writes <prefix>-other.tsv (a/b accepted with another tree, for judging), <prefix>-nwrong.tsv (near-misses accepted
with the intent's tree; must be empty).
--unknown N prints the N most frequent UNKNOWN words / phrases over rejected statements (one count per statement).
--base: statements the base run accepts whose result differs in this run (written to <prefix>-changed.tsv), and the
statements this run accepts that the base run rejects (<prefix>-added.tsv).
"""
import collections, os, sys

HERE = os.path.dirname(os.path.abspath(__file__))
RT = os.path.join(HERE, "..", "..", "runtime")


def load(path):
    rows = {}
    for line in open(path, encoding="utf-8").read().splitlines()[1:]:
        p = line.split("\t")
        if len(p) >= 11:
            while len(p) < 14:
                p.append("-")
            rows[p[0]] = p
    return rows


def main():
    a = sys.argv[1:]
    run = a[0]
    lst = a[a.index("--list") + 1] if "--list" in a else None
    nunk = int(a[a.index("--unknown") + 1]) if "--unknown" in a else 0
    base = a[a.index("--base") + 1] if "--base" in a else None
    key, keytree, keycanon = {}, {}, {}
    for kf in (os.path.join(HERE, "key-FP-CTX.tsv"), os.path.join(HERE, "key-ALL.tsv")):
        for sid, p in load(kf).items():
            if sid in key or p[1] != "ACCEPT":
                continue
            key[sid], keytree[sid], keycanon[sid] = p[5], p[10], p[4]
    text = {}
    for line in open(os.path.join(RT, "runs", "all-sentences.tsv"), encoding="utf-8"):
        p = line.rstrip("\n").split("\t")
        text[p[0]] = p[2]
    rows = load(run)
    by = collections.defaultdict(collections.Counter)
    other, nwrong = [], []
    unk = collections.Counter()
    for sid, p in rows.items():
        w, iid, v = sid.split("-")
        cond = "FREE" if w in ("W1", "W2", "W3") else "SCHEMA"
        k = key.get(iid)
        acc = p[1] == "ACCEPT"
        if not acc and p[13] not in ("-", ""):
            for u in set(p[13].split(",")):
                unk[u] += 1
        timeout = "TIMEOUT" in p[7] or p[7].startswith("CRASH")
        if v == "n":
            cls = "n-rejected" if not acc else ("n-WRONG" if k and p[5] == k else "n-accepted-other")
            if cls == "n-WRONG":
                nwrong.append((sid, text.get(sid, ""), p[4], p[10], keytree.get(iid, "")))
            for dim in ("ALL", cond, w):
                by[("n", dim)][cls] += 1
            continue
        if not acc:
            cls = "timeout" if timeout else ("ambiguous" if p[6] not in ("0", "1") else "rejected")
        elif k is None:
            cls = "accepted-nokey"
        elif p[5] == k:
            cls = "hit"
        else:
            cls = "accepted-other"
        if cls in ("accepted-other", "accepted-nokey"):
            other.append((sid, text.get(sid, ""), p[4], p[10], keycanon.get(iid, "- (no key)"), keytree.get(iid, "-"), p[11]))
        for dim in ("ALL", cond, "phrasing-" + v, cond + "/" + v, w):
            by[("ab", dim)][cls] += 1
    print("run", os.path.basename(run), " key items:", len(key))
    for dim in ["ALL", "FREE", "SCHEMA", "phrasing-a", "phrasing-b", "FREE/a", "FREE/b", "SCHEMA/a", "SCHEMA/b", "W1", "W2", "W3", "W4", "W5", "W6"]:
        c = by[("ab", dim)]
        n = sum(c.values())
        if n:
            print("  %-11s n=%4d hit=%4d (%5.1f%%)  other=%3d nokey=%2d rejected=%3d ambiguous=%3d timeout=%2d" % (
                dim, n, c["hit"], 100.0 * c["hit"] / n, c["accepted-other"], c["accepted-nokey"], c["rejected"], c["ambiguous"], c["timeout"]))
    for dim in ("ALL", "FREE", "SCHEMA"):
        c = by[("n", dim)]
        print("  near-miss %-6s n=%3d rejected=%3d accepted-other=%3d accepted-with-the-intent-tree=%d" % (dim, sum(c.values()), c["n-rejected"], c["n-accepted-other"], c["n-WRONG"]))
    if nunk:
        print("  most frequent UNKNOWN words / phrases over rejected statements (statements):")
        for u, c in unk.most_common(nunk):
            print("    %4d  %s" % (c, u))
    if lst:
        hdr = "id\ttext\tcanonical reading\ttree\tkey canonical\tkey tree\tstages\n"
        open(lst + "-other.tsv", "w").write(hdr + "".join("\t".join(x) + "\n" for x in sorted(other)))
        open(lst + "-nwrong.tsv", "w").write("id\ttext\tcanonical reading\ttree\tkey tree\n" + "".join("\t".join(x) + "\n" for x in sorted(nwrong)))
        print("  written %s-other.tsv (%d), %s-nwrong.tsv (%d)" % (lst, len(other), lst, len(nwrong)))
    if base:
        b = load(base)
        changed, added = [], []
        for sid, p in b.items():
            q = rows.get(sid)
            if q is None:
                continue
            if p[1] == "ACCEPT" and (q[1] != "ACCEPT" or q[5] != p[5]):
                changed.append((sid, text.get(sid, ""), p[1] + " " + p[5], q[1] + " " + q[5], q[7][:300]))
            if p[1] != "ACCEPT" and q[1] == "ACCEPT":
                w, iid, v = sid.split("-")
                k = key.get(iid)
                verdict = "n-WRONG" if v == "n" and k == q[5] else ("near-miss" if v == "n" else ("hit" if q[5] == k else "other"))
                added.append((sid, verdict, text.get(sid, ""), q[4], keycanon.get(iid, "-")))
        print("  base %s: accepted there, different here: %d; accepted here, rejected there: %d (%s)" % (
            os.path.basename(base), len(changed), len(added), dict(collections.Counter(x[1] for x in added))))
        if lst:
            open(lst + "-changed.tsv", "w").write("id\ttext\tbase\tthis run\tdiagnostic\n" + "".join("\t".join(x) + "\n" for x in sorted(changed)))
            open(lst + "-added.tsv", "w").write("id\tverdict\ttext\tcanonical reading\tkey canonical\n" + "".join("\t".join(x) + "\n" for x in sorted(added)))


if __name__ == "__main__":
    main()
