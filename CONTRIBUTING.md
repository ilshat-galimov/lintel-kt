# Adding a detekt rule

detekt's source (`work/detekt` after `./build.sh --gen`) is the specification; port its behaviour, bugs included.

1. Pick your file: `rules_naming`, `rules_bugs` (potential-bugs, performance), `rules_style`,
   `rules_style2`. Edit only it and its `*_tests.blood`.
2. Push the rule id (`R_*`, from `gen_rules.blood`) in `<file>_implemented`; unlisted rules never run.
3. Call the rule from `<file>_rules(run, f, mut out)`. Start with `if !f.enabled(R_X) { return }`.
4. Thresholds come from `run.conf.<rule>_<key>`, compiled regexes from `run.re.<rule>_<key>`
   (`matches` is Kotlin's `matches`). Never compile per file.
5. Report with one of the functions in `report.blood`; they handle suppression, `ignoreAnnotated`,
   `ignoreFunction`, column, baseline id and baseline:
   - `report_decl` = `Entity.atName(decl)`
   - `report` = `Entity.from(node)`; `report_call` for calls; `report_block` for a block's `{`
   - `report_file` = `Entity.atPackageOrFirstDecl`
   - `report_spot` when position, signature element or suppression element differ
   The message must be detekt's, with `${file.name}` = `f.path` (absolute).

## Tree and helpers

`Tree` is a preorder array: `for i in 0..t.n`, `child`, `sibling`, `prev_sibling`, `parent`, `next`
(first node after the subtree), `text_is`. Kinds are `K_*`/`T_*` from `gen_kinds.blood`.
`psi.blood` has names, modifiers, annotations, parameters, call name/receiver/arguments/lambda,
string values, enclosing class/function, blocks, comments and columns. Add shared helpers there.

PSI differs from the grammar:
- A visitor method without `super` prunes the subtree: keep an `..._end` index (`rules_exceptions`).
- PSI's call starts at the callee name; the receiver is outside the call.
- There is no block node: a block is its `{` token. A KDoc counts as a child of a block, but
  `hasCommentInside` does not see it.
- Comments and KDoc are siblings here, children of the declaration in PSI.
- Semicolons are often missing from the tree; look at `t.src`.
- A function parameter's modifiers and default value are siblings of `parameter`.

## Checks

    ./build.sh && (cd analyzer && blood test)
    checks/detekt/check.sh                    # findings on detekt's own spec snippets
    checks/references/run.sh PROJECT_DIR      # module references of a Gradle build against javac and the Kotlin parser
    ./gradlew check                           # the Gradle plugins, with the real binary
    checks/bench/run.py                       # time and memory against detekt, see BENCHMARKS.md

`checks/compare_reports.py PROJECT_DIR` compares the reports of `./gradlew detekt lintel --continue` in a build that has both.

## Blood traps

- Passing a `const str` or a parameter to a `move` parameter needs `.clone()`.
- A kept value must be cloned: `let head = name.clone()`, `path[a..b].clone()`.
- No `Vec.iter`; `for x in v` borrows. Compare indices when you need a borrow of one item.
- `std.text` has no lowercase function: `lower_ascii`, `text_is_ignoring_case`.
- `std.path.file_name` can fail. `std.sys.Fs.write` takes a `Vec<u8>`.
- `$$` is a literal dollar in a string; no block comments.
- `rm` may be aliased to ask for confirmation in this shell; use `command rm -f`.
