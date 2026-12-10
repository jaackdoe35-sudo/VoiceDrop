#!/usr/bin/env bash
set -uo pipefail

mkdir -p build/verification

timeout --signal=TERM --kill-after=30s 12m ./gradlew --no-daemon --console=plain --stacktrace connectedDebugAndroidTest
test_exit=$?

if [ "$test_exit" -ne 0 ]; then
  adb logcat -d -v threadtime > build/verification/emulator-logcat.txt 2>&1 || true

  if [ -d app/build/outputs/androidTest-results/connected ]; then
    find app/build/outputs/androidTest-results/connected -type f -name '*.xml' -print -exec cat {} \; \
      > build/verification/instrumentation-test-results.txt 2>&1 || true
  else
    echo "Instrumentation result directory was not created." \
      > build/verification/instrumentation-test-results.txt
  fi

  if [ -f build/verification/emulator-logcat.txt ]; then
    grep -E 'AndroidJUnitRunner|FAILURES|INSTRUMENTATION_FAILED|FATAL EXCEPTION|voicedrop' \
      build/verification/emulator-logcat.txt | tail -n 300 \
      > build/verification/emulator-failure-summary.txt || true
  fi

  exit "$test_exit"
fi
