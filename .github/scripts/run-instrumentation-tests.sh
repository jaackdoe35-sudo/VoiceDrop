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

  # Capture device/test-process state alongside logcat when an emulator test
  # fails or times out. These diagnostics help separate runner hangs from app faults.
  adb shell dumpsys activity lastanr > build/verification/last-anr.txt 2>&1 || true
  adb shell dumpsys meminfo com.jaackdoe.voicedrop > build/verification/app-meminfo.txt 2>&1 || true
  adb shell dumpsys activity processes > build/verification/activity-processes.txt 2>&1 || true

  exit "$test_exit"
fi
