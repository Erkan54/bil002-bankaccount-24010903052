@echo off
setlocal
set "JAVA_HOME=C:\projeler\bil002\tools\jdk-17.0.21.1+2"
set "PATH=%JAVA_HOME%\bin;%PATH%"
cd /d "%~dp0"
call "C:\Users\ahmet\Downloads\apache-maven-3.9.11-bin\apache-maven-3.9.11\bin\mvn.cmd" -B test -DexcludedGroups=hata %*
exit /b %ERRORLEVEL%
