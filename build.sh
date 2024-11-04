#!/bin/bash
# Set JAVA_HOME if needed
export JAVA_HOME=/opt/hcl/notes/jvm
export PATH=$JAVA_HOME/bin:$PATH

# Build the application
echo "Building the application..."
./mvnw clean package -DskipTests

echo "Build completed."
