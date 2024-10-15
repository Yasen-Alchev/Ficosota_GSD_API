To run the application you have to set the JAVA_HOME first:
```
set JAVA_HOME=C:\Program Files\HCL\Notes\jvm
set PATH=%JAVA_HOME%\bin;%PATH%
```

Then you can use the following command to run the application:
```
mvn spring-boot:run -X -Djava.library.path="C:\Users\yalchev\IdeaProjects\Spring_Ficosota\DLL"
```

Also you have to specify your server in the 


And your password you have to put inside a file: application-secret.properties
you can define the password in the following way:
DOMINO_PASSWORD=*******     (Do you put quotes!!!)

```
DOMINO_DB_NAME=server/db.nsf
DOMINO_SERVER=DEVxW/DEV example server
DOMINO_PASSWORD=password
DOMINO_NOTES_DIR=C:/Users/joe/IdeaProjects/Spring_Ficosota/DLL
```

set working directory to: $MODULE_WORKING_DIR$   in the runtime configurations


To create package without running tests: 
```
mvn clean package -DskipTests
```

How to run:
Set up the JAVA_HOME and PATH using the command mentioned earlier and run:

```
java -Djava.library.path="C:\Users\yalchev\IdeaProjects\Spring_Ficosota\DLL" -jar target\ficosota-api-0.0.1-SNAPSHOT.jar 
```


