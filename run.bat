@echo off
title GlassJava Interactive Shell
cd /d "%~dp0"

echo Compiling GlassJava...
javac --release 17 -d out src/glassjava/*.java
if errorlevel 1 (
    echo.
    echo ERROR: Compilation failed. See errors above.
    pause
    exit /b 1
)

echo.
java -cp out glassjava.GlassJava
