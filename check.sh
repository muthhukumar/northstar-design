#!/bin/sh
# Everything Weave 2.0 must pass: compile with no warnings, the tests, and the release app.
set -e
cd "$(dirname "$0")/.."
# Android's regex engine refuses a bare "}", and crashes the app where the tests and apksim, on desktop Java, are happy.
# Counts like {2,3} and Kotlin's ${name} are fine.
if grep -rnE '(Regex\(|toRegex\()' v2/weave/src/main v2/app/src/main | sed -E 's/\$\{[^}]*\}//g; s/\\\}//g; s/\{[0-9]+,?[0-9]*\}//g' | grep -E 'Regex\([^)]*"[^"]*\}|"[^"]*\}[^"]*".*toRegex'; then
  echo "Escape the } in this pattern as \\}: Android crashes on a bare one."
  exit 1
fi
./gradlew -p v2 :weave:testDebugUnitTest :app:assembleRelease "$@"
echo "App: v2/app/build/outputs/apk/release/app-release.apk"
