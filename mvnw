#!/bin/sh
# Licensed to the Apache Software Foundation (ASF) under one or more
# contributor license agreements.  See the NOTICE file distributed with
# this work for additional information regarding copyright ownership.
# The ASF licenses this file to You under the Apache License, Version 2.0
# (the "License"); you may not use this file except in compliance with
# the License.  You may obtain a copy of the License at
#
#    https://www.apache.org/licenses/LICENSE-2.0
#
# Unless required by applicable law or agreed to in writing, software
# distributed under the License is distributed on an "AS IS" BASIS,
# WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
# See the License for the specific language governing permissions and
# limitations under the License.

set -e

MAVEN_PROJECTBASEDIR="${MAVEN_BASEDIR:-$(cd "$(dirname "$0")" && pwd)}"
WRAPPER_PROPS="$MAVEN_PROJECTBASEDIR/.mvn/wrapper/maven-wrapper.properties"
DISTRIBUTION_URL="https://repo.maven.apache.org/maven2/org/apache/maven/apache-maven/3.9.9/apache-maven-3.9.9-bin.zip"

if [ -f "$WRAPPER_PROPS" ]; then
  URL_LINE=$(grep '^distributionUrl=' "$WRAPPER_PROPS" | head -n 1 | cut -d= -f2-)
  if [ -n "$URL_LINE" ]; then
    DISTRIBUTION_URL="$URL_LINE"
  fi
fi

M2_HOME="${MAVEN_USER_HOME:-$HOME/.m2}"
DIST_DIR="$M2_HOME/wrapper/dists/apache-maven-3.9.9-bin"
MVN_BIN="$DIST_DIR/apache-maven-3.9.9/bin/mvn"

if [ ! -x "$MVN_BIN" ]; then
  mkdir -p "$DIST_DIR"
  ZIP_FILE="$DIST_DIR/apache-maven-3.9.9-bin.zip"
  echo "Downloading Maven from $DISTRIBUTION_URL ..."
  if command -v curl >/dev/null 2>&1; then
    curl -fsSL "$DISTRIBUTION_URL" -o "$ZIP_FILE"
  elif command -v wget >/dev/null 2>&1; then
    wget -q "$DISTRIBUTION_URL" -O "$ZIP_FILE"
  else
    echo "Error: curl or wget is required to download Maven." >&2
    exit 1
  fi
  unzip -q -o "$ZIP_FILE" -d "$DIST_DIR"
  rm -f "$ZIP_FILE"
fi

exec "$MVN_BIN" "$@"
