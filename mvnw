#!/bin/sh
# Maven Wrapper startup
BASE_DIR=$(dirname "$0")
java -jar "$BASE_DIR/.mvn/wrapper/maven-wrapper.jar" "$@"
