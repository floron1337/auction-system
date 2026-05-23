@echo off
if not exist out mkdir out
dir /s /b src\main\java\*.java > sources.txt
javac -encoding UTF-8 -d out -cp "lib\*" @sources.txt
xcopy /s /y src\main\resources\* out\ 2>nul
del sources.txt
echo Compilare reusita. Ruleaza cu run.bat
