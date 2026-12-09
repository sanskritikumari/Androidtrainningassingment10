#!/usr/bin/env python3
"""Turn one iOS app's raw tool output into a markdown section + JSON summary row.

usage: analyze_ios.py <label> <out dir>
  out dir: probe.log, leaks.txt, heap.txt, vmmap.txt, tsan.log, timeprofile.xml, hangs.xml, timeprofile-toc.xml
"""
import json, os, re, sys
import xml.etree.ElementTree as ET
from collections import Counter

label, d = sys.argv[1], sys.argv[2]
read = lambda n: open(os.path.join(d, n), errors="ignore").read() if os.path.exists(os.path.join(d, n)) else ""

probe_log, leaks_txt, heap_txt, vmmap_txt, tsan_log = map(read, ["probe.log", "leaks.txt", "heap.txt", "vmmap.txt", "tsan.log"])

# ------------------------------------------------------------------ probe report (hangs, deallocation, memory, threads)
report = {}
m = re.search(r"PERF_REPORT_JSON (\{.*\})", probe_log)
if m:
    report = json.loads(m.group(1))
elif os.path.exists(os.path.join(d, "handshake", "probe-report.json")):
    report = json.load(open(os.path.join(d, "handshake", "probe-report.json")))
probe_cases = re.findall(r"Test Case '-\[\w+\.(\w+) (\w+)\]' (passed|failed)", probe_log)

# XCTest metrics: "... measured [Clock Monotonic Time, s] average: 1.234, relative standard deviation: 2.3%, values: [...]"
metrics = []
for test, metric, avg, rsd in re.findall(
        r"Test Case '-\[\w+\.\w+ (\w+)\]' measured \[([^\]]+)\] average: ([\d.]+), relative standard deviation: ([\d.]+)%", probe_log):
    metrics.append((test, metric, float(avg), float(rsd)))
metrics = list(dict.fromkeys(metrics))

# ------------------------------------------------------------------ leaks / heap / vmmap
leak_count = leak_bytes = None
mm = re.search(r"Process \d+: (\d+) leaks? for (\d+) total leaked bytes", leaks_txt)
if mm: leak_count, leak_bytes = int(mm.group(1)), int(mm.group(2))
roots = re.findall(r"^\s*\d+ \((\d+) bytes\) (ROOT LEAK|ROOT CYCLE): (.*)$", leaks_txt, re.M)
self_roots = [r for r in roots if "PerfDeliberate" in r[2]]
app_roots = [r for r in roots if r not in self_roots]
leak_types = Counter(re.sub(r" 0x[0-9a-f]+.*", "", r[2]).strip("<>[] ") for r in app_roots)
cycles = sum(1 for r in app_roots if r[1] == "ROOT CYCLE")
self_leak_found = bool(self_roots) or "PerfDeliberateCycle" in leaks_txt
footprint = re.search(r"Physical footprint:\s+(\S+)", vmmap_txt)
footprint_peak = re.search(r"Physical footprint \(peak\):\s+(\S+)", vmmap_txt)
heap_total = re.search(r"All zones?: ([\d,]+) nodes? \(([\d,]+) bytes\)", heap_txt) or re.search(r"Process \d+: ([\d,]+) nodes malloced for ([\d,]+) KB", heap_txt)
heap_top = []
for line in heap_txt.splitlines():
    mt = re.match(r"\s+(\d+)\s+(\d+)\s+([\d.]+)\s+(\S+)\s+(.*)$", line)          # COUNT BYTES AVG CLASS_NAME TYPE BINARY
    if mt and len(heap_top) < 8: heap_top.append((mt.group(4), int(mt.group(1)), int(mt.group(2))))

# ------------------------------------------------------------------ Thread Sanitizer + Main Thread Checker
def short_fn(fn):
    fn = re.sub(r"\+0x[0-9a-f]+$", "", fn.strip())
    return fn[:160]
tsan_all = Counter()
for kind, where, fn in re.findall(r"SUMMARY: ThreadSanitizer: ([\w ]+?) \((.*?)\) in (.+)", tsan_log):
    tsan_all[(kind, short_fn(fn))] += 1
for kind, where, fn in re.findall(r"SUMMARY: ThreadSanitizer: ([\w ]+?) (\S+:\d+(?::\d+)?) in (.+)", tsan_log):
    tsan_all[(kind, short_fn(fn) + f" ({os.path.basename(where)})")] += 1
self_races = {k: v for k, v in tsan_all.items() if "PerfDeliberate" in k[1] or "runToolSelfCheck" in k[1]}
races = {k: v for k, v in tsan_all.items() if k not in self_races}
race_warnings = len(re.findall(r"WARNING: ThreadSanitizer: (?:data race|Swift access race)", tsan_log))
other_tsan = Counter(k for k in re.findall(r"WARNING: ThreadSanitizer: ([\w -]+?) \(pid", tsan_log) if k not in ("data race", "Swift access race"))
mtc = Counter(re.findall(r"Main Thread Checker: UI API called on a background thread: (\S+ \S+?\])", tsan_log))
tsan_exec = re.findall(r"Executed (\d+) tests?, with (\d+) failures?", tsan_log)
tsan_tests = max((int(a) for a, _ in tsan_exec), default=0)

# ------------------------------------------------------------------ Instruments Time Profiler
tp = {}
tpx = os.path.join(d, "timeprofile.xml")
if os.path.exists(tpx) and os.path.getsize(tpx) > 200:
    try:
        root = ET.parse(tpx).getroot()
        ids = {}
        for el in root.iter():
            if el.get("id"): ids[el.get("id")] = el
        res = lambda el: ids.get(el.get("ref"), el) if el is not None and el.get("ref") else el
        threads, leaf_main, samples = Counter(), Counter(), 0
        for row in root.iter("row"):
            samples += 1
            th = res(row.find("thread"))
            tname = th.get("fmt", "?") if th is not None else "?"
            tname = re.sub(r"\s*0x[0-9a-f]+.*", "", tname)
            threads[tname] += 1
            bt = res(row.find("backtrace"))
            if bt is not None and "Main Thread" in tname:
                fr = bt.find("frame")
                fr = res(fr)
                if fr is not None: leaf_main[fr.get("name", "?")] += 1
        tp = {"samples": samples, "threads": threads.most_common(6), "main_top": leaf_main.most_common(6)}
    except Exception as e:
        tp = {"error": f"{type(e).__name__}: {e}"}
hangs_found, hang_rows = None, []
hx = os.path.join(d, "hangs.xml")
if os.path.exists(hx) and os.path.getsize(hx) > 100:
    try:
        hroot = ET.parse(hx).getroot()
        hids = {el.get("id"): el for el in hroot.iter() if el.get("id")}
        rows = list(hroot.iter("row")); hangs_found = len(rows)
        for row in rows[:10]:
            vals = []
            for ch in row:
                ch = hids.get(ch.get("ref"), ch) if ch.get("ref") else ch
                if ch.tag in ("duration", "hang-type", "start-time") and ch.get("fmt"): vals.append(ch.get("fmt"))
            hang_rows.append(" · ".join(vals))
    except Exception:
        pass

# ------------------------------------------------------------------ summary + markdown
self_steps = [x for x in report.get("steps", []) if x["name"].startswith("self-check")]
self_deallocs = [x for x in report.get("deallocations", []) if x["object"].startswith("self-check")]
steps = [x for x in report.get("steps", []) if x not in self_steps]
deallocs = [x for x in report.get("deallocations", []) if x not in self_deallocs]
probes_ok = {
    "hang watchdog": any(x["hang"]["over250ms"] for x in self_steps),
    "deallocation check": any(not x["deallocated"] for x in self_deallocs),
    "leaks": self_leak_found,
    "thread sanitizer": bool(self_races),
}
worst = max(steps, key=lambda s: s["hang"]["maxMs"], default=None)
launch = next((m for m in metrics if "AppLaunch" in m[1]), None)
summary = {
    "label": label,
    "probe_tests": len(probe_cases), "probe_failed": sum(1 for c in probe_cases if c[2] == "failed"),
    "steps": len(steps), "hang_steps": sum(1 for s in steps if s["hang"]["over250ms"] > 0),
    "worst_hang_ms": worst["hang"]["maxMs"] if worst else 0, "worst_hang_step": worst["name"] if worst else "",
    "not_freed": [x["object"] for x in deallocs if not x["deallocated"]], "dealloc_checks": len(deallocs),
    "leaks": None if leak_count is None else len(app_roots), "leaked_bytes": None if leak_count is None else sum(int(r[0]) for r in app_roots),
    "leaks_total_reported": leak_count, "cycles": cycles, "self_check": probes_ok,
    "instruments_hangs": hangs_found,
    "footprint": footprint.group(1) if footprint else "-",
    "races": len(races), "race_warnings": race_warnings, "self_races": len(self_races), "mtc": sum(mtc.values()), "tsan_tests": tsan_tests,
    "launch_s": launch[2] if launch else None,
    "rss_start": report.get("residentMBStart"), "rss_end": report.get("residentMBEnd"),
    "threads_start": report.get("threadsStart"), "threads_end": report.get("threadsEnd"),
}
json.dump({"summary": summary, "timeprofile": tp, "metrics": metrics}, open(os.path.join(d, "summary.json"), "w"), indent=2)

L = []; w = L.append
w(f"### {label}\n")
w(f"Probe tests: {len(probe_cases)} ({summary['probe_failed']} failed) · Thread Sanitizer run: {tsan_tests} unit tests\n")
w("**Tool self-check** (deliberate 300 ms stall, retain cycle and data race injected by `runToolSelfCheck`): "
  + " · ".join(f"{k} {'✅ detected' if v else '❌ NOT detected'}" for k, v in probes_ok.items()) + "\n")
w("**UI hangs (main-thread watchdog, 20 ms pings, while driving the real screen)**\n")
w("| Step | Duration | Worst main-thread stall | Stalls > 250 ms | Result line |\n|---|---|---|---|---|")
for s in steps:
    h = s["hang"]
    flag = "❌ " if h["over250ms"] else ""
    w(f"| {s['name']} | {s['ms']} ms | {flag}{h['maxMs']} ms | {h['over250ms']} | {s.get('note', '')[:90]} |")
w("")
w("**Memory**\n")
w(f"- deallocation checks: " + (", ".join(f"{'✅' if x['deallocated'] else '❌'} {x['object']}" for x in deallocs) or "none"))
if leak_count is None:
    w(f"- `leaks`: no result ({leaks_txt.strip().splitlines()[-1] if leaks_txt.strip() else 'not run'})")
else:
    w(f"- `leaks` on the live process: **{len(app_roots)} leak root(s) from the app** ({sum(int(r[0]) for r in app_roots)} bytes)"
      + (f", {cycles} retain cycle(s)" if cycles else "")
      + (" · " + ", ".join(f"{k} ×{v}" for k, v in leak_types.most_common(6)) if leak_types else "")
      + f" · total reported incl. self-check: {leak_count} blocks")
w(f"- `vmmap`: physical footprint {summary['footprint']}" + (f" (peak {footprint_peak.group(1)})" if footprint_peak else "")
  + f" · resident {report.get('residentMBStart', 0):.0f} → {report.get('residentMBEnd', 0):.0f} MB during the probe"
  + f" · threads {report.get('threadsStart')} → {report.get('threadsEnd')}")
if heap_top:
    w("- `heap` largest allocations: " + ", ".join(f"{n} ×{c} ({b // 1024} KB)" for n, c, b in heap_top[:5]))
w("")
w("**Concurrency (Thread Sanitizer, Main Thread Checker)**\n")
if races:
    for (kind, fn), n in sorted(races.items(), key=lambda kv: -kv[1])[:8]:
        w(f"- ❌ {kind} in `{fn}` (reported {n}×)")
else:
    w("- ✅ no data races reported" if tsan_log else "- TSan did not run")
for k, v in other_tsan.items(): w(f"- ⚠️ TSan: {k} ×{v}")
for k, v in mtc.most_common(5): w(f"- ❌ Main Thread Checker: `{k}` from a background thread ×{v}")
w("")
w("**XCTest metrics**\n")
for test, metric, avg, rsd in metrics:
    w(f"- `{test}` {metric}: **{avg}** (±{rsd} %)")
if not metrics: w("- none parsed")
w("")
w("**Instruments Time Profiler, attached to the app during the probe**\n")
if tp and "error" not in tp:
    w(f"- {tp['samples']} samples · by thread: " + ", ".join(f"{n} {c}" for n, c in tp["threads"]))
    w(f"- main-thread hottest leaf functions: " + ", ".join(f"`{n}` {c}" for n, c in tp["main_top"]))
elif tp:
    w(f"- export could not be parsed: {tp['error']}")
else:
    w("- no time-profile data exported")
if hangs_found is not None:
    w(f"- Instruments **Hangs** detected: {hangs_found}" + ("" if not hang_rows else ": " + "; ".join(hang_rows[:6])))
w("")
open(os.path.join(d, "analysis.md"), "w").write("\n".join(L) + "\n")
print("\n".join(L))
