@echo off
rem Markdown tools launcher: mdt <command> [options] [working-dir]
rem Run 'mdt --help' for usage. Requires Java 17 or newer, from JAVA_HOME or PATH.
rem Extra JVM options can be set with MDT_JAVA_OPTS environment variable.
rem No parenthesized blocks are used since paths like 'C:\Program Files (x86)' would break them.

setlocal

set "MDT_HOME=%~dp0.."
set "JAVA_EXE=java.exe"

if not defined JAVA_HOME goto :findJavaOnPath
set "JAVA_EXE=%JAVA_HOME%\bin\java.exe"
if not exist "%JAVA_EXE%" goto :noJavaHome
goto :checkArgs

:findJavaOnPath
where java.exe >nul 2>nul || goto :noJava

:checkArgs
rem 'update' with no other arguments runs translate then docx, recursively
if not "%~1"=="update" goto :run
if not "%~2"=="" goto :run
call "%~f0" --recursive translate || goto :fail
call "%~f0" --recursive docx || goto :fail
exit /b 0

:run
"%JAVA_EXE%" %MDT_JAVA_OPTS% -cp "%MDT_HOME%\conf;%MDT_HOME%\lib\*" com.jslib.md.cli.Main %*

:fail
rem a bare exit /b loses the exit code when the launcher runs as its own process, e.g. from PowerShell;
rem ERRORLEVEL is expanded on its own line, after java or a failed call, so that it holds that command's code
exit /b %ERRORLEVEL%

:noJavaHome
echo mdt: Java not found at "%JAVA_EXE%"; please check JAVA_HOME. 1>&2
exit /b 1

:noJava
echo mdt: Java not found; please install Java 17 or newer, or set JAVA_HOME. 1>&2
exit /b 1
