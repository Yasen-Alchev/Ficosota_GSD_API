# Ficosota Global Service Desk - Spring Boot API

## Overview
A Spring Boot application providing REST API endpoints for interacting with HCL Domino (.nsf) databases. This application utilizes the Ficosota Global Service Desk Java Extension (ficosota_domino_dev) for database operations and serves as a modern interface to legacy HCL Domino systems.

## Prerequisites

### Java Environment
- **Required**: IBM Semeru JDK 17 or higher
- One of the following:
    - The provided DLL folder containing essential Domino libraries (recommended)
    - A local HCL Notes installation (not recommended for production)

### Required Dependencies
#### Core Extension Library
The application requires the ficosota_domino_dev JAR (Java Extension for HCL Domino) in the `lib` folder:
1. Place `ficosota_domino_dev-1.0.0.jar` in the project's `lib` folder
2. In IntelliJ IDEA:
    - Mark the `lib` folder as a library root
    - Add to project modules: File → Project Structure → Modules → Dependencies → Add → Library

### Environment Setup
Configuration varies based on your deployment environment:

#### Development Environment
```bash
# Windows
set JAVA_HOME=/path/to/semeru/jdk17
set PATH=%JAVA_HOME%\bin;%PATH%

# Linux/Unix
export JAVA_HOME=/path/to/semeru/jdk17
export PATH=$JAVA_HOME/bin:$PATH
```

## Configuration

### Application Properties
The application uses a three-tier configuration approach:

1. **Base Configuration** (`application.properties`):
```properties
spring.config.import=optional:application-secret.properties

spring.application.name=Ficosota API
spring.application.version=1.0

domino.db.name=${DOMINO_DB_NAME:}
domino.server.name=${DOMINO_SERVER:}
domino.password=${DOMINO_PASSWORD:}
domino.notes.dir=${DOMINO_NOTES_DIR:}
domino.notes.ini=${domino.notes.dir}/notes.ini
domino.notes.data=${domino.notes.dir}/Data

logging.level.root=INFO
logging.level.com.ibs.ficosota.domino=DEBUG
logging.level.org.springframework=INFO
logging.pattern.console=%d{yyyy-MM-dd HH:mm:ss} - %msg%n
```

2. **Secret Configuration** (`application-secret.properties`):
```properties
DOMINO_DB_NAME=serer/name.nsf
DOMINO_SERVER=DEVxW/DEV
DOMINO_PASSWORD=your_password
DOMINO_NOTES_DIR=/path/to/DLL/folder
```

3. **Docker Environment** (`.env`):
```properties
NOTES_JVM_PATH=/path/to/notes/jvm
DLL_PATH=/path/to/dll/folder
DOMINO_NOTES_DIR=/app/DLL
DOMINO_SERVER=your.domino.server
DOMINO_IP=your.domino.ip
```

⚠️ **Security Warning**: Never commit sensitive files:
- `application-secret.properties`
- `.env`
- Any files containing credentials or private configurations

## Build System

### Maven Wrapper
The project includes Maven Wrapper for consistent builds:

```bash
# Windows
.\mvnw.cmd clean install
.\mvnw.cmd test
.\mvnw.cmd package -DskipTests

# Linux/Mac
chmod +x mvnw
./mvnw clean install
./mvnw test
./mvnw package -DskipTests
```

### Convenience Scripts
Platform-specific scripts for common operations:

#### Windows
- `build.bat`: Builds the application
- `run.bat`: Runs the built application

#### Linux/Unix
- `build.sh`: Builds the application
- `run.sh`: Runs the built application

⚠️ **Important**: Review and update environment variables in these scripts before running.

## Running the Application

### Local Development
#### Option A: Using Maven Wrapper
```bash
./mvnw spring-boot:run -Djava.library.path="/path/to/DLL"
```

#### Option B: Using JAR
```bash
./mvnw clean package -DskipTests
java -Djava.library.path="/path/to/DLL" -jar target/ficosota-api-1.0.0-SNAPSHOT.jar
```

#### IntelliJ IDEA Configuration
1. Edit Run Configuration
2. Set Working directory: `$MODULE_WORKING_DIR$`
3. Add VM options: `-Djava.library.path=/path/to/DLL`
4. Ensure application-secret.properties is in the classpath

### Docker Deployment

#### Available Dockerfiles
The project provides two specialized Dockerfiles:
- `Dockerfile.linux`: For Linux deployments using native .so libraries
- `Dockerfile.wine`: For Linux deployments using Wine to run Windows .dll files

#### Docker Compose Profiles
The project supports flexible deployment configurations through Docker Compose profiles:

1. **Container Type Profiles:**
   - `wine`: Uses Wine-based container for Windows DLL compatibility
   - `linux`: Uses native Linux libraries

2. **Redis Profile:**
   - `redis`: Adds Redis caching with AOF persistence

#### Docker Compose
The recommended deployment method using `docker-compose.yaml`:

```bash
# Run with Wine and Redis
docker-compose --profile wine --profile redis up -d

# Run with Linux and Redis
docker-compose --profile linux --profile redis up -d

# Run Wine container only
docker-compose --profile wine up -d

# Run Linux container only
docker-compose --profile linux up -d

# Rebuild and start
docker-compose --profile <profile-name> up --build -d

# Stop services
docker-compose down
```

## Troubleshooting

### Common Issues
1. **Library Path Issues**
    - Ensure `-Djava.library.path` points to the correct DLL/SO directory
    - Verify file permissions on the library directory
    - Check that all required libraries are present

2. **Configuration Problems**
    - Verify all required properties are set in application-secret.properties
    - Check environment variable substitution in Docker environments
    - Ensure notes.ini is properly configured with correct paths

3. **Docker-specific Issues**
    - Verify volume mounts for JVM and DLL directories
    - Check host network configuration for Domino server access
    - Ensure correct profile is selected for your deployment

4. **JVM Compatibility**
    - Verify IBM Semeru JDK 17+ is being used
    - Check for conflicts with other installed JVMs
    - Validate JAVA_HOME settings

## Contributing
1. Follow the established project structure
2. Test with IBM Semeru JDK 17
3. Verify compatibility with both Linux and Windows environments
4. Test both Docker deployment options
5. Update documentation for new features or changes
6. Never commit sensitive configuration files
7. Use the provided .gitignore patterns

## Notes
- The DLL folder cannot be included in the repository due to licensing restrictions
- Contact the development team for access to the required DLL/SO files
- Regular backups of the DLL folder are recommended
- Keep notes.ini configurations minimal and documented