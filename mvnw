#!/bin/sh
set -e

BASE_DIR="$(CDPATH= cd -- "$(dirname -- "$0")" && pwd)"
DIST_URL=$(grep '^distributionUrl=' "$BASE_DIR/.mvn/wrapper/maven-wrapper.properties" | cut -d'=' -f2-)
M2_WRAPPER_DIR="${HOME}/.m2/wrapper/dists/apache-maven-3.9.9"
MVN_BIN="${M2_WRAPPER_DIR}/apache-maven-3.9.9/bin/mvn"

if [ ! -x "$MVN_BIN" ]; then
    echo "Downloading Apache Maven 3.9.9..."
    mkdir -p "$M2_WRAPPER_DIR"
    ZIP_FILE="${M2_WRAPPER_DIR}/apache-maven-3.9.9-bin.zip"
    if command -v curl >/dev/null 2>&1; then
        curl -fsSL "$DIST_URL" -o "$ZIP_FILE"
    elif command -v wget >/dev/null 2>&1; then
        wget -qO "$ZIP_FILE" "$DIST_URL"
    else
        echo "Error: curl or wget is required to download Maven." >&2
        exit 1
    fi
    unzip -q -o "$ZIP_FILE" -d "$M2_WRAPPER_DIR"
    rm -f "$ZIP_FILE"
fi

exec "$MVN_BIN" "$@"
