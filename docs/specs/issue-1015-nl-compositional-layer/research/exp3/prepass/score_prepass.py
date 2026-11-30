#!/usr/bin/env python3
"""Score round 9 pre-pass runs against the intent key (casehubio/platform#1015). Throwaway.

Usage: score_prepass.py <run.tsv> [--key key.tsv[,extra-key.tsv]] [--r8 run1] [--list prefix]

Key: fingerprints of the intent key items run with the same FP setting as the run (default: runs/key-FP.tsv, plus
runs/key-ALL.tsv for key items the FP-only key rejects). A statement W?-<item>-a/b is a hit when it is accepted with its
item's key fingerprint. --list writes <prefix>-other.tsv (a/b accepted with another tree), <prefix>-nwrong.tsv
(near-misses accepted with the a-intent's tree), <prefix>-lost.tsv (statements round 8 run 1 accepted that this run
rejects or accepts with another tree).
"""
import collections, glob, os, sys

HERE = os.path.dirname(os.path.abspath(__file__))
RT = os.path.join(HERE, "..", "runtime")


def load(path):
    rows = {}
    for line in open(path, encoding="utf-8").read().splitlines()[1:]:
        p = line.split("\t")
        if len(p) >= 11:
            rows[p[0]] = p
    return rows


def main():
    a = sys.argv[1:]
    run = a[0]
    keyfiles = [os.path.join(HERE, "runs", "key-FP.tsv"), os.path.join(HERE, "runs", "key-ALL.tsv")]
    if "--key" in a:
        keyfiles = a[a.index("--key") + 1].split(",")
    lst = a[a.index("--list") + 1] if "--list" in a else None
    r8 = a[a.index("--r8") + 1] if "--r8" in a else "run1"
    key, keytree, keysrc, keycanon = {}, {}, {}, {}
    for kf in keyfiles:
        for sid, p in load(kf).items():
            if sid in key or p[1] != "ACCEPT":
                continue
            key[sid], keytree[sid], keysrc[sid] = p[5], p[10], os.path.basename(kf)
            keycanon[sid] = p[4]
    text = {}
    for line in open(os.path.join(RT, "runs", "all-sentences.tsv"), encoding="utf-8"):
        p = line.rstrip("\n").split("\t")
        text[p[0]] = p[2]
    rows = load(run)
    by = collections.defaultdict(collections.Counter)
    other, nwrong = [], []
    for sid, p in rows.items():
        w, iid, v = sid.split("-")
        cond = "FREE" if w in ("W1", "W2", "W3") else "SCHEMA"
        k = key.get(iid)
        acc = p[1] == "ACCEPT"
        timeout = p[7].startswith("TIMEOUT") or p[7].startswith("CRASH")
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
            other.append((sid, text.get(sid, ""), p[4], p[10], keycanon.get(iid, "- (no key: the key item itself is rejected)"), keytree.get(iid, "-"), p[11] if len(p) > 11 else ""))
        for dim in ("ALL", cond, "phrasing-" + v, cond + "/" + v, w):
            by[("ab", dim)][cls] += 1
    print("run", os.path.basename(run), " key items:", len(key), "(" + ", ".join("%s %d" % (f, list(keysrc.values()).count(f)) for f in sorted(set(keysrc.values()))) + ")")
    order = ["ALL", "FREE", "SCHEMA", "phrasing-a", "phrasing-b", "FREE/a", "FREE/b", "SCHEMA/a", "SCHEMA/b", "W1", "W2", "W3", "W4", "W5", "W6"]
    for dim in order:
        c = by[("ab", dim)]
        n = sum(c.values())
        if not n:
            continue
        print("  %-11s n=%4d hit=%4d (%5.1f%%)  other=%3d nokey=%2d rejected=%3d ambiguous=%3d timeout=%2d" % (
            dim, n, c["hit"], 100.0 * c["hit"] / n, c["accepted-other"], c["accepted-nokey"], c["rejected"], c["ambiguous"], c["timeout"]))
    for dim in ("ALL", "FREE", "SCHEMA"):
        c = by[("n", dim)]
        print("  near-miss %-6s n=%3d rejected=%3d accepted-other=%3d accepted-with-a-intent-tree=%d" % (dim, sum(c.values()), c["n-rejected"], c["n-accepted-other"], c["n-WRONG"]))
    # round 8 accepts that are now rejected or changed (hit status judged against the round 8 key for round 8, the round 9 key now)
    r8key = {}
    for sid, p in load(os.path.join(RT, "smoke", "intents-key-run.tsv")).items():
        r8key[sid] = p[5] if p[1] == "ACCEPT" else None
    lost = []
    kinds = collections.Counter()
    for f in sorted(glob.glob(os.path.join(RT, "runs", r8 + "-W*.tsv"))):
        for sid, p in load(f).items():
            if p[1] != "ACCEPT" or sid not in rows:
                continue
            q = rows[sid]
            w, iid, v = sid.split("-")
            via = " (round 8: through seed/learned variation %s)" % p[3] if p[2] == "L2" else " (round 8 layer %s)" % p[2]
            old_hit = r8key.get(iid) is not None and p[5] == r8key.get(iid)
            new_hit = q[1] == "ACCEPT" and key.get(iid) is not None and q[5] == key.get(iid)
            if q[1] != "ACCEPT":
                kind = "now REJECTED" + via
            elif v == "n":
                continue
            elif old_hit and not new_hit:
                kind = "CHANGED: was key tree, now another tree" + via
            elif not old_hit and new_hit:
                kind = "changed: was another tree, now key tree" + via
            elif not old_hit and not new_hit:
                kind = "accepted with another tree both times" + via
            else:
                continue
            kinds[kind.split(" (")[0]] += 1
            lost.append((sid, kind, text.get(sid, ""), p[10], q[10] if q[1] == "ACCEPT" else "-", q[7][:600]))
    print("  round 8 %s accepts now rejected or changed: %d %s" % (r8, len(lost), dict(kinds)))
    if lst:
        hdr = "id\ttext\tcanonical reading\ttree\tkey canonical\tkey tree\tstages\n"
        open(lst + "-other.tsv", "w").write(hdr + "".join("\t".join(x) + "\n" for x in sorted(other)))
        open(lst + "-nwrong.tsv", "w").write("id\ttext\tcanonical reading\ttree\tkey tree\n" + "".join("\t".join(x) + "\n" for x in sorted(nwrong)))
        open(lst + "-lost.tsv", "w").write("id\tchange\ttext\tround 8 tree\tnew tree\tnew diagnostic\n" + "".join("\t".join(x) + "\n" for x in sorted(lost)))
        print("  written", lst + "-other.tsv (%d)," % len(other), lst + "-nwrong.tsv (%d)," % len(nwrong), lst + "-lost.tsv (%d)" % len(lost))


if __name__ == "__main__":
    main()
