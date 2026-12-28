#!/usr/bin/env python3
"""Time, CPU and peak memory of Lintel and detekt 1.23.4 on public code; writes results.json.

    checks/bench/run.py [cli] [gradle] [--runs N]

Needs `./build.sh`, a JDK 17+ and, for `gradle`, `./gradlew :lintel-kt-gradle-plugin:jar`. Downloads into work/bench.
One process at a time, the tools take turns: background load hits both alike.
"""
import collections, hashlib, json, os, platform, re, shutil, statistics, subprocess, sys, time, urllib.request
import xml.etree.ElementTree as ET
from pathlib import Path
from xml.sax.saxutils import escape

HERE = Path(__file__).resolve().parent
ROOT = HERE.parent.parent
WORK = ROOT / "work/bench"
RESULTS = HERE / "results.json"
RULES = HERE / "rules.yml"
JAR = WORK / "detekt-cli-1.23.4-all.jar"
JAR_URL = "https://github.com/detekt/detekt/releases/download/v1.23.4/detekt-cli-1.23.4-all.jar"
JAR_SHA256 = "2b1e88d297bb433e093197814557646bac1fa0bf6e4206630941889d925e00e0"
LINTEL = next(ROOT.glob(f"out/native/{'macos' if sys.platform == 'darwin' else 'linux'}-*/lintel"))
TESTS = re.compile(r"(^|/)(testData|test-data|tests?|tests-gen|[a-z-]*testing[a-z-]*)/", re.I)
CORPORA = {  # name: repository, tag, commit, paths left out
    "detekt": ("https://github.com/detekt/detekt", "v1.23.4", "fe4b3d55b9e5034377972636274a2d018c2c9530", None),
    "ktor": ("https://github.com/ktorio/ktor", "3.0.0", "6d55f8b4aa8ac2916056b2a7a83452c0f0f7f5bd", None),
    "kotlin": ("https://github.com/JetBrains/kotlin", "v2.1.0", "5dd9cea66ee526f0251c9b1d2543229202622f6b", TESTS),
}


def sh(*cmd, **kw):
    return subprocess.run([str(c) for c in cmd], check=True, capture_output=True, text=True, **kw).stdout


def corpus(name):
    """The corpus' Kotlin files alone, so that both tools read the same ones."""
    url, _, commit, skip = CORPORA[name]
    target = WORK / "src" / name
    if not target.exists():
        clone = WORK / "git" / name
        if not clone.exists():
            sh("git", "init", "-q", clone)
            sh("git", "-C", clone, "fetch", "-q", "--depth", "1", url, commit)
            sh("git", "-C", clone, "checkout", "-q", "FETCH_HEAD")
        part = target.with_suffix(".part")
        for f in sh("git", "-C", clone, "ls-files", "-z", "*.kt").split("\0"):
            if f and not (skip and skip.search(f)):
                (part / f).parent.mkdir(parents=True, exist_ok=True)
                shutil.copyfile(clone / f, part / f)
        part.rename(target)
    return target


def detekt_jar():
    """Downloads detekt's CLI once; a file with another digest never runs."""
    part = JAR
    if not JAR.exists():
        part = JAR.with_suffix(".part")
        urllib.request.urlretrieve(JAR_URL, part)
    digest = hashlib.sha256(part.read_bytes()).hexdigest()
    if digest != JAR_SHA256:
        part.unlink()
        sys.exit(f"{JAR_URL}: sha256 is {digest}, expected {JAR_SHA256}")
    part.rename(JAR)


def measured(cmd, log):
    """Wall seconds, CPU seconds, peak resident MB. Findings make both tools exit with 1 or 2."""
    with open(log, "wb") as out:
        start = time.perf_counter()
        p = subprocess.Popen([str(c) for c in cmd], stdout=out, stderr=subprocess.STDOUT)
        _, status, use = os.wait4(p.pid, 0)
        wall = time.perf_counter() - start
    p.returncode = os.waitstatus_to_exitcode(status)
    unit = 1 if sys.platform == "darwin" else 1024
    return {"wall": wall, "cpu": use.ru_utime + use.ru_stime, "rss": use.ru_maxrss * unit / 1e6}


def summary(runs):
    return {k: {"median": round(statistics.median(r[k] for r in runs), 3), "min": round(min(r[k] for r in runs), 3),
                "max": round(max(r[k] for r in runs), 3)} for k in runs[0]}


def findings(report):
    keys = ("source", "line", "column", "severity", "message")
    return collections.Counter((f.get("name"), *map(e.get, keys)) for f in ET.parse(report).getroot() for e in f)


def cli(runs):
    detekt_jar()
    out = {}
    for name in CORPORA:
        src = corpus(name)
        reports = {t: WORK / f"{name}-{t}.xml" for t in ("lintel", "detekt", "detekt-default")}
        detekt = ["java", "-jar", JAR, "--parallel", "--base-path", src, "-i", src]
        commands = {
            "lintel": [LINTEL, "--no-defaults", "--config", RULES, "--base-path", src, "--report", f"xml:{reports['lintel']}", src],
            "detekt": [*detekt, "--config", RULES, "-r", f"xml:{reports['detekt']}"],
            "detekt-default": [*detekt, "-r", f"xml:{reports['detekt-default']}"],
        }
        for r in reports.values():
            r.unlink(missing_ok=True)
        got = {t: [] for t in commands}
        for _ in range(runs):
            for tool, cmd in commands.items():
                got[tool].append(measured(cmd, WORK / f"{name}-{tool}.log"))
        a, b = findings(reports["detekt"]), findings(reports["lintel"])
        texts = [f.read_bytes() for f in src.rglob("*.kt")]
        out[name] = {
            "tag": CORPORA[name][1], "commit": CORPORA[name][2], "files": len(texts), "lines": sum(t.count(b"\n") for t in texts),
            "findings": {"detekt": a.total(), "lintel": b.total(), "same": (a & b).total()},
            **{t: summary(r) for t, r in got.items()},
        }
        print(name, json.dumps(out[name], indent=1), flush=True)
    return out


def gradle(runs):
    """The two tasks on ktor in one build, with a baseline, so both pass."""
    src, build = corpus("ktor"), WORK / "gradle"
    build.mkdir(exist_ok=True)
    jar = next((ROOT / "plugin/build/libs").glob("lintel-kt-gradle-plugin-*.jar"))
    (build / "settings.gradle.kts").write_text('rootProject.name = "bench"\n')
    # Own JVM arguments give the benchmark a daemon of its own; it leaves after a minute.
    (build / "gradle.properties").write_text("org.gradle.jvmargs=-Xmx4g -Dlintel.bench=1\norg.gradle.daemon.idletimeout=60000\n")
    (build / "build.gradle.kts").write_text(f'''
buildscript {{ dependencies {{ classpath(files("{jar}")) }} }}
plugins {{ id("io.gitlab.arturbosch.detekt") version "1.23.4" }}
apply(plugin = "io.github.ilshat-galimov.lintel-kt")
repositories {{ mavenCentral() }}
detekt {{
    source.setFrom("{src}"); config.setFrom("{RULES}"); baseline = file("baseline.xml")
    parallel = true; basePath = "{src}"
}}
''')
    gradlew = [ROOT / "gradlew", "-p", build, "-q"]
    if not (build / "baseline.xml").exists():
        sh(*gradlew, "detektBaseline")
        # Lintel's ids differ from detekt's for long KDoc lines; with both tools' ids in the file both tasks pass.
        ids = subprocess.run([str(LINTEL), "--no-defaults", "--config", str(RULES), "--print-ids", str(src)], capture_output=True, text=True).stdout
        text = (build / "baseline.xml").read_text()
        extra = "".join(f"    <ID>{escape(i)}</ID>\n" for i in sorted(set(ids.splitlines())))
        (build / "baseline.xml").write_text(text.replace("  </CurrentIssues>", extra + "  </CurrentIssues>"))
    tasks = {"lintel": ["lintel", "--rerun"], "detekt": ["detekt", "--rerun"], "nothing": ["help"]}

    def rounds(n, *flags):
        got = {t: [] for t in tasks}
        for _ in range(n):
            for t, args in tasks.items():
                start = time.perf_counter()
                sh(*gradlew, *flags, *args)
                got[t].append({"wall": time.perf_counter() - start})
        return got

    rounds(5)  # warms the daemon's JIT
    out = {"warm": {t: summary(r) for t, r in rounds(runs).items()}}
    out["cold"] = {t: summary(r) for t, r in rounds(runs, "--no-daemon").items()}
    print(json.dumps(out, indent=1))
    return out


def main():
    args = sys.argv[1:]
    runs = int(args[args.index("--runs") + 1]) if "--runs" in args else 5
    WORK.mkdir(parents=True, exist_ok=True)
    results = json.loads(RESULTS.read_text()) if RESULTS.exists() else {}
    cpu = sh("sysctl", "-n", "machdep.cpu.brand_string").strip() if sys.platform == "darwin" else platform.processor()
    java = subprocess.run(["java", "-version"], capture_output=True, text=True).stderr.splitlines()[0]
    results["machine"] = {"cpu": cpu, "cores": os.cpu_count(), "os": f"{platform.system()} {platform.release()}", "java": java}
    load = [round(os.getloadavg()[0], 1)]
    for name, part in (("cli", cli), ("gradle", gradle)):
        if name in args or not {"cli", "gradle"} & set(args):
            results[name] = part(runs)
            results["machine"]["load"] = load + [round(os.getloadavg()[0], 1)]
            results["runs"] = runs
            RESULTS.write_text(json.dumps(results, indent=1) + "\n")


main()
