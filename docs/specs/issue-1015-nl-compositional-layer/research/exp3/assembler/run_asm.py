#!/usr/bin/env python3
"""Round 10 assembler runner (casehubio/platform#1015). Throwaway. Adapted from exp3/prepass/run_prepass.py.

Usage:
  run_asm.py <sentences.tsv> <out.tsv> <stages> [--aliases f1,f2] [--variations f1,f2]
             [--workers N] [--cap MS] [--no-build]

  stages     ASM                  the assembler alone (candidates checked by L0 with FP + CTX)
             ALL,ASM              round 9's stages first, ASM only for statements they reject
             ALL | FP,CTX | ...   round 9 only (as run_prepass.py)
  sentences  id <TAB> model <TAB> text [<TAB> kind]
  out        round 9's columns plus 'classes' (each word / phrase with its class M, L, C, G, U;
             several meanings joined by |) and 'unknown' (the UNKNOWN words of a rejected statement)

Runs the compiled test class experiment1015i.Experiment1015iMain directly in several JVMs (no Maven per chunk).
A statement over the cap (default 10 s per part) gets a REJECT row with diagnostic TIMEOUT and its JVM exits,
after which the next JVM continues with the remaining statements; a JVM that dies without writing the row of
its statement gets a REJECT CRASH row. Output rows are in input order. Compiles the test sources once with
Maven (offline, slot-local repository) unless --no-build.
"""
import os, subprocess, sys, threading, time

SLOT = "/Users/mdproctor/claude/casehub/slots/232"
PLATFORM = SLOT + "/platform"
MODULE = PLATFORM + "/template-registry-nlp-svo"
MAIN = "io.casehub.template.registry.nlp.svo.experiment1015i.Experiment1015iMain"
HERE = os.path.dirname(os.path.abspath(__file__))
WORK = os.path.join(HERE, "runs", ".work")
HEADER = "id\toutcome\tlayer\tvariations\tcanonical\tfingerprint\treadings\tdiagnostic\tms\tkind\ttree\tstages\tclasses\tunknown"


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


def worker(k, rows, stages, variations, aliases, cap, cp, log):
    out = os.path.join(WORK, "part-%d.tsv" % k)
    if os.path.exists(out):
        os.remove(out)
    open(out, "w").close()
    pending = list(rows)
    while pending:
        src = os.path.join(WORK, "in-%d.tsv" % k)
        open(src, "w", encoding="utf-8").write("\n".join(pending) + "\n")
        before = len(done_ids(out))
        cmd = ["java", "-Xss8m", "-Xmx3g", "-classpath", cp, MAIN, src, out, stages, variations or "-", aliases or "-", str(cap), "true"]
        hard = max(120, (cap / 1000.0) * len(pending) * 4 + 60)
        cwd = os.path.join(WORK, "jvm-%d" % k)   # round 8 writes derived model files to a relative path: one directory per JVM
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
                f.write("\t".join([row[0], "REJECT", "-", "-", "-", "-", "0", "CRASH (jvm exit %s)" % code, "0", kind, "-", "-", "-", "-"]) + "\n")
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
    lock = threading.Lock()

    def log(s):
        with lock:
            print(s, flush=True)

    parts = [rows[i::workers] for i in range(workers)]
    t0 = time.time()
    ts = [threading.Thread(target=worker, args=(k, parts[k], stages, variations, aliases, cap, cp, log)) for k in range(workers)]
    for t in ts:
        t.start()
    for t in ts:
        t.join()
    by = {}
    for k in range(workers):
        for line in open(os.path.join(WORK, "part-%d.tsv" % k), encoding="utf-8").read().splitlines():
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
