# Module boundary check: specification

`blood-lint boundaries --rules FILE --modules FILE [--root DIR] [--baseline FILE] [--print-baseline] [--report xml:FILE] [--edges FILE] [--jobs 1] FILELIST|DIR...`

A separate mode of the same binary (first argument `boundaries`). Two passes over the whole repository, Java and
Kotlin alike: index every declaration, then check every reference. No type resolution, no tree-sitter: one small lexer
for both languages. Existing modes and their output stay byte-identical.

## Inputs
- `--modules`: lines `<gradle path>\t<project dir>` (absolute, or relative to `--root`). The module of a file is the
  longest project dir that contains it (`common/config` wins over `common`); compare whole path segments.
- FILELIST (`.txt`, one path a line) or directories (walk for `.java` and `.kt`). Only files under
  `<project dir>/src/main/` count; others are ignored. A file in no module is ignored.
- `--rules`, YAML read with `parse_yaml` (nested maps, scalar and list leaves):

```yaml
checks: [imports, qualified-names, same-package]   # default: [imports]
rules:
  orders-core:                       # rule id
    reason: "free text"               # required
    from: [":orders:domain", ":orders:*:domain"]   # required
    allowModules: [":shared:infrastructure"]
    denyModules: [":common"]
    allowPackages: ["java.**", "org.slf4j.**"]
    denyPackages: ["com.example.legacy.*"]
    except: ["com.example.legacy.PublicId"]
```
- Module pattern: segments between `:`; `*` is one segment (also inside a segment: `*legacy-dependencies`), `**` is zero
  or more trailing segments (`:shared:**`). Package pattern: the same with `.`, matched against the full name.
  A package pattern (allow, deny, except) matches a name when it matches the full name or its class, the name cut after the first
  segment that starts with a capital: `com.foo.*` covers `com.foo.Bar.CONST` but not `com.foo.sub.Bar`.
  `java.**` matches everything under `java`. A pattern never matches a partial segment.
- Exit 2 with a message on stderr for: unreadable or malformed input, unknown key, unknown check, a rule without
  `reason`/`from` or without any allow/deny key, a module pattern that matches no module.

"Capital" below means the first letter after any leading underscores: `_Foo` is a type name too.

## Index
Key: package + `.` + top-level name; value: set of modules. Names: Java top-level types; Kotlin top-level types,
`object`, `typealias`, `fun`, `val`, `var` (extension receivers skipped) and the file facade (`FooKt`, or
`@file:JvmName("X")`). `private` top-level declarations are not keys: no other file sees them. Package names of indexed files are kept too.

## References of a file
Resolution: the longest prefix of the name that is an index key gives the target modules. If none: when the name's
package (some prefix) is an indexed package it is *unresolved* (generated code, or a jar in the same package): counted,
and reported only by `denyPackages`. Otherwise it is *external*.
- `imports`: single, `import static`, Kotlin `as`, nested types, members, backticks. `import p.*`: when `p` (or a prefix) is an index key,
  a reference to that type. When `p` is an indexed package, one reference (on the import's line) for each distinct
  identifier `X` used in the file's code for which `p.X` is an index key, unless X is imported explicitly, declared at any depth as a type in the file
  or a key of the file's own package. Otherwise external name `p.*`.
- `qualified-names`: in code, a dotted chain not preceded by `.`, at least two lower-case segments then a segment starting
  with a capital, whose first segment is not `this`/`super`: resolved if a prefix is an index key; external only if the first segment is one of `java javax jakarta kotlin kotlinx com org io net`.
  Whitespace and newlines around the dots are allowed.
- `same-package`: an identifier X with an upper-case first letter used in the code, not after `.`, not explicitly imported,
  not declared in the file at all (type, type parameter, property, parameter, enum constant, function: a companion's
  `const val TTL` is not the neighbour's `TTL`), for which `ownPackage.X` is a key and the file's own module is not among its modules.
  Reported at the first use.
Identifiers in comments, KDoc and string text do not count; those inside Kotlin templates (`"${Foo.x} $y"`) do.

## Rules
For each rule whose `from` matches the file's module and each reference not matching `except`:
- resolved, own module among the targets: skipped for module checks;
- `denyModules`: reported when every target module matches; `allowModules`: reported when no target module matches;
- `allowPackages`: applies to external names only, reported when none matches;
- `denyPackages`: applies to every name, unresolved too, reported when one matches.
One finding for each rule, file, line and name, even if several keys hit. For a wildcard the name is the resolved `p.X`.

## Output
- stdout TSV `rule\tpath\tline\tmessage`, sorted by path, line, rule, name. Message:
  `:from:module must not use com.foo.Bar from :target:module: reason` (`... must not use org.foo.Bar: reason` when external;
  several target modules joined with `|`). Exit 0 clean, 1 findings, 2 failure, as in the lint mode.
- `--report xml:` checkstyle as in the lint mode: column 1, severity `error`, source `boundaries.<rule>`, path relative to root.
- `--print-baseline`: instead of the TSV, sorted distinct lines `rule\trelative path\tname`. `--baseline FILE` drops findings listed there
  (blank and `#` lines ignored); entries that match nothing any more are named on stderr as warnings (exit code unchanged).
- `--edges FILE`: every reference, sorted: `from module\ttargets joined with |, or EXTERNAL or UNRESOLVED\tkind\trelative path\tline\tname`, kind one of `import`, `wildcard`, `qualified`, `same-package`. Written regardless of rules.
- stderr: one summary line: files, modules, index keys, references, unresolved.
