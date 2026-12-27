#!/bin/bash
# usage: run.sh PROJECT_DIR [RULES.yml]
# Compares `blood-lint boundaries --edges` with javac trees and Kotlin PSI for a Gradle build under git, and with
# RULES the findings with a second rule evaluator. Needs PyYAML and Kotlin 2.3.20 compiler jars in the Gradle cache.
set -euo pipefail
C=$(cd "$(dirname "$0")"; pwd); H=$C/../..; R=$(cd "$1"; pwd); O=$H/work/references; B=${BLOOD_LINT:-$(ls "$H"/out/native/*/blood-lint | head -1)}
RULES=${2:-}; export LC_ALL=C; mkdir -p "$O/classes"; O=$(cd "$O"; pwd); cd "$R"
[ -n "$RULES" ] || { RULES=$O/none.yml; echo "rules: {}" > "$RULES"; }
jar() { find ~/.gradle/caches/modules-2/files-2.1/"$1" -name '*.jar' ! -name '*sources*' ! -name '*javadoc*' | sort | tail -1; }
V=2.3.20; CP=$(jar org.jetbrains.kotlin/kotlin-compiler-embeddable/$V):$(jar org.jetbrains.kotlin/kotlin-stdlib/$V):$(jar org.jetbrains.kotlin/kotlin-reflect):$(jar org.jetbrains.kotlin/kotlin-script-runtime/$V):$(jar org.jetbrains.intellij.deps):$(jar org.jetbrains.kotlinx/kotlinx-coroutines-core-jvm)
./gradlew --no-configuration-cache -q -I "$C/dump.init.gradle" -DdumpDir="$O" help > "$O/gradle.log" 2>&1
javac -cp "$CP" -d "$O/classes" "$C/Facts.java"
git ls-files '*.java' '*.kt' | grep /src/main/ | sed "s#^#$R/#" > "$O/files.txt"
java -Xmx4g -cp "$CP:$O/classes" Facts "$O/files.txt" "$O/facts.tsv"
python3 "$C/edges.py" "$R" "$O"
python3 "$C/rules.py" "$RULES" "$O/edges.tsv" "$O/modules.tsv" | sort > "$O/truth"
"$B" boundaries --rules "$RULES" --modules "$O/modules.tsv" --root "$R" --edges "$O/blood-edges.tsv" --print-baseline "$O/files.txt" 2> "$O/blood.err" | sort > "$O/found" || true
tail -1 "$O/blood.err"
sort -o "$O/edges.tsv" "$O/edges.tsv"; sort -o "$O/blood-edges.tsv" "$O/blood-edges.tsv"; sort -o "$O/optional" "$O/edges-optional.tsv"
comm -23 "$O/edges.tsv" "$O/blood-edges.tsv" > "$O/missed"; comm -13 "$O/edges.tsv" "$O/blood-edges.tsv" | comm -23 - "$O/optional" > "$O/extra"
echo "references $(wc -l < "$O/edges.tsv"), missed $(wc -l < "$O/missed"), extra $(wc -l < "$O/extra"); findings $(wc -l < "$O/found")"
[ ! -s "$O/missed" ] && [ ! -s "$O/extra" ] && cmp "$O/truth" "$O/found"
