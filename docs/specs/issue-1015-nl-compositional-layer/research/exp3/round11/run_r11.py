#!/usr/bin/env python3
"""Round 11 runner (casehubio/platform#1015): round 10 (round 9 stages + ASM) with the CONS and FIX stages. Throwaway.
Adapted from exp3/assembler/run_asm.py.

Usage:
  run_r11.py <sentences.tsv> <out.tsv> <stages> [--aliases f1,f2] [--variations f1,f2]
             [--workers N] [--cap MS] [--no-build]

  stages     ALL,ASM              round 10 as is (round 9 stages first, ASM for what they reject)
             ALL,ASM,CONS         + the conservation check on every reading of every layer
             ALL,ASM,CONS,FIX     + the FIX rules (safety-rules.md sections 2-4)
             any round 9 list (FP,CTX,SPLIT,EQ,REF,CLAUSE,L1FIX or ALL), ASM, CONS, FIX
  sentences  id <TAB> model <TAB> text [<TAB> kind]
  out        round 10's columns plus
               cons  CONS on: `pass` (with the readings it discarded, if any) or `cons-fail: <missing / surplus items>`;
                     CONS off: what CONS would say of the accepted reading (`would pass` / `would fail: ...`)
               fix   FIX on: `rejected: <rule>` (statement checks), `pass`, or `discarded: <rule>` (tree checks);
                     FIX off: what FIX would say of the accepted reading

Runs the compiled test class experiment1015j.Experiment1015jMain directly in several JVMs (no Maven per chunk).
A statement over the cap (default 10 s per part) gets a REJECT row with diagnostic TIMEOUT and its JVM exits,
after which the next JVM continues with the remaining statements; a JVM that dies without writing the row of
its statement gets a REJECT CRASH row. Output rows are in input order. Compiles the test sources once with
Maven (offline, slot-local repository) unless --no-build.
"""
import os, subprocess, sys, threading, time

SLOT = "/Users/mdproctor/claude/casehub/slots/232"
PLATFORM = SLOT + "/platform"
MODULE = PLATFORM + "/template-registry-nlp-svo"
MAIN = "io.casehub.template.registry.nlp.svo.experiment1015j.Experiment1015jMain"
HERE = os.path.dirname(os.path.abspath(__file__))
WORK = os.path.join(HERE, "dev-runs", ".work")
HEADER = "id\toutcome\tlayer\tvariations\tcanonical\tfingerprint\treadings\tdiagnostic\tms\tkind\ttree\tstages\tclasses\tunknown\tcons\tfix"


def build():
    mvn = [SLOT + "/mvn", "--batch-mode", "-q", "-o", "-f", PLATFORM + "/pom.xml", "-pl", "template-registry-nlp-svo", "-am", "test-compile"]
    r = subprocess.run(mvn, capture_output=True, text=True)
    if r.returncode != 0:
        sys.exit("test-compile failed:\n" + r.stdout[-3000:] + r.stderr[-3000:])
    cpf = os.path.join(WORK, "classpath.txt")
    r = subprocess.run([SLOT + "/mvn", "--batch-mode", "-q", "-o", "-f", MODULE + "/pom.xml", "dependency:build-classpath", "-Dmdep.outputFile=" + cpf],
                       capture_output=True, text=True)
    if r.returncode != 0:
        sys.exit("build-classpath failed:\n" + r.stdout[-3000:] + r.stderr[-3000:])


def classpath():
    cpf = os.path.join(WORK, "classpath.txt")
    if not os.path.exists(cpf):
        build()
    deps = open(cpf).read().strip()
    own = [MODULE + "/target/test-classes", MODULE + "/target/classes", PLATFORM + "/template-registry-api/target/classes",
           PLATFORM + "/yaml-core/target/classes", PLATFORM + "/yaml-plugin-api/target/classes"]
    return ":".join(own) + ":" + deps


def read_rows(path):
    rows = []
    for line in open(path, encoding="utf-8"):
        line = line.rstrip("\n")
        if not line.strip() or line.startswith("#"):
            continue
        if line.split("\t")[0].strip().lower() == "id":
            continue
        rows.append(line)
    return rows


def done_ids(path):
    if not os.path.exists(path):
        return []
    return [l.split("\t")[0] for l in open(path, encoding="utf-8").read().splitlines() if l and not l.startswith("id\t")]


def worker(k, tag, rows, stages, variations, aliases, cap, cp, log):
    out = os.path.join(WORK, "%s-part-%d.tsv" % (tag, k))
    if os.path.exists(out):
        os.remove(out)
    open(out, "w").close()
    pending = list(rows)
    while pending:
        src = os.path.join(WORK, "%s-in-%d.tsv" % (tag, k))
        open(src, "w", encoding="utf-8").write("\n".join(pending) + "\n")
        before = len(done_ids(out))
        cmd = ["java", "-Xss8m", "-Xmx3g", "-classpath", cp, MAIN, src, out, stages, variations or "-", aliases or "-", str(cap), "true"]
        hard = max(120, (cap / 1000.0) * len(pending) * 4 + 60)
        cwd = os.path.join(WORK, "jvm-%s-%d" % (tag, k))   # round 8 writes derived model files to a relative path: one directory per JVM
        os.makedirs(cwd, exist_ok=True)
        try:
            r = subprocess.run(cmd, cwd=cwd, capture_output=True, text=True, timeout=hard)
            code = r.returncode
        except subprocess.TimeoutExpired:
            code = -9
        got = done_ids(out)
        pending = pending[len(got) - before:]
        if code == 0 and not pending:
            break
        if code == 3:
            log("worker %d: timeout row written (%s), restarting on %d remaining" % (k, got[-1] if got else "?", len(pending)))
            continue
        if pending:
            row = pending.pop(0).split("\t")
            kind = row[3] if len(row) > 3 else ""
            with open(out, "a", encoding="utf-8") as f:
                f.write("\t".join([row[0], "REJECT", "-", "-", "-", "-", "0", "CRASH (jvm exit %s)" % code, "0", kind, "-", "-", "-", "-", "-", "-"]) + "\n")
            log("worker %d: jvm exit %s on %s, recorded CRASH, %d remaining" % (k, code, row[0], len(pending)))


def main():
    args = list(sys.argv[1:])
    opts = {"--workers": "6", "--cap": "10000", "--aliases": "", "--variations": ""}
    nobuild = "--no-build" in args
    args = [a for a in args if a != "--no-build"]
    for o in list(opts):
        if o in args:
            i = args.index(o)
            opts[o] = args[i + 1]
            del args[i:i + 2]
    if len(args) < 3:
        sys.exit(__doc__)
    sentences, out, stages = os.path.abspath(args[0]), os.path.abspath(args[1]), args[2]
    absl = lambda s: ",".join(os.path.abspath(v) for v in s.split(",") if v)
    variations, aliases = absl(opts["--variations"]), absl(opts["--aliases"])
    os.makedirs(WORK, exist_ok=True)
    if not nobuild:
        build()
    cp = classpath()
    rows = read_rows(sentences)
    workers = max(1, min(int(opts["--workers"]), len(rows)))
    cap = int(opts["--cap"])
    tag = os.path.basename(out).replace(".tsv", "")
    lock = threading.Lock()

    def log(s):
        with lock:
            print(s, flush=True)

    parts = [rows[i::workers] for i in range(workers)]
    t0 = time.time()
    ts = [threading.Thread(target=worker, args=(k, tag, parts[k], stages, variations, aliases, cap, cp, log)) for k in range(workers)]
    for t in ts:
        t.start()
    for t in ts:
        t.join()
    by = {}
    for k in range(workers):
        for line in open(os.path.join(WORK, "%s-part-%d.tsv" % (tag, k)), encoding="utf-8").read().splitlines():
            if line and not line.startswith("id\t"):
                by[line.split("\t")[0]] = line
    lines = [HEADER]
    missing = 0
    for r in rows:
        sid = r.split("\t")[0]
        if sid in by:
            lines.append(by[sid])
        else:
            missing += 1
    os.makedirs(os.path.dirname(out), exist_ok=True)
    open(out, "w", encoding="utf-8").write("\n".join(lines) + "\n")
    acc = sum(1 for l in lines[1:] if l.split("\t")[1] == "ACCEPT")
    tmo = sum(1 for l in lines[1:] if "TIMEOUT" in l.split("\t")[7])
    crash = sum(1 for l in lines[1:] if l.split("\t")[7].startswith("CRASH"))
    summary = "%d sentences, stages %s, aliases %s, variations %s: ACCEPT %d, REJECT %d (TIMEOUT %d, CRASH %d), missing %d, %.0f s wall\n" % (
        len(rows), stages, aliases or "-", variations or "-", acc, len(lines) - 1 - acc, tmo, crash, missing, time.time() - t0)
    open(out + ".summary.txt", "w").write(summary)
    print(summary, end="")


if __name__ == "__main__":
    main()
