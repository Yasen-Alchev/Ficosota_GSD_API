# Prerequisites

**Set JAVA_HOME:** To run the application, you must first set **JAVA_HOME** to point to your Java installation in HCL Notes and add it to your **PATH**

```
set JAVA_HOME=C:\Program Files\HCL\Notes\jvm
set PATH=%JAVA_HOME%\bin;%PATH%
```

**Configure Application Secrets:** Create a file named **application-secret.properties** in the **src/main/resources director**y with the following contents:

```
DOMINO_DB_NAME=server/db.nsf                            # Replace with your actual Domino DB path
DOMINO_SERVER=DEVxW/DEV                                 # Replace with your server name
DOMINO_PASSWORD=your_password                           # Set your password here (no quotes)
DOMINO_NOTES_DIR=C:/path/to/DLL                         # Replace with your actual DLL path
DOMINO_NOTES_JVM_DIR=C:/Program Files/HCL/Notes/jvm     # Replace with your actual HCL jvm path
```

# Running the Application Locally

**Option 1:** Using Maven Wrapper
1. Set up **JAVA_HOME** and **PATH** as described in the prerequisites.
2. Run the application with the Maven command:

```
mvnw.cmd spring-boot:run -X -Djava.library.path="C:/path/to/DLL"
```

**Option 2:** Running the JAR File
1. Build the project without running tests:

```
mvnw.cmd clean package -DskipTests
```

2. Set up **JAVA_HOME** and **PATH** as described in the prerequisites.
3. Run the JAR file:

```
java -Djava.library.path="C:/path/to/DLL" -jar target/ficosota-api-1.0.0.jar
```

**Note:** In your IDE, set the working directory to \$MODULE_WORKING_DIR\$ in the runtime configurations and again in the runtime configurations set as VM options the -Djava.library.path=your DLL folder path

# Docker Setup
## Building the Docker Image

To build the Docker image, use the following command in the project root:

```
docker build -t ficosota_server .
```

## Running the Docker Container

To run the Docker container with the DLL directory mounted as a volume:

```
docker run -d -e JAVA_OPTS="-Djava.library.path=C:\\\\DLL" -v C:/path/to/DLL:/app/DLL -v "C:/Program Files/HCL/Notes/jvm:/opt/windows_jvm/drive_c/java/jvm" -p 8080:8080  --add-host=host.docker.internal:host-gateway --name ficosota_server ficosota_server
```

## Docker Application Secrets

Ensure that the secrets file **application-secret.properties** for Docker contains the following entries:

```
DOMINO_DB_NAME=server/db.nsf
DOMINO_SERVER=DEVxW/DEV
DOMINO_PASSWORD=your_password
```

## Scripts
### Windows Run Script (run.bat)

This script sets up the environment for running the application on Windows. It sets the **JAVA_HOME** and **PATH** and then starts the application.

**Usage:** Just double-click run.bat or run it from the command prompt.

### Linux/Mac Run Script (run.sh)

This script does the same for Linux and Mac environments, setting the **JAVA_HOME** and **PATH** and starting the application.
**Usage:** Run the script from the terminal:

```
chmod +x run.sh  # Make the script executable
./run.sh          # Run the script
```

### Building Scripts

Both scripts automatically use Maven Wrapper (mvnw) for building and running the application. Make sure to have the necessary permissions to execute them.

