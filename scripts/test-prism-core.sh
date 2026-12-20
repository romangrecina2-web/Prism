#!/usr/bin/env bash
set -euo pipefail

ROOT="$(cd "$(dirname "$0")/.." && pwd)"
GSON_JAR="${GSON_JAR:-$ROOT/vendor/MojoLauncher/app_mojo/libs/gson-2.8.6.jar}"
if [[ ! -f "$GSON_JAR" ]]; then
  echo "Gson jar not found: $GSON_JAR" >&2
  exit 2
fi

OUT="$(mktemp -d)"
trap 'rm -rf "$OUT"' EXIT
mapfile -t SOURCES < <(find \
  "$ROOT/android-adapter/src/main/java" \
  "$ROOT/android-adapter/src/test/java" \
  "$ROOT/android-core/src/main/java" \
  "$ROOT/android-core/src/test/java" \
  -type f -name '*.java' -print | sort)
javac --release 8 -cp "$GSON_JAR" -d "$OUT" "${SOURCES[@]}"
java -ea -cp "$OUT:$GSON_JAR" org.prism.launcher.android.adapter.PrismInstanceReaderSelfTest
java -ea -cp "$OUT:$GSON_JAR" org.prism.launcher.android.adapter.PrismInstanceRepositorySelfTest
java -ea -cp "$OUT:$GSON_JAR" org.prism.launcher.android.core.PrismStorageLayoutSelfTest
