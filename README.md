# Lintel

[![CI](https://github.com/ilshat-galimov/lintel-kt/actions/workflows/ci.yml/badge.svg)](https://github.com/ilshat-galimov/lintel-kt/actions/workflows/ci.yml)
[![License](https://img.shields.io/badge/license-Apache%202.0-blue.svg)](LICENSE)

A fast native linter for Kotlin: detekt's syntax rules and module boundaries, as Gradle plugins.

<p align="center">
  <picture>
    <source media="(prefers-color-scheme: dark)" srcset="docs/bench-time-dark.svg">
    <source media="(prefers-color-scheme: light)" srcset="docs/bench-time-light.svg">
    <img alt="Bar chart of the time to lint three projects. Lintel takes 0.14, 0.29 and 4.4 seconds, detekt 4.1, 5.3 and 32 seconds." src="docs/bench-time-light.svg">
  </picture>
</p>

<p align="center">
  <i>Lintel's analyzer against detekt's command line: the same 83 rules, all cores, Apple M1 Max.
  Whole Gradle builds are <a href="#benchmarks">below</a>.</i>
</p>

- **Faster than detekt**: 2.6–4.6x as a whole Gradle build, 7–28x for the analysis alone
- **A fraction of the memory**: 34 MB on ktor, where detekt takes 1.8 GB by default and about 450 MB with a 256 MB heap
- **99.9% identical findings** on 1.8 million lines, down to message, line and column
- **Takes over your detekt setup**: sources, config and baseline come from the `detekt` task
- **Module boundaries** for Kotlin and Java, checked without compiling
- **Nothing to install**: the analyzer ships inside the plugin

> [!WARNING]
> Lintel is experimental. The analyzer is written in [Blood](https://github.com/anomalyco/blood), a pre-alpha language.
> Lintel is not affiliated with detekt.

[Getting started](#getting-started) · [Lintel or detekt?](#lintel-or-detekt) · [Benchmarks](#benchmarks) ·
[Module boundaries](#module-boundaries) · [Contributing](#contributing)

## Getting started

Add Lintel next to detekt:

```kotlin
plugins {
    id("io.gitlab.arturbosch.detekt") version "1.23.4"
    id("io.github.ilshat-galimov.lintel-kt") version "0.1.1"
}
```

```shell
./gradlew lintel
```

The task takes the sources, config and baseline of the `detekt` task, and does not run it. Without detekt in the
project, set them yourself:

```kotlin
tasks.lintel {
    source.from(fileTree("src/main/kotlin") { include("**/*.kt") })
    config.from("config/detekt.yml")
}
```

`lintel` is not part of `check`; add `tasks.check { dependsOn("lintel") }` to change that.

The analyzer runs on macOS (Apple silicon) and Linux (x86_64, glibc 2.34 or newer).

## Lintel or detekt?

Lintel covers the part of detekt that needs only the source text. detekt does more, and the two work side by side:
Lintel for a quick answer while you work and early in CI, detekt for the rest.

| | Lintel | detekt 1.23.4 |
|---|---|---|
| Syntax rules | [83 rules](rules.txt) | all |
| Rules with type resolution | no | yes |
| Custom rules, `detekt-formatting`, auto-correct | no | yes |
| Config and baseline | detekt's format | yes |
| `allRules` | no | yes |
| Reports | Checkstyle XML | XML, HTML, Markdown, SARIF, text |
| Module boundaries | yes | no |
| Platforms | macOS arm64, Linux x86_64 | any with a JVM |
| Runs in | a native process | the JVM |

An active rule that Lintel does not have is named in a warning, so nothing is skipped silently.

Known gap: a few entries of a detekt baseline are not recognised, so those findings come back. On ktor it is 2 of 6,061
(21 with version 0.1.0).

## Benchmarks

<p align="center">
  <picture>
    <source media="(prefers-color-scheme: dark)" srcset="docs/bench-resources-dark.svg">
    <source media="(prefers-color-scheme: light)" srcset="docs/bench-resources-light.svg">
    <img alt="Bar charts of peak memory and CPU time. On ktor Lintel needs 34 MB and 1.5 CPU seconds, detekt 1.8 GB and 35 CPU seconds." src="docs/bench-resources-light.svg">
  </picture>
</p>

detekt ran with the JVM's default heap here, which takes what the machine offers. With `-Xmx256m` it lints ktor in about
450 MB and 6.7 s.

In Gradle the gap in time is smaller. detekt profits from a warm daemon, and Gradle's own start (0.5 s warm, 3.1 s without a
daemon) counts for both:

<p align="center">
  <picture>
    <source media="(prefers-color-scheme: dark)" srcset="docs/bench-gradle-dark.svg">
    <source media="(prefers-color-scheme: light)" srcset="docs/bench-gradle-light.svg">
    <img alt="Bar chart of a Gradle build with one task on ktor. Warm daemon: Lintel 0.90 seconds, detekt 4.2. No daemon: Lintel 3.8 seconds, detekt 10." src="docs/bench-gradle-light.svg">
  </picture>
</p>

Medians of five runs. [BENCHMARKS.md](BENCHMARKS.md) has the method, all numbers, the differences in findings and the
command to repeat it.

## Module boundaries

`moduleBoundaries` checks which module may use what:

```kotlin
// root build.gradle.kts
plugins { id("io.github.ilshat-galimov.lintel-kt.boundaries") version "0.1.1" }
```

```yaml
# config/module-boundaries.yml
checks: [imports, qualified-names, same-package]
rules:
  orders-core:
    reason: "the domain knows no infrastructure"
    from: [":orders:domain"]
    allowModules: [":shared:model"]
    allowPackages: ["java.**", "kotlin.**"]
```

It reads Java and Kotlin main sources without compiling them and maps each class to its module, so packages split over
modules are told apart. It sees names in the source: a type that is only inferred is invisible to it. Known violations
go to a baseline (`tasks.moduleBoundaries { baseline.from("...") }`), one `rule<TAB>file<TAB>name` a line. This task is
not part of `check` either.

Format and semantics: [BOUNDARIES.md](BOUNDARIES.md).

## Contributing

`./build.sh` builds the analyzer (needs `clang`, `blood` 0.0.23 and `tree-sitter` 0.27.3), `./gradlew check` tests the
plugins. `analyzer/` is the Blood code, `plugin/` the Gradle plugins, `checks/` the comparisons with detekt, javac and
the Kotlin parser. A tag `vX.Y.Z` publishes to the Gradle Plugin Portal. See [CONTRIBUTING.md](CONTRIBUTING.md).

## License

Apache License 2.0, see [LICENSE](LICENSE). Third-party code: [THIRD_PARTY.md](THIRD_PARTY.md).
