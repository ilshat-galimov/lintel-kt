#!/bin/bash
# Findings on the snippets of detekt 1.23.4's own rule specs: rule, file, line, column, severity and message.
cd "$(dirname "$0")"; B=$(ls ../../out/native/*/blood-lint | head -1); B=${BLOOD_LINT:-$B}; O=$(mktemp)
"$B" --base-path "$PWD/fixtures" --report "xml:$O" fixtures > /dev/null
python3 compare.py expected.xml "$O"; r=$?; rm -f "$O"; exit $r
