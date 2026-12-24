#!/bin/sh
# Everything Weave 2.0 must pass: compile with no warnings, the tests, and the release app.
set -e
cd "$(dirname "$0")/.."
./gradlew -p v2 :weave:testDebugUnitTest :app:assembleRelease "$@"
echo "App: v2/app/build/outputs/apk/release/app-release.apk"
