@echo off
setlocal
rem Local build entry for MC 1.21.x targets, Java 21 bytecode (1.21.1 / 1.21.9-1.21.11 branches).
rem NOTE 1: Gradle 8.11.1 and the Java 21 toolchain both run on the same JDK 21
rem         (architectury-loom 1.13 works fine on the Gradle 8.x + JDK 21 pair).
rem NOTE 2: Override the path via JAVA_21_HOME; when unset, a well-known local JDK 21 is probed.
rem NOTE 3: Keep this file ASCII-only; cmd.exe reads .bat in ANSI/GBK codepage.

if defined JAVA_21_HOME (
    set "JAVA_HOME=%JAVA_21_HOME%"
) else if not defined JAVA_HOME (
    if exist "D:\JAVA\JDK\jdk-21.0.2\bin\java.exe" (
        set "JAVA_HOME=D:\JAVA\JDK\jdk-21.0.2"
    )
) else (
    rem When default JAVA_HOME is not JDK 21+, fall back to local JDK 21 if present.
    "%JAVA_HOME%\bin\java.exe" -version 2>&1 | findstr /r /c:"\"2[1-9]\." /c:"\"[3-9][0-9]\." >nul
    if errorlevel 1 (
        if exist "D:\JAVA\JDK\jdk-21.0.2\bin\java.exe" (
            set "JAVA_HOME=D:\JAVA\JDK\jdk-21.0.2"
        )
    )
)

if defined JAVA_HOME (
    set "PATH=%JAVA_HOME%\bin;%PATH%"
)

cd /d "%~dp0"
call gradlew.bat %*
set "EXIT_CODE=%errorlevel%"
endlocal & exit /b %EXIT_CODE%
