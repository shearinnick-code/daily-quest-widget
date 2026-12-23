#!/bin/sh
# Runs the emulator test and prints the reason for any failure in the build log.
# RUNS repeats the test on a fresh install, to catch failures that come and go.
result=0
mkdir -p shots
for run in $(seq 1 "${RUNS:-1}"); do
  adb logcat -c
  gradle connectedDebugAndroidTest --rerun --quiet > gradle.txt 2>&1
  code=$?
  echo "RUN $run exit $code"
  adb logcat -d > "shots/logcat-$run.txt"
  adb pull /sdcard/Download "shots/run-$run" > /dev/null
  if [ "$code" -ne 0 ]; then
    result=1
    grep -v '^[[:space:]]*at org.gradle' gradle.txt | head -30
    grep -rhA 8 '<failure' app/build/outputs/androidTest-results/connected | head -30
    grep -E 'AndroidRuntime|GlanceAppWidget|WM-|ANR in|AppWidgetHost|AppWidgetService' "shots/logcat-$run.txt" | tail -50
  fi
done
exit $result
