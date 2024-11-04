#!/bin/bash
# Set JAVA_HOME if needed
export JAVA_HOME=/opt/hcl/notes/jvm
export PATH=$JAVA_HOME/bin:$PATH

# Run the application
echo "Starting the application..."
java -Djava.library.path="/home/user/IdeaProjects/Spring_Ficosota/DLL" -jar target/ficosota-api-1.0.0-SNAPSHOT.jar
