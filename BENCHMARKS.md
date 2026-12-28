# Benchmarks

Lintel against detekt 1.23.4 on public code, measured on 28 December 2026 on an Apple M1 Max (10 cores,
32 GB, macOS 27.0.1) with OpenJDK 21.0.8. Every number is the median of five runs, with the minimum and maximum in brackets.

## Command line

| Project | Tool | Wall, s | CPU, s | Peak memory, MB |
|---|---|---|---|---|
| detekt | Lintel | 0.14 (0.13–0.16) | 0.73 (0.72–0.76) | 26 (26–27) |
| detekt | detekt, same 83 rules | 4.07 (3.65–4.24) | 22.78 (22.17–22.96) | 1275 (1119–1361) |
| detekt | detekt, default config | 3.78 (3.62–4.77) | 24.39 (22.50–24.79) | 1327 (1183–1354) |
| ktor | Lintel | 0.29 (0.26–0.33) | 1.51 (1.48–1.56) | 34 (33–34) |
| ktor | detekt, same 83 rules | 5.33 (5.19–5.55) | 34.70 (33.47–35.17) | 1835 (1714–1908) |
| ktor | detekt, default config | 5.59 (5.34–5.67) | 34.85 (32.88–35.39) | 2051 (1875–2079) |
| kotlin | Lintel | 4.39 (3.81–4.57) | 15.80 (15.38–17.06) | 195 (193–197) |
| kotlin | detekt, same 83 rules | 31.57 (29.83–43.87) | 202.91 (190.30–222.60) | 4843 (4330–5298) |
| kotlin | detekt, default config | 33.94 (31.34–43.04) | 209.22 (200.41–236.09) | 4918 (4709–5110) |

| Project | detekt is slower | uses more CPU | uses more memory |
|---|---|---|---|
| detekt | 28.3x | 31.3x | 48.6x |
| ktor | 18.2x | 23.0x | 54.0x |
| kotlin | 7.2x | 12.8x | 24.9x |

Lintel's lead shrinks as the project grows.

The JVM sizes its heap by the machine, so detekt's memory above is what it takes, not what it needs. ktor with a smaller
heap, two runs each, by hand (`java -Xmx256m -jar detekt-cli-1.23.4-all.jar`, otherwise the same command):

| detekt on ktor | Wall, s | Peak memory, MB |
|---|---|---|
| `-Xmx1g` | 5.4–5.6 | 810–866 |
| `-Xmx512m` | 5.6–5.8 | 712–729 |
| `-Xmx256m` | 6.6–6.8 | 429–474 |

## Gradle

One task in one project over ktor's sources, with a baseline that covers all findings. `help` shows what Gradle itself takes.

| Gradle on ktor | `lintel`, s | `detekt`, s | `help`, s |
|---|---|---|---|
| warm daemon | 0.90 (0.86–0.92) | 4.16 (3.59–4.67) | 0.52 (0.50–0.53) |
| `--no-daemon` | 3.83 (3.62–4.14) | 10.03 (9.19–11.19) | 3.09 (3.06–3.49) |

## Findings

| Project | Version | Files | Lines | detekt's findings | Lintel's findings | Identical |
|---|---|---|---|---|---|---|
| detekt | v1.23.4 | 1,075 | 112,594 | 5,841 | 5,841 | 5,841 |
| ktor | 3.0.0 | 1,862 | 184,863 | 6,061 | 6,061 | 6,059 |
| kotlin | v2.1.0 | 11,407 | 1,480,154 | 80,862 | 80,885 | 80,840 |

A finding is identical when rule, file, line, column, severity and message all are. On detekt's own rule specs
(`checks/detekt/check.sh`) all 1,734 are. A finding that both tools report with, say, another
line or count is in both columns here:

| Project | Rule | Only in detekt | Only in Lintel |
|---|---|---|---|
| ktor | TooManyFunctions | 2 | 2 |
| kotlin | TooManyFunctions | 8 | 8 |
| kotlin | EmptyElseBlock | 0 | 13 |
| kotlin | UnusedPrivateProperty | 0 | 11 |
| kotlin | ReturnCount | 5 | 5 |
| kotlin | ForbiddenComment | 4 | 3 |
| kotlin | UnusedParameter | 0 | 4 |
| kotlin | SwallowedException | 2 | 0 |
| kotlin | ModifierOrder | 2 | 0 |
| kotlin | FunctionOnlyReturningConstant | 0 | 1 |
| kotlin | NestedBlockDepth | 1 | 0 |

Baselines: with the baseline that detekt writes for ktor, Lintel still reports 2 of the 6,061 findings, because its ids
for them differ: a `MaxLineLength` on a string and an `IteratorNotThrowingNoSuchElementException` on an anonymous object.
With version 0.1.0 it was 21, the rest of them `MaxLineLength` on KDoc lines. The Gradle benchmark therefore uses a
baseline with the ids of both tools.

## Method

- Both tools read the same files, use all cores (`--parallel` for detekt) and write a Checkstyle XML report. In the command-line runs
  they also print every finding.
- Both run the same rules, the 83 of [rules.txt](rules.txt) with detekt's default thresholds
  ([rules.yml](checks/bench/rules.yml)). detekt's default config is measured too; it takes about the same time.
- Runs are strictly one after another and the tools take turns, so background load hits both alike. The machine was
  not idle: the load average was about 20 before the runs and 40–80 during them, the benchmark included. The `load` in
  [results.json](checks/bench/results.json) is that of the Gradle part.
- Peak memory is the largest resident set of the process, CPU time is user plus system time over all cores.
- The daemon is warmed with five rounds of every task before measuring. `--rerun` makes the task run each time.
- detekt and ktor are complete; from Kotlin, test code and test data are left out.

Repeat it, about ten minutes and 1 GB of downloads:

    ./build.sh && ./gradlew :lintel-kt-gradle-plugin:jar
    checks/bench/run.py         # writes checks/bench/results.json
    checks/bench/charts.py      # draws docs/bench-*.svg
