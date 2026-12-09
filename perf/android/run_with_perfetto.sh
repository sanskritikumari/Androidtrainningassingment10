#!/usr/bin/env bash
# Runs one app's instrumented tests with the perf probes, while Perfetto records a system trace.
# usage: run_with_perfetto.sh <gradle test task> <output dir>      (run from the app's folder)
set -u
TASK="$1"; OUT="$2"; HERE="$(cd "$(dirname "$0")" && pwd)"
mkdir -p "$OUT"
adb root >/dev/null 2>&1 && sleep 3; adb wait-for-device
adb shell setprop persist.traced.enable 1 >/dev/null 2>&1 || true
adb shell rm -f /data/misc/perfetto-traces/perf.pftrace
# Perfetto reads the config from stdin (Android 10/11 cannot read it from /data/local/tmp)
adb shell perfetto --txt -c - -o /data/misc/perfetto-traces/perf.pftrace < "$HERE/perfetto.pbtx" > "$OUT/perfetto.log" 2>&1 &
PERFETTO=$!
sleep 4
./gradlew "$TASK" --init-script "$HERE/perf.init.gradle" --stacktrace
RC=$?
adb shell killall -INT perfetto >/dev/null 2>&1 || adb shell pkill -INT perfetto >/dev/null 2>&1 || true
sleep 8; kill $PERFETTO >/dev/null 2>&1 || true
adb pull /data/misc/perfetto-traces/perf.pftrace "$OUT/trace.pftrace" || echo "no trace pulled"
ls -la "$OUT"
exit $RC
