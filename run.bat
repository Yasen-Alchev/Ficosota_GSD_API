@echo off
REM Set Java home if needed
set JAVA_HOME=C:\Program Files\HCL\Notes\jvm
set PATH=%JAVA_HOME%\bin;%PATH%

REM Run the application
echo Starting the application...
java -Djava.library.path="C:\Users\yalchev\IdeaProjects\Spring_Ficosota\DLL" -jar target\ficosota-api-1.0.0-SNAPSHOT.jar

pause
