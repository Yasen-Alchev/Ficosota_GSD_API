@echo off
REM Set Java home if needed
set JAVA_HOME=C:\Program Files\HCL\Notes\jvm
set PATH=%JAVA_HOME%\bin;%PATH%

REM Build the application
echo Building the application...
mvnw.cmd clean package -DskipTests

echo Build completed.
pause
