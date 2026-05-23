#!/usr/bin/env bash
set -e
# shellcheck source=find-java.sh
source "$(dirname "$0")/find-java.sh"

mkdir -p out
find src/main/java -name "*.java" > sources.txt
"$JAVAC" -encoding UTF-8 -d out -cp "lib/*" @sources.txt
cp -r src/main/resources/* out/ 2>/dev/null || true
rm sources.txt
echo "Compilare reusita. Ruleaza cu ./run.sh"
