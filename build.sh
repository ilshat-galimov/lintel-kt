#!/bin/bash
# Builds out/native/<platform>/blood-lint for this machine. Needs git, clang, `blood` 0.0.23 and `tree-sitter` 0.27.3 (or BLOOD=, TREE_SITTER= paths).
# Upstream sources are fetched by commit into work/, which git ignores. `--gen` also regenerates analyzer/gen_*.blood.
set -euo pipefail
cd "$(dirname "$0")"
BLOOD=${BLOOD:-blood}; TREE_SITTER=${TREE_SITTER:-tree-sitter}
need() { "$1" --version 2>/dev/null | grep -qF "$2" || { echo "need $3 $2, got: $("$1" --version 2>&1 | head -1)" >&2; exit 1; }; }
PLATFORM="$(uname -s | sed 's/Darwin/macos/; s/Linux/linux/')-$(uname -m | sed 's/aarch64/arm64/; s/amd64/x86_64/')"
need "$BLOOD" 0.0.23 blood; need "$TREE_SITTER" 0.27.3 tree-sitter

fetch() { # dir url commit
  [ "$(git -C "work/$1" rev-parse HEAD 2>/dev/null || true)" = "$3" ] && [ -d "work/$1/.git" ] && return
  rm -rf "work/$1"; git init -q "work/$1"
  git -C "work/$1" fetch -q --depth 1 "$2" "$3"; git -C "work/$1" -c advice.detachedHead=false checkout -q FETCH_HEAD
}
mkdir -p work/obj "out/native/$PLATFORM" analyzer/native/lib
fetch kotlin https://github.com/fwcd/tree-sitter-kotlin d6af96d2e23ef0a8ff5ab512864378cf08fba311 & a=$!
fetch tree-sitter https://github.com/tree-sitter/tree-sitter a1e07467b9bcfffe154936c496450ef0f7c0e80a & b=$!
wait $a; wait $b

if [ ! -f work/kotlin/.patched ] || [ grammar.patch -nt work/kotlin/.patched ]; then
  git -C work/kotlin checkout -q -- .
  git -C work/kotlin apply ../../grammar.patch
  (cd work/kotlin && "$TREE_SITTER" generate --abi 14)
  touch work/kotlin/.patched
fi

F="-O2 -c"; [ "$(uname)" = Darwin ] && F="$F -mmacosx-version-min=15.0"
K=work/kotlin/src; L=work/tree-sitter/lib
clang $F -I$K $K/parser.c -o work/obj/parser.o & a=$!
clang $F -I$K $K/scanner.c -o work/obj/scanner.o & b=$!
clang $F -I$L/include -I$L/src $L/src/lib.c -o work/obj/ts.o & c=$!
clang $F -I$L/include analyzer/native/shim.c -o work/obj/shim.o & d=$!
for p in $a $b $c $d; do wait $p; done
rm -f analyzer/native/lib/libktparse.a
ar rcs analyzer/native/lib/libktparse.a work/obj/{shim,ts,parser,scanner}.o

if [ "${1:-}" = --gen ]; then
  fetch detekt https://github.com/detekt/detekt fe4b3d55b9e5034377972636274a2d018c2c9530
  python3 gen.py
fi
cd analyzer
"$BLOOD" pkg fetch
"$BLOOD" build bloodlint.main -o "../out/native/$PLATFORM/blood-lint"
