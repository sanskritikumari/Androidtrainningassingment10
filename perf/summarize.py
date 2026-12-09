#!/usr/bin/env python3
"""Merge every app's summary.json + analysis.md into SUMMARY.md.   usage: summarize.py <downloaded dir> <out.md>"""
import glob, json, os, sys
root, out = sys.argv[1], sys.argv[2]
rows_a, rows_i, sections_a, sections_i = [], [], [], []
for f in sorted(glob.glob(os.path.join(root, "*", "*", "summary.json")) + glob.glob(os.path.join(root, "*", "summary.json"))):
    s = json.load(open(f))["summary"]
    md = open(os.path.join(os.path.dirname(f), "analysis.md")).read() if os.path.exists(os.path.join(os.path.dirname(f), "analysis.md")) else ""
    if "package" in s:
        rows_a.append(s); sections_a.append(md)
    else:
        rows_i.append(s); sections_i.append(md)
o = ["# Performance results\n"]
if rows_a:
    o.append("## Android (API 29 emulator, 4 cores): LeakCanary · StrictMode · main-Looper monitor · gfxinfo · meminfo · Perfetto\n")
    o.append("| App | Tests | App leaks | Library leaks | StrictMode main / VM | Main msgs >250 ms / >700 ms / >5 s | Longest main msg | Janky frames (gfxinfo) | Perfetto frames >16 ms | Peak parallel threads | Threads start→end | PSS |")
    o.append("|---|---|---|---|---|---|---|---|---|---|---|---|")
    for s in rows_a:
        o.append(f"| {s['label']} | {s['tests'] - s['failed']}/{s['tests']} | {s['app_leaks']} | {s['library_leaks']} | {s['strict_main']} / {s['strict_vm']} | "
                 f"{s['main_over_250ms']} / {s['main_over_700ms']} / {s['main_over_5s']} | {s['longest_main_ms']} ms | {s['janky_frames']} of {s['frames']} | "
                 f"{s['trace_frames_over_16']} of {s['trace_frames']} | {s['peak_parallel']} | {s['threads_start']}→{s['threads_end']} | {s['pss_mb']} MB |")
    o.append("")
if rows_i:
    o.append("## iOS (Simulator): hang watchdog · deallocation checks · leaks/heap/vmmap · Thread Sanitizer · Main Thread Checker · XCTest metrics · Instruments\n")
    o.append("| App | Probe tests | Steps with hangs >250 ms | Worst stall | Objects not freed | `leaks` | Data races (TSan) | Main Thread Checker | Launch time | Footprint |")
    o.append("|---|---|---|---|---|---|---|---|---|---|")
    for s in rows_i:
        leaks = "-" if s["leaks"] is None else f"{s['leaks']} ({s['leaked_bytes']} B)"
        o.append(f"| {s['label']} | {s['probe_tests'] - s['probe_failed']}/{s['probe_tests']} | {s['hang_steps']} of {s['steps']} | {s['worst_hang_ms']} ms ({s['worst_hang_step']}) | "
                 f"{len(s['not_freed'])} of {s['dealloc_checks']} | {leaks} | {s['races']} | {s['mtc']} | "
                 f"{'-' if s['launch_s'] is None else str(round(s['launch_s'], 3)) + ' s'} | {s['footprint']} |")
    o.append("")
o.append("---\n## Android details\n"); o += sections_a
o.append("---\n## iOS details\n"); o += sections_i
open(out, "w").write("\n".join(o) + "\n")
print("\n".join(o[:40]))
