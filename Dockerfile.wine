# Use Ubuntu 22.04
FROM ubuntu:22.04

# Environment variables
ENV BASE_DIR=/app

# Install Wine with minimal dependencies
RUN apt-get update && \
    dpkg --add-architecture i386 && \
    apt-get install -y wget software-properties-common && \
    mkdir -pm755 /etc/apt/keyrings && \
    wget -O /etc/apt/keyrings/winehq-archive.key https://dl.winehq.org/wine-builds/winehq.key && \
    wget -NP /etc/apt/sources.list.d/ https://dl.winehq.org/wine-builds/ubuntu/dists/jammy/winehq-jammy.sources && \
    apt-get update && \
    apt-get install -y --no-install-recommends winehq-stable && \
    rm -rf /var/lib/apt/lists/*

# Create directories
RUN mkdir -p $BASE_DIR/DLL $WINEPREFIX/drive_c/java

# Add startup script
RUN echo '#!/bin/bash\n\
\n\
check_mounted() {\n\
    if [ ! -d "/opt/ibm/semeru/jvm" ] || [ ! -d "$DOMINO_NOTES_DIR" ]; then\n\
        echo "Required directories not mounted"\n\
        exit 1\n\
    fi\n\
}\n\
\n\
setup_wine() {\n\
    # Set Wine memory parameters\n\
    export WINE_LARGE_ADDRESS_AWARE=1\n\
    export WINE_HEAP_DELAY_FREE=1\n\
    \n\
    # Quick Wine init\n\
    WINEDEBUG=-all wine wineboot --init || true\n\
    \n\
    # Copy JVM files\n\
    echo "Setting up Java..."\n\
    rm -rf "$WINEPREFIX/drive_c/java/jvm"\n\
    mkdir -p "$WINEPREFIX/drive_c/java/jvm"\n\
    cp -r "/opt/ibm/semeru/jvm/." "$WINEPREFIX/drive_c/java/jvm/"\n\
    \n\
    # Copy DLL files to Wine\n\
    echo "Copying DLL files..."\n\
    cp -r "$DOMINO_NOTES_DIR/." "$WINEPREFIX/drive_c/DLL/"\n\
}\n\
\n\
run_java() {\n\
    JAVA_EXE="$WINEPREFIX/drive_c/java/jvm/bin/java.exe"\n\
    \n\
    export JAVA_HOME="C:\\java\\jvm"\n\
    export PATH="$JAVA_HOME\\bin:$PATH"\n\
    \n\
    # Print notes.ini content\n\
    echo "Contents of notes.ini before running:"\n\
    cat "$DOMINO_NOTES_DIR/notes.ini"\n\
    \n\
    export DOMINO_NOTES_DIR="C:\\\\DLL"\n\
    # Print environment variables\n\
    echo "Environment Variables:"\n\
    printenv\n\
    \n\
    # Adjusted Java options\n\
    JAVA_OPTS="-Djava.library.path=C:\\DLL \\\n\
-Xmx1024m \\\n\
-Xms512m \\\n\
-Xss4m \\\n\
-XX:+UseSerialGC \\\n\
-XX:MaxDirectMemorySize=512m \\\n\
-Xshareclasses:none"\n\
    \n\
    echo "Starting application..."\n\
    cd $BASE_DIR\n\
    wine "$JAVA_EXE" $JAVA_OPTS -jar ficosota-api-1.0.0-SNAPSHOT.jar\n\
}\n\
\n\
main() {\n\
    check_mounted\n\
    setup_wine\n\
    run_java\n\
}\n\
\n\
main\n\
' > $BASE_DIR/start.sh && chmod +x $BASE_DIR/start.sh

# Create volume mount points
VOLUME ["$BASE_DIR/DLL", "/opt/ibm/semeru/jvm"]

# Copy application JAR
COPY target/ficosota-api-1.0.0-SNAPSHOT.jar $BASE_DIR/

# Expose port
EXPOSE 8080

# Set entrypoint
ENTRYPOINT ["/app/start.sh"]


