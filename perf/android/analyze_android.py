#!/usr/bin/env python3
"""Turn one Android app's raw measurements into a markdown section + a JSON summary row.

usage: analyze_android.py <label> <package> <results dir>
  results dir contains: perf-results.json (PerfRunListener), trace.pftrace (Perfetto), test XML files
"""
import glob, json, os, re, sys, statistics
import xml.etree.ElementTree as ET
from collections import Counter

label, pkg, rdir = sys.argv[1], sys.argv[2], sys.argv[3]
out_md, out_json = os.path.join(rdir, "analysis.md"), os.path.join(rdir, "summary.json")


def pct(values, p):
    if not values: return 0
    s = sorted(values); return s[min(len(s) - 1, int(round(p / 100 * (len(s) - 1))))]


# ------------------------------------------------------------------ listener results
perf = {}
files = glob.glob(os.path.join(rdir, "**", "perf-results.json"), recursive=True)
if files:
    perf = json.load(open(files[0]))

# ------------------------------------------------------------------ test XML
tests = fails = 0
for f in glob.glob(os.path.join(rdir, "**", "TEST-*.xml"), recursive=True):
    r = ET.parse(f).getroot()
    tests += int(r.get("tests", 0)); fails += int(r.get("failures", 0)) + int(r.get("errors", 0))

# ------------------------------------------------------------------ Perfetto trace
trace = {}
tpath = os.path.join(rdir, "trace.pftrace")
if os.path.exists(tpath) and os.path.getsize(tpath) > 1000:
    try:
        from perfetto.trace_processor import TraceProcessor
        tp = TraceProcessor(trace=tpath)
        q = lambda sql: list(tp.query(sql))
        procs = q(f"SELECT upid, pid, name FROM process WHERE name = '{pkg}' OR name LIKE '{pkg}:%'")
        upids = ",".join(str(p.upid) for p in procs) or "-1"
        mains = q(f"SELECT utid FROM thread t JOIN process p USING(upid) WHERE p.upid IN ({upids}) AND t.tid = p.pid")
        main_utids = ",".join(str(m.utid) for m in mains) or "-1"
        frames = [r.dur / 1e6 for r in q(f"""
            SELECT s.dur FROM slice s JOIN thread_track tt ON s.track_id = tt.id
            WHERE tt.utid IN ({main_utids}) AND s.name LIKE 'Choreographer#doFrame%'""")]
        longest = [(r.name, r.dur / 1e6) for r in q(f"""
            SELECT s.name, s.dur FROM slice s JOIN thread_track tt ON s.track_id = tt.id
            WHERE tt.utid IN ({main_utids}) AND s.depth = 0 AND s.name NOT LIKE 'Espresso%' ORDER BY s.dur DESC LIMIT 8""")]
        states = {r.state: r.d / 1e6 for r in q(f"""
            SELECT state, SUM(dur) AS d FROM thread_state WHERE utid IN ({main_utids}) GROUP BY state""")}
        threads = [(r.name or "?", r.cpu / 1e6) for r in q(f"""
            SELECT t.name, SUM(s.dur) AS cpu FROM sched s JOIN thread t USING(utid)
            WHERE t.upid IN ({upids}) GROUP BY s.utid ORDER BY cpu DESC""")]
        # Real parallelism: how many of the app's threads were ON a CPU at the same time
        events = []
        for r in q(f"SELECT s.ts, s.dur FROM sched s JOIN thread t USING(utid) WHERE t.upid IN ({upids}) AND s.dur > 0"):
            events += [(r.ts, 1), (r.ts + r.dur, -1)]
        events.sort()
        running = peak = 0; last = None; busy = multi = 0
        for ts, d in events:
            if last is not None and running > 0:
                busy += ts - last
                if running > 1: multi += ts - last
            running += d; peak = max(peak, running); last = ts
        cpus = q("SELECT COUNT(DISTINCT cpu) AS n FROM sched")[0].n
        total_cpu = sum(c for _, c in threads)
        trace = {
            "processes": len(procs),
            "frames": len(frames),
            "frames_over_16ms": sum(f > 16.7 for f in frames),
            "frames_over_33ms": sum(f > 33.3 for f in frames),
            "frames_over_700ms": sum(f > 700 for f in frames),
            "frame_p50": round(pct(frames, 50), 1), "frame_p90": round(pct(frames, 90), 1),
            "frame_p99": round(pct(frames, 99), 1), "frame_max": round(max(frames), 1) if frames else 0,
            "longest_main_slices": [(n, round(d, 1)) for n, d in longest],
            "main_thread_states_ms": {k: round(v) for k, v in sorted(states.items(), key=lambda kv: -kv[1])},
            "threads_seen": len(threads),
            "top_threads_cpu_ms": [(n, round(c)) for n, c in threads[:10]],
            "app_cpu_ms": round(total_cpu),
            "peak_parallel_threads": peak,
            "time_with_2plus_threads_running_pct": round(100 * multi / busy, 1) if busy else 0,
            "cpus": cpus,
        }
        tp.close()
    except Exception as e:  # keep going: the rest of the report is still useful
        trace = {"error": f"{type(e).__name__}: {e}"}

# ------------------------------------------------------------------ derive the summary row
SELF = "PerfToolSelfCheckTest"
all_leaks = perf.get("leaks", [])
self_leak = [l for l in all_leaks if "PerfDeliberateLeak" in l.get("path", "") + l.get("description", "") or SELF in l.get("test", "")]
leaks = [l for l in all_leaks if l not in self_leak]
app_leaks = [l for l in leaks if l["kind"] == "application"]
lib_leaks = [l for l in leaks if l["kind"] == "library"]
sm_all = perf.get("strictMode", [])
self_sm = [v for v in sm_all if SELF in v["source"] or SELF in v["test"]]
def is_test_source(src):
    return src.startswith("test ") or "androidx.test." in src or re.search(r"\b\w+Test[$.]", src) is not None
test_sm = [v for v in sm_all if v not in self_sm and is_test_source(v["source"])]
sm = [v for v in sm_all if v not in self_sm and v not in test_sm]           # what the APP (or its libraries) did
sm_main = [v for v in sm if v["policy"] == "main-thread"]
sm_vm = [v for v in sm if v["policy"] == "vm"]
ml = perf.get("mainLooper", {})
b = dict(ml.get("buckets", {}))
self_hang = [m for m in ml.get("longest", []) if SELF in m["test"]]
if self_hang:                                                                # do not count the deliberate 300 ms stall
    for k in ("over16ms", "over100ms", "over250ms"):
        b[k] = max(0, b.get(k, 0) - 1)
esp = ml.get("espresso", {})
self_tests = sum(1 for t in perf.get("tests", []) if SELF in t["test"])
probes_ok = {"leak": bool(self_leak), "strictmode": bool(self_sm), "hang": bool(self_hang)}
gfx = perf.get("gfxinfo", {})
mem = perf.get("meminfo", {})
t_start, t_end = perf.get("threadsAtStart", {}), perf.get("threadsAtEnd", {})
growth = {k: t_end.get(k, 0) - t_start.get(k, 0) for k in set(t_start) | set(t_end) if t_end.get(k, 0) - t_start.get(k, 0) != 0}
longest_msgs = [m for m in ml.get("longest", []) if SELF not in m["test"]]

summary = {
    "label": label, "package": pkg, "tests": tests - self_tests, "failed": fails,
    "self_check": probes_ok, "strict_test_code": len(test_sm),
    "espresso_max_ms": esp.get("maxMs", 0),
    "trace_frames_over_700": trace.get("frames_over_700ms", "-"),
    "leak_checks": len(perf.get("leakChecks", [])),
    "app_leaks": len({l["signature"] for l in app_leaks}), "library_leaks": len({l["signature"] for l in lib_leaks}),
    "strict_main": len(sm_main), "strict_vm": len(sm_vm),
    "main_over_250ms": b.get("over250ms", 0), "main_over_700ms": b.get("over700ms", 0), "main_over_5s": b.get("over5s", 0),
    "longest_main_ms": longest_msgs[0]["ms"] if longest_msgs else 0,
    "longest_main_test": longest_msgs[0]["test"] if longest_msgs else "",
    "janky_frames": gfx.get("Janky frames", "-"), "frames": gfx.get("Total frames rendered", "-"),
    "gfx_p90": gfx.get("90th percentile", "-"),
    "pss_mb": round(mem.get("totalPssKb", 0) / 1024, 1), "activities_left": mem.get("activities", "-"),
    "threads_start": sum(t_start.values()), "threads_end": sum(t_end.values()),
    "trace_frames_over_16": trace.get("frames_over_16ms", "-"), "trace_frames": trace.get("frames", "-"),
    "peak_parallel": trace.get("peak_parallel_threads", "-"),
    "trace_ok": "error" not in trace and bool(trace),
}
json.dump({"summary": summary, "trace": trace}, open(out_json, "w"), indent=2)

# ------------------------------------------------------------------ markdown section
L = []
w = L.append
w(f"### {label} (`{pkg}`)\n")
w(f"Tests driven: **{tests}** ({fails} failed) · run time {perf.get('runMs', 0) / 1000:.0f} s · {perf.get('device', '')}\n")

w("**Tool self-check** (deliberate leak, main-thread disk write and 300 ms stall injected by `PerfToolSelfCheckTest`): "
  + " · ".join(f"{k} {'✅ detected' if v else '❌ NOT detected'}" for k, v in probes_ok.items()) + "\n")
w("**Leaks (LeakCanary, checked after each test)**\n")
if not perf:
    w("- no listener results\n")
elif not leaks:
    w(f"- ✅ no retained objects in {len(perf.get('leakChecks', []))} checks\n")
else:
    for sig, items in {l["signature"]: [x for x in leaks if x["signature"] == l["signature"]] for l in leaks}.items():
        x = items[0]
        w(f"- {'❌ APP' if x['kind'] == 'application' else '⚠️ library'} leak: **{x['description']}** "
          f"(seen in {len(items)} test(s), first: `{x['test']}`, retained {x['retainedBytes']} B)")
        w("  ```\n" + "\n".join("  " + s for s in x["path"].splitlines()[:12]) + "\n  ```")
    w("")
failed_checks = [c for c in perf.get("leakChecks", []) if c["result"].startswith("check failed")]
if failed_checks:
    w(f"- note: {len(failed_checks)} leak check(s) could not run: `{failed_checks[0]['result']}`\n")

w("**StrictMode** (violations caused by the app or its libraries; test code and the self-check are listed separately)\n")
if test_sm:
    w(f"- (not counted) {len(test_sm)} violation(s) caused by test code / test infrastructure, e.g. {test_sm[0]['type']} in {test_sm[0]['source']}")
if not sm:
    w("- ✅ no violations by the app\n")
else:
    for (pol, typ, src), n in Counter((v["policy"], v["type"], v["source"]) for v in sm).most_common(12):
        w(f"- {pol} · `{typ}` × {n} · {src}")
    w("")

w("**Main thread (every Looper message timed)**\n")
w(f"- {ml.get('messages', 0)} messages, busy {ml.get('busyMs', 0) / 1000:.1f} s · >100 ms: {b.get('over100ms', 0)} · "
  f">250 ms: {b.get('over250ms', 0)} · >700 ms (frozen): {b.get('over700ms', 0)} · >5 s (ANR level): {b.get('over5s', 0)}")
for m in longest_msgs[:6]:
    w(f"  - {m['ms']} ms in `{m['test']}`: {m['message']}")
if esp.get("messages"):
    w(f"- (not counted above) {esp['messages']} Espresso actions ran on the main thread, longest {esp.get('maxMs')} ms: "
      "Espresso performs the action and then loops the main thread until the app is idle, so this includes app work")
w("")

w("**Frames (dumpsys gfxinfo, whole run)**\n")
w("- " + " · ".join(f"{k}: {v}" for k, v in gfx.items()) + "\n" if gfx else "- n/a\n")

if trace and "error" not in trace:
    w("**Perfetto system trace**\n")
    w(f"- main-thread frames (`Choreographer#doFrame`): {trace['frames']} · >16.7 ms: {trace['frames_over_16ms']} · "
      f">33 ms: {trace['frames_over_33ms']} · >700 ms: {trace['frames_over_700ms']} · p50 {trace['frame_p50']} ms · "
      f"p90 {trace['frame_p90']} ms · p99 {trace['frame_p99']} ms · max {trace['frame_max']} ms")
    w(f"- main thread time by state (ms): {trace['main_thread_states_ms']}")
    w(f"- longest main-thread slices: " + ", ".join(f"{n} {d} ms" for n, d in trace['longest_main_slices'][:5]))
    w(f"- concurrency: {trace['threads_seen']} app threads ran, peak **{trace['peak_parallel_threads']}** on a CPU at once "
      f"({trace['cpus']} CPUs), ≥2 running {trace['time_with_2plus_threads_running_pct']} % of busy time, app CPU {trace['app_cpu_ms'] / 1000:.1f} s")
    w(f"- busiest threads (CPU ms): " + ", ".join(f"{n} {c}" for n, c in trace['top_threads_cpu_ms'][:6]) + "\n")
elif trace:
    w(f"**Perfetto**: {trace['error']}\n")

w("**Memory and threads at the end**\n")
w(f"- PSS {summary['pss_mb']} MB · Java heap {mem.get('javaHeapKb', 0) // 1024} MB · native {mem.get('nativeHeapKb', 0) // 1024} MB · "
  f"Activities alive: {mem.get('activities', '-')} · Views: {mem.get('views', '-')} · AppContexts: {mem.get('appContexts', '-')}")
w(f"- threads: {summary['threads_start']} at start → {summary['threads_end']} at end"
  + (" · changes: " + ", ".join(f"{k} {'+' if v > 0 else ''}{v}" for k, v in sorted(growth.items(), key=lambda kv: -kv[1])[:8]) if growth else "") + "\n")
open(out_md, "w").write("\n".join(L) + "\n")
print("\n".join(L))
