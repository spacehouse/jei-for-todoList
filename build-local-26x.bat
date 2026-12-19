@echo off
setlocal enabledelayedexpansion
rem Matrix-driven local build entry for MC 26.x lines (Java 25 bytecode).
rem Usage: build-local-26x.bat <mc-version> [gradle-tasks...]
rem   e.g. build-local-26x.bat 26.1.2 :common:check :fabric:build :neoforge:build
rem Reads gradle\version-matrix.properties keys "<mc>.<key>" and forwards them as
rem quoted "-P<key>=<value>" overrides (quotes keep "<" ">" in dependency ranges
rem away from cmd redirection). Mirrors the main mod's build-local-120x.bat pattern.
rem NOTE 1: Gradle 9.5.0 and the Java 25 toolchain both run on the same JDK 25.
rem NOTE 2: Override the path via JAVA_25_HOME; when unset, a well-known local JDK 25 is probed.
rem NOTE 3: Keep this file ASCII-only; cmd.exe reads .bat in ANSI/GBK codepage.

if "%~1"=="" (
    echo Usage: build-local-26x.bat ^<mc-version^> [gradle-tasks...]
    exit /b 2
)
set "TARGET_MC=%~1"
set "MATRIX_FILE=gradle\version-matrix.properties"

for /f "usebackq tokens=2 delims==" %%v in (`findstr /b /c:"%TARGET_MC%.build_supported=" "%MATRIX_FILE%"`) do set "BUILD_SUPPORTED=%%v"
if not "%BUILD_SUPPORTED%"=="true" (
    echo Version %TARGET_MC% is marked build_supported^=%BUILD_SUPPORTED%; building is not allowed ^(AGENTS rule^).
    exit /b 2
)

rem Key patterns carry a trailing "=" so prefix-adjacent keys (minecraft_version vs
rem minecraft_version_range) cannot cross-match in findstr's literal line-start search.
set "P_MC="
set "P_LOADER="
set "P_FAPI="
set "P_NEOFORGE="
set "P_FAB_LOADER_DEP="
set "P_FAB_MC_DEP="
set "P_MC_RANGE="
set "P_NEO_RANGE="
for /f "usebackq tokens=1,* delims==" %%v in (`findstr /b /c:"%TARGET_MC%.minecraft_version=" "%MATRIX_FILE%"`) do set "P_MC=%%w"
for /f "usebackq tokens=1,* delims==" %%v in (`findstr /b /c:"%TARGET_MC%.loader_version=" "%MATRIX_FILE%"`) do set "P_LOADER=%%w"
for /f "usebackq tokens=1,* delims==" %%v in (`findstr /b /c:"%TARGET_MC%.fabric_api_version=" "%MATRIX_FILE%"`) do set "P_FAPI=%%w"
for /f "usebackq tokens=1,* delims==" %%v in (`findstr /b /c:"%TARGET_MC%.neoforge_version=" "%MATRIX_FILE%"`) do set "P_NEOFORGE=%%w"
for /f "usebackq tokens=1,* delims==" %%v in (`findstr /b /c:"%TARGET_MC%.fabric_loader_dependency=" "%MATRIX_FILE%"`) do set "P_FAB_LOADER_DEP=%%w"
for /f "usebackq tokens=1,* delims==" %%v in (`findstr /b /c:"%TARGET_MC%.fabric_minecraft_dependency=" "%MATRIX_FILE%"`) do set "P_FAB_MC_DEP=%%w"
for /f "usebackq tokens=1,* delims==" %%v in (`findstr /b /c:"%TARGET_MC%.minecraft_version_range=" "%MATRIX_FILE%"`) do set "P_MC_RANGE=%%w"
for /f "usebackq tokens=1,* delims==" %%v in (`findstr /b /c:"%TARGET_MC%.neoforge_loader_range=" "%MATRIX_FILE%"`) do set "P_NEO_RANGE=%%w"

if defined JAVA_25_HOME (
    set "JAVA_HOME=%JAVA_25_HOME%"
) else if not defined JAVA_HOME (
    if exist "D:\JAVA\JDK\jdk-25.0.5\bin\java.exe" (
        set "JAVA_HOME=D:\JAVA\JDK\jdk-25.0.5"
    )
) else (
    rem When default JAVA_HOME is not JDK 25+, fall back to local JDK 25 if present.
    "%JAVA_HOME%\bin\java.exe" -version 2>&1 | findstr /r /c:"\"2[5-9]\." /c:"\"[3-9][0-9]\." >nul
    if errorlevel 1 (
        if exist "D:\JAVA\JDK\jdk-25.0.5\bin\java.exe" (
            set "JAVA_HOME=D:\JAVA\JDK\jdk-25.0.5"
        )
    )
)

if defined JAVA_HOME (
    set "PATH=%JAVA_HOME%\bin;%PATH%"
)

rem Drop the first argument (target MC version) and collect the rest as gradle tasks.
shift
set "TASK_ARGS="
:collect
if not "%~1"=="" (
    set "TASK_ARGS=!TASK_ARGS! %~1"
    shift
    goto collect
)

cd /d "%~dp0"
call gradlew.bat ^
  "-Pminecraft_version=!P_MC!" ^
  "-Ploader_version=!P_LOADER!" ^
  "-Pfabric_api_version=!P_FAPI!" ^
  "-Pneoforge_version=!P_NEOFORGE!" ^
  "-Pfabric_loader_dependency=!P_FAB_LOADER_DEP!" ^
  "-Pfabric_minecraft_dependency=!P_FAB_MC_DEP!" ^
  "-Pminecraft_version_range=!P_MC_RANGE!" ^
  "-Pneoforge_loader_range=!P_NEO_RANGE!" ^
  !TASK_ARGS!
set "EXIT_CODE=%errorlevel%"
endlocal & exit /b %EXIT_CODE%
