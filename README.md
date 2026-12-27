# Lintel: fast native linter for Kotlin

detekt-compatible rules and module boundaries for Kotlin and Java, as Gradle plugins with a native analyzer inside.

Experimental: the analyzer is written in [Blood](https://github.com/anomalyco/blood), a pre-alpha language. Lintel is
not affiliated with detekt.

## `lintel`: detekt's syntax rules

83 rules of detekt 1.23.4 that need no type resolution, with detekt's config format, baseline, messages and positions.

```kotlin
plugins {
    id("io.gitlab.arturbosch.detekt") version "1.23.4"
    id("io.github.ilshat-galimov.lintel-kt") version "VERSION"
}
```

With detekt in the project the task takes the sources, config and baseline of the `detekt` task. Without it, set
`tasks.lintel { source.from(...); config.from(...) }`. [rules.txt](rules.txt) lists the rules; an active rule that
is not among them is named in a warning. detekt's `allRules` is not supported.

## `moduleBoundaries`: which module may use what

```kotlin
// root build.gradle.kts
plugins { id("io.github.ilshat-galimov.lintel-kt.boundaries") version "VERSION" }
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
go to a baseline (`tasks.moduleBoundaries { baseline.from("...") }`), one `rule<TAB>file<TAB>name` a line.
Format and semantics: [BOUNDARIES.md](BOUNDARIES.md).

Neither task is part of `check`; add `tasks.check { dependsOn("lintel") }` to change that. The analyzer for macOS
(Apple silicon) and Linux (x86_64, glibc 2.34 or newer) ships inside the plugin.

## Working on it

`./build.sh` builds the analyzer (needs `clang`, `blood` 0.0.23 and `tree-sitter` 0.27.3), `./gradlew check` tests the
plugins. `analyzer/` is the Blood code, `plugin/` the Gradle plugins, `checks/` the comparisons with detekt, javac and
the Kotlin parser. See [CONTRIBUTING.md](CONTRIBUTING.md). A tag `vX.Y.Z` publishes to the Gradle Plugin Portal.

## License

Apache License 2.0, see [LICENSE](LICENSE). Third-party code: [THIRD_PARTY.md](THIRD_PARTY.md).
