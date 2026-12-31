#!/bin/sh
# Everything the design system must pass: compile with no warnings, the tests, and the release app.
set -e
cd "$(dirname "$0")"
# Android's regex engine refuses a bare "}", and crashes the app where the tests, on desktop Java, are happy.
# Counts like {2,3} and Kotlin's ${name} are fine.
if grep -rnE '(Regex\(|toRegex\()' northstar/src/main app/src/main | sed -E 's/\$\{[^}]*\}//g; s/\\\}//g; s/\{[0-9]+,?[0-9]*\}//g' | grep -E 'Regex\([^)]*"[^"]*\}|"[^"]*\}[^"]*".*toRegex'; then
  echo "Escape the } in this pattern as \\}: Android crashes on a bare one."
  exit 1
fi
if command -v blood >/dev/null 2>&1; then
  blood run scripts/check-comments.blood
else
  echo "check-comments skipped: blood is not installed"
fi
./gradlew :northstar:testDebugUnitTest :app:testDebugUnitTest :app:assembleRelease "$@"
echo "App: app/build/outputs/apk/release/app-release.apk"
