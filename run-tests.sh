#!/usr/bin/env bash
set -e
# shellcheck source=find-java.sh
source "$(dirname "$0")/find-java.sh"

if [ ! -d out ]; then ./compile.sh; fi

mkdir -p out-test
find src/test/java -name "*.java" > test-sources.txt
"$JAVAC" -encoding UTF-8 -d out-test -cp "out:lib/*" @test-sources.txt
rm test-sources.txt

JUNIT_JAR="lib/junit-platform-console-standalone-1.10.2.jar"
"$JAVA" -cp "out-test:out:lib/sqlite-jdbc-3.45.3.0.jar:lib/slf4j-api-2.0.13.jar:lib/slf4j-simple-2.0.13.jar:$JUNIT_JAR" \
  org.junit.platform.console.ConsoleLauncher \
  --scan-class-path \
  --class-path=out-test:out \
  --fail-if-no-tests

echo "Toate testele au trecut!"
