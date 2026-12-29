#!/usr/bin/env bash
# Build Scratch for Java locally and install only under separate local coordinates.
set -euo pipefail
LIB="${SCRATCH4J_DIR:-$HOME/Sources/openpatch/scratch-for-java}"
ROOT="$(cd "$(dirname "$0")/.." && pwd)"
(cd "$LIB" && mvn -q package -pl all -am -DskipTests)
JAR=$(ls -t "$LIB"/all/target/scratch-*-all.jar | grep -v nrw | head -1)
mvn -q -f "$ROOT/pom.xml" install:install-file -Dfile="$JAR" \
  -DgroupId=local.scratch4j -DartifactId=scratch-all -Dversion=dev \
  -Dpackaging=jar -DgeneratePom=true
echo "Installed $JAR as local.scratch4j:scratch-all:dev"
