#!/usr/bin/env bash
# Runs every performance tool on one iOS app.
# usage: run_ios_perf.sh <app dir> <scheme> <unit test target> <ui test target> <bundle id> <out dir>
set -u
APP_DIR="$1"; SCHEME="$2"; UNIT="$3"; UI="$4"; BUNDLE="$5"; OUT="$6"
HERE="$(cd "$(dirname "$0")" && pwd)"
mkdir -p "$OUT/handshake"
cd "$APP_DIR"
xcodegen generate
DD="$RUNNER_TEMP/dd-$SCHEME"

echo "::group::1. Probes (hang watchdog, deallocation, XCTest metrics) + launch metric + leaks/heap/vmmap"
"$HERE/leaks_watcher.sh" "$OUT/handshake" "$OUT" &
WATCHER=$!
TEST_RUNNER_PERF_DIR="$OUT/handshake" TEST_RUNNER_MallocStackLogging=1 \
xcodebuild test -scheme "$SCHEME" -destination "id=$SIM_UDID" -derivedDataPath "$DD" \
  -only-testing:"$UNIT/PerfProbeTests" -only-testing:"$UI/PerfLaunchUITests" \
  > "$OUT/probe.log" 2>&1
echo "probe run exit code: $?" | tee -a "$OUT/probe.log"
kill $WATCHER 2>/dev/null || true
grep -E "PERF_|measured \[|Test Case .*(passed|failed)|error:" "$OUT/probe.log" | head -80
echo "::endgroup::"

echo "::group::2. Instruments (xctrace) Time Profiler: 12 s from launch"
APP_PATH="$DD/Build/Products/Debug-iphonesimulator/$SCHEME.app"
xcrun simctl install "$SIM_UDID" "$APP_PATH" || true
xcrun xctrace record --template "Time Profiler" --device "$SIM_UDID" --time-limit 12s \
  --output "$OUT/timeprofile.trace" --launch -- "$APP_PATH" > "$OUT/xctrace.log" 2>&1 || echo "xctrace record failed" >> "$OUT/xctrace.log"
if [ -d "$OUT/timeprofile.trace" ]; then
  xcrun xctrace export --input "$OUT/timeprofile.trace" --toc > "$OUT/timeprofile-toc.xml" 2>>"$OUT/xctrace.log" || true
  xcrun xctrace export --input "$OUT/timeprofile.trace" \
    --xpath '/trace-toc/run[@number="1"]/data/table[@schema="time-profile"]' > "$OUT/timeprofile.xml" 2>>"$OUT/xctrace.log" || true
  xcrun xctrace export --input "$OUT/timeprofile.trace" \
    --xpath '/trace-toc/run[@number="1"]/data/table[@schema="potential-hangs"]' > "$OUT/hangs.xml" 2>>"$OUT/xctrace.log" || true
fi
tail -5 "$OUT/xctrace.log"; ls -la "$OUT"
echo "::endgroup::"

echo "::group::3. Thread Sanitizer + Main Thread Checker over ALL unit tests"
xcodebuild test -scheme "$SCHEME" -destination "id=$SIM_UDID" -derivedDataPath "$DD-tsan" \
  -enableThreadSanitizer YES -only-testing:"$UNIT" > "$OUT/tsan.log" 2>&1
echo "tsan run exit code: $?" | tee -a "$OUT/tsan.log"
grep -E "SUMMARY: ThreadSanitizer|Main Thread Checker:|Executed .* tests" "$OUT/tsan.log" | sort | uniq -c | head -40
echo "::endgroup::"
rm -rf "$OUT/timeprofile.trace"     # large; the exported XML is kept
exit 0
