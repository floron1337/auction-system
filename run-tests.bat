@echo off
if not exist out call compile.bat
if not exist out-test mkdir out-test
dir /s /b src\test\java\*.java > test-sources.txt
javac -encoding UTF-8 -d out-test -cp "out;lib\*" @test-sources.txt
del test-sources.txt
java -cp "out-test;out;lib\*" org.junit.platform.console.standalone.ConsoleLauncher --scan-class-path --class-path=out-test --fail-if-no-tests
echo Toate testele au trecut!
