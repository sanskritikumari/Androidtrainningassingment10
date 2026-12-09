#!/usr/bin/env bash
# Host-side helper for the iOS probe (runs on macOS next to the simulator).
#  1. when the probe announces its pid: attach Instruments (Time Profiler incl. Hangs) to the live app
#  2. when the probe asks for it: stop Instruments, then run leaks / heap / vmmap on the live process
# usage: leaks_watcher.sh <handshake dir> <out dir>
DIR="$1"; OUT="$2"; XCT=""
for _ in $(seq 1 2400); do
  if [ -z "$XCT" ] && [ -f "$DIR/started" ]; then
    PID=$(cat "$DIR/started")
    xcrun xctrace record --template "Time Profiler" --device "$SIM_UDID" --attach "$PID" \
      --time-limit 600s --output "$OUT/timeprofile.trace" > "$OUT/xctrace.log" 2>&1 &
    XCT=$!
    echo "xctrace attached to $PID (job $XCT)"
  fi
  if [ -f "$DIR/leaks-request" ]; then
    PID=$(cat "$DIR/leaks-request")
    if [ -n "$XCT" ]; then
      kill -INT "$XCT" 2>/dev/null
      for _ in $(seq 1 90); do kill -0 "$XCT" 2>/dev/null || break; sleep 1; done
    fi
    leaks "$PID" > "$OUT/leaks.txt" 2>&1; echo "leaks exit code: $?" >> "$OUT/leaks.txt"
    heap -sortBySize "$PID" > "$OUT/heap.txt" 2>&1 || heap "$PID" > "$OUT/heap.txt" 2>&1 || true
    vmmap --summary "$PID" > "$OUT/vmmap.txt" 2>&1 || true
    touch "$DIR/leaks-done"
    exit 0
  fi
  sleep 0.5
done
echo "no leaks request arrived" > "$OUT/leaks.txt"
