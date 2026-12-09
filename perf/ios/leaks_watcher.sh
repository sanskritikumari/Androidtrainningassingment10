#!/usr/bin/env bash
# Waits for the probe test to publish its pid, then inspects the LIVE simulator process from macOS
# with Apple's memory tools, and tells the test to continue.   usage: leaks_watcher.sh <handshake dir> <out dir>
DIR="$1"; OUT="$2"
for _ in $(seq 1 1800); do
  if [ -f "$DIR/leaks-request" ]; then
    PID=$(cat "$DIR/leaks-request")
    echo "inspecting pid $PID"
    leaks "$PID" > "$OUT/leaks.txt" 2>&1; echo "leaks exit code: $?" >> "$OUT/leaks.txt"
    heap -sortBySize "$PID" > "$OUT/heap.txt" 2>&1 || heap "$PID" > "$OUT/heap.txt" 2>&1 || true
    vmmap --summary "$PID" > "$OUT/vmmap.txt" 2>&1 || true
    touch "$DIR/leaks-done"
    exit 0
  fi
  sleep 1
done
echo "no leaks request arrived" > "$OUT/leaks.txt"
