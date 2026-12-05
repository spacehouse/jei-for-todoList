@echo off
setlocal
rem Local build entry for MC 1.20.1 target (Java 17 bytecode).
rem NOTE 1: Gradle itself must run on JDK 21+ because architectury-loom 1.17 requires
rem         a Java 21+ runtime JVM; the mod compiles to Java 17 bytecode via Gradle toolchain.
rem NOTE 2: Override paths via JAVA_21_HOME (Gradle runtime) and JAVA_17_HOME (toolchain).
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

set "TOOLCHAIN_ARG="
if defined JAVA_17_HOME (
    set "TOOLCHAIN_ARG=-Porg.gradle.java.installations.paths=%JAVA_17_HOME:\=/%"
) else if exist "D:\JAVA\JDK\jdk-17.0.4\bin\java.exe" (
    set "TOOLCHAIN_ARG=-Porg.gradle.java.installations.paths=D:/JAVA/JDK/jdk-17.0.4"
)

cd /d "%~dp0"
if defined TOOLCHAIN_ARG (
    call gradlew.bat "%TOOLCHAIN_ARG%" %*
) else (
    call gradlew.bat %*
)
set "EXIT_CODE=%errorlevel%"
endlocal & exit /b %EXIT_CODE%
