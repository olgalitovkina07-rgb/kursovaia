@echo off
setlocal
set JAVA_HOME=C:\Users\ROOT\.jdks\jbr-25.0.4.1
set PATH=%JAVA_HOME%\bin;%PATH%
call gradlew.bat test
