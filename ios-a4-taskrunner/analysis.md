### 4 · Sync vs async (iOS)

Probe tests: 6 (0 failed) · Thread Sanitizer run: 1 unit tests

**Tool self-check** (deliberate 300 ms stall, retain cycle and data race injected by `runToolSelfCheck`): hang watchdog ✅ detected · deallocation check ✅ detected · leaks ✅ detected · thread sanitizer ✅ detected

**UI hangs (main-thread watchdog, 20 ms pings, while driving the real screen)**

| Step | Duration | Worst main-thread stall | Stalls > 250 ms | Result line |
|---|---|---|---|---|
| ASYNC_AWAIT | 1220 ms | 11 ms | 0 | [total=1203 ticks=12 expected=12 responsive=true threads=1 cancelled=0 failed=0] |
| ASYNC_THREADS | 1217 ms | 1 ms | 0 | [total=1205 ticks=12 expected=12 responsive=true threads=4 cancelled=0 failed=0] |
| SYNC_BACKGROUND | 3646 ms | 18 ms | 0 | [total=3620 ticks=36 expected=36 responsive=true threads=1 cancelled=0 failed=0] |
| DEPENDENCIES | 1966 ms | 14 ms | 0 | [total=1922 ticks=20 expected=19 responsive=true threads=1 cancelled=0 failed=0] |
| TIMEOUT | 975 ms | 4 ms | 0 | [total=927 ticks=9 expected=9 responsive=true threads=1 cancelled=2 failed=0] |
| FAILURE | 557 ms | 4 ms | 0 | [total=505 ticks=5 expected=5 responsive=true threads=1 cancelled=3 failed=1] |
| RACE | 559 ms | 30 ms | 0 | [total=541 ticks=5 expected=5 responsive=true threads=4 cancelled=0 failed=0] |
| SYNC_MAIN | 3612 ms | ❌ 3617 ms | 1 | [total=3611 ticks=0 expected=36 responsive=false threads=1 cancelled=0 failed=0] |

**Memory**

- deallocation checks: ✅ MainViewController after a run, ✅ TaskEngine
- `leaks` on the live process: **0 leak root(s) from the app** (0 bytes) · total reported incl. self-check: 2 blocks
- `vmmap`: physical footprint 42.1M (peak 49.4M) · resident 169 → 165 MB during the probe · threads 8 → 9
- `heap` largest allocations: CFString ×6289 (1426 KB), CFString ×21048 (1397 KB), NSMutableDictionary ×1557 (732 KB), Class.methodCache._buckets ×1828 (567 KB), malloc ×1 (528 KB)

**Concurrency (Thread Sanitizer, Main Thread Checker)**

- ❌ Swift access race in `closure #1 @Sendable (Swift.Int) -> () in closure #1 @Sendable () -> () in closure #1 (Swift.CheckedContinuation<(), Swift.Never>) -> () in TaskRunner.TaskEngin` (reported 1×)

**XCTest metrics**

- `test3_xctestMetrics` Memory Physical, kB: **10.923** (±187.083 %)
- `test3_xctestMetrics` CPU Cycles, kC: **0.0** (±0.0 %)
- `test3_xctestMetrics` Clock Monotonic Time, s: **1.193** (±0.439 %)
- `test3_xctestMetrics` CPU Time, s: **0.025** (±49.396 %)
- `test3_xctestMetrics` CPU Instructions Retired, kI: **0.0** (±0.0 %)
- `test3_xctestMetrics` Memory Peak Physical, kB: **42878.699** (±0.018 %)
- `testLaunchPerformance` Duration (AppLaunch), s: **1.071** (±3.109 %)

**Instruments Time Profiler, attached to the app during the probe**

- 2406 samples · by thread: Main Thread 1204, TaskRunner 1168, perf-watchdog 34
- main-thread hottest leaf functions: `__thread_stack_pcs` 92, `uniquing_table_stack_retain_internal` 90, `objc_msgSend` 52, `kevent_qos` 35, `mach_msg2_trap` 28, `pthread_stack_frame_decode_np` 26
- Instruments **Hangs** detected: 3: 00:13.996.423 · 3.62 s · Severe Hang; 00:21.345.601 · 3.61 s · Severe Hang; 00:29.797.567 · 763.55 ms · Hang

