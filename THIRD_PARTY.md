# Third-party code

- **detekt** 1.23.4, Apache License 2.0, https://github.com/detekt/detekt. The rules are ports of its rules;
  `analyzer/gen_rules.blood` holds its default configuration; `checks/detekt/fixtures` holds snippets extracted from its
  tests (some completed to parse on their own) and `expected.xml` its findings on them.
- **tree-sitter-kotlin**, MIT, https://github.com/fwcd/tree-sitter-kotlin. Fetched by `build.sh`, changed by
  `grammar.patch`, linked into the analyzer.
- **tree-sitter**, MIT, https://github.com/tree-sitter/tree-sitter. Fetched by `build.sh`, linked into the analyzer.
- **Blood** `regex` package and runtime, MIT, https://github.com/anomalyco/blood. Linked into the analyzer.
Their licences are in `third_party/`.
