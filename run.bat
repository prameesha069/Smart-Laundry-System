@echo off
REM Compile and run (needs JDK 11 or newer).  Example:  run.bat --congested
if not exist out mkdir out
javac -encoding UTF-8 -d out src\*.java
if errorlevel 1 exit /b 1
java -cp out Main %*
