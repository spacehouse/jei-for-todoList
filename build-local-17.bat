@echo off
rem Local build entry for MC 1.20.1 target (Java 17 bytecode).
rem NOTE 1: Gradle itself must run on JDK 21+ because fabric-loom 1.17.20 requires
rem         a Java 21+ runtime JVM; the mod still compiles to Java 17 bytecode via
rem         the Gradle toolchain (see gradle.properties installations.paths).
rem NOTE 2: keep this file ASCII-only; cmd.exe reads .bat in ANSI/GBK codepage.
set "JAVA_HOME=D:\JAVA\JDK\jdk-21.0.2"
set "PATH=%JAVA_HOME%\bin;%PATH%"
cd /d "%~dp0"
call gradlew.bat %*
exit /b %errorlevel%
