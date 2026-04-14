#!/bin/sh
set -eu

JAR_FILE="${1:?jar file path is required}"
RUNTIME_DIR="${2:?runtime output directory is required}"
EXTRACTED_DIR="$(dirname "$RUNTIME_DIR")/extracted"

# Qrator rejects large registry upload requests, so keep each app dependency
# layer comfortably below the failing blob size.
MAX_GROUP_BYTES=30000000
MAX_GROUP_INDEX=3

rm -rf "$EXTRACTED_DIR" "$RUNTIME_DIR"
mkdir -p \
  "$RUNTIME_DIR/classes" \
  "$RUNTIME_DIR/lib-0" \
  "$RUNTIME_DIR/lib-1" \
  "$RUNTIME_DIR/lib-2" \
  "$RUNTIME_DIR/lib-3"

java -Djarmode=tools -jar "$JAR_FILE" extract --layers --launcher --destination "$EXTRACTED_DIR"
cp -r "$EXTRACTED_DIR/application/BOOT-INF/classes/." "$RUNTIME_DIR/classes/"

group_index=0
group_bytes=0

copy_dependency_jars() {
  source_dir="$1"

  [ -d "$source_dir" ] || return 0

  for jar in "$source_dir"/*.jar; do
    [ -e "$jar" ] || continue

    jar_bytes="$(stat -c%s "$jar")"

    if [ $((group_bytes + jar_bytes)) -gt "$MAX_GROUP_BYTES" ] && [ "$group_bytes" -gt 0 ]; then
      group_index=$((group_index + 1))
      group_bytes=0

      if [ "$group_index" -gt "$MAX_GROUP_INDEX" ]; then
        echo "Too many dependency groups for Dockerfile COPY instructions" >&2
        exit 1
      fi
    fi

    cp "$jar" "$RUNTIME_DIR/lib-$group_index/"
    group_bytes=$((group_bytes + jar_bytes))
  done
}

copy_dependency_jars "$EXTRACTED_DIR/dependencies/BOOT-INF/lib"
copy_dependency_jars "$EXTRACTED_DIR/snapshot-dependencies/BOOT-INF/lib"
