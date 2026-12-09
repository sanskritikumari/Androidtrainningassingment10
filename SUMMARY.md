# Performance results

## Android (API 29 emulator, 4 cores): LeakCanary · StrictMode · main-Looper monitor · gfxinfo · meminfo · Perfetto

| App | Tests | Tools verified | App leaks | Library leaks | StrictMode by app: main / VM | Main msgs >250 ms / >700 ms / >5 s | Longest app main msg | Perfetto frames >16 ms / >700 ms | Janky (gfxinfo) | Peak parallel threads | Threads start→end | PSS |
|---|---|---|---|---|---|---|---|---|---|---|---|---|
| 1 · Android concepts | 0/0 | ⚠️ leak,strictmode,hang | 0 | 0 | 0 / 0 | 0 / 0 / 0 | 0 ms | - / - of - | - | - | 0→0 | 0.0 MB |
| 2 · TaskFlow 2.0 | 0/0 | ⚠️ leak,strictmode,hang | 0 | 0 | 0 / 0 | 0 / 0 / 0 | 0 ms | - / - of - | - | - | 0→0 | 0.0 MB |
| 3 · Lifecycle | 0/0 | ⚠️ leak,strictmode,hang | 0 | 0 | 0 / 0 | 0 / 0 / 0 | 0 ms | - / - of - | - | - | 0→0 | 0.0 MB |
| 4 · Sync vs async | 1/1 | ✅ | 0 | 0 | 0 / 0 | 3 / 3 / 0 | 3651 ms | - / - of - | 184 (72.16%) | - | 21→31 | 81.9 MB |
| 4(ii) · Threading | 0/0 | ⚠️ leak,strictmode,hang | 0 | 0 | 0 / 0 | 0 / 0 / 0 | 0 ms | - / - of - | - | - | 0→0 | 0.0 MB |
| 7 · Jetpack Shop | 0/0 | ⚠️ leak,strictmode,hang | 0 | 0 | 0 / 0 | 0 / 0 / 0 | 0 ms | - / - of - | - | - | 0→0 | 0.0 MB |
| 8 · ConfigLab | 0/0 | ⚠️ leak,strictmode,hang | 0 | 0 | 0 / 0 | 0 / 0 / 0 | 0 ms | - / - of - | - | - | 0→0 | 0.0 MB |

## iOS (Simulator): hang watchdog · deallocation checks · leaks/heap/vmmap · Thread Sanitizer · Main Thread Checker · XCTest metrics · Instruments

| App | Probe tests | Tools verified | Steps with hangs >250 ms | Worst stall | Objects not freed | `leaks` (app roots) | Races (TSan) | Main Thread Checker | Instruments hangs | Launch time | Footprint |
|---|---|---|---|---|---|---|---|---|---|---|---|
| 4 · Sync vs async (iOS) | 6/6 | ✅ | 1 of 8 | 3617 ms (SYNC_MAIN) | 0 of 2 | 0 (0 B) | 1 | 0 | 3 | 1.071 s | 42.1M |

---
## Android details

### 1 · Android concepts (`com.example.conceptsdemo`)

Tests driven: **0** (0 failed) · run time 0 s · 

**Tool self-check** (deliberate leak, main-thread disk write and 300 ms stall injected by `PerfToolSelfCheckTest`): leak ❌ NOT detected · strictmode ❌ NOT detected · hang ❌ NOT detected

**Leaks (LeakCanary, checked after each test)**

- no listener results

**StrictMode** (violations caused by the app or its libraries; test code and the self-check are listed separately)

- ✅ no violations by the app

**Main thread (every Looper message timed)**

- 0 messages, busy 0.0 s · >100 ms: 0 · >250 ms: 0 · >700 ms (frozen): 0 · >5 s (ANR level): 0

**Frames (dumpsys gfxinfo, whole run)**

- n/a

**Memory and threads at the end**

- PSS 0.0 MB · Java heap 0 MB · native 0 MB · Activities alive: - · Views: - · AppContexts: -
- threads: 0 at start → 0 at end


### 2 · TaskFlow 2.0 (`com.example.taskflow`)

Tests driven: **0** (0 failed) · run time 0 s · 

**Tool self-check** (deliberate leak, main-thread disk write and 300 ms stall injected by `PerfToolSelfCheckTest`): leak ❌ NOT detected · strictmode ❌ NOT detected · hang ❌ NOT detected

**Leaks (LeakCanary, checked after each test)**

- no listener results

**StrictMode** (violations caused by the app or its libraries; test code and the self-check are listed separately)

- ✅ no violations by the app

**Main thread (every Looper message timed)**

- 0 messages, busy 0.0 s · >100 ms: 0 · >250 ms: 0 · >700 ms (frozen): 0 · >5 s (ANR level): 0

**Frames (dumpsys gfxinfo, whole run)**

- n/a

**Memory and threads at the end**

- PSS 0.0 MB · Java heap 0 MB · native 0 MB · Activities alive: - · Views: - · AppContexts: -
- threads: 0 at start → 0 at end


### 3 · Lifecycle (`com.example.lifecycledemo`)

Tests driven: **0** (0 failed) · run time 0 s · 

**Tool self-check** (deliberate leak, main-thread disk write and 300 ms stall injected by `PerfToolSelfCheckTest`): leak ❌ NOT detected · strictmode ❌ NOT detected · hang ❌ NOT detected

**Leaks (LeakCanary, checked after each test)**

- no listener results

**StrictMode** (violations caused by the app or its libraries; test code and the self-check are listed separately)

- ✅ no violations by the app

**Main thread (every Looper message timed)**

- 0 messages, busy 0.0 s · >100 ms: 0 · >250 ms: 0 · >700 ms (frozen): 0 · >5 s (ANR level): 0

**Frames (dumpsys gfxinfo, whole run)**

- n/a

**Memory and threads at the end**

- PSS 0.0 MB · Java heap 0 MB · native 0 MB · Activities alive: - · Views: - · AppContexts: -
- threads: 0 at start → 0 at end


### 4 · Sync vs async (`com.example.taskrunner`)

Tests driven: **2** (0 failed) · run time 47 s · unknown Android SDK built for x86_64 API 29

**Tool self-check** (deliberate leak, main-thread disk write and 300 ms stall injected by `PerfToolSelfCheckTest`): leak ✅ detected · strictmode ✅ detected · hang ✅ detected

**Leaks (LeakCanary, checked after each test)**

- ✅ no retained objects in 2 checks

**StrictMode** (violations caused by the app or its libraries; test code and the self-check are listed separately)

- ✅ no violations by the app

**Main thread (every Looper message timed)**

- 776 messages, busy 13.2 s · >100 ms: 11 · >250 ms: 3 · >700 ms (frozen): 3 · >5 s (ANR level): 0
  - 3651 ms in `TaskRunnerUiTest.allModes_behaveAsExpected`: android.app.ActivityThread$H → android.app.Instrumentation$SyncRunnable
  - 1376 ms in `TaskRunnerUiTest.allModes_behaveAsExpected`: android.app.ActivityThread$H
  - 816 ms in `TaskRunnerUiTest.allModes_behaveAsExpected`: android.view.Choreographer$FrameHandler → android.view.Choreographer$FrameDisplayEventReceiver
  - 162 ms in `TaskRunnerUiTest.allModes_behaveAsExpected`: android.view.Choreographer$FrameHandler → android.view.Choreographer$FrameDisplayEventReceiver
  - 156 ms in `TaskRunnerUiTest.allModes_behaveAsExpected`: android.app.ActivityThread$H → android.app.Instrumentation$SyncRunnable
  - 140 ms in `TaskRunnerUiTest.allModes_behaveAsExpected`: android.app.ActivityThread$H → android.app.Instrumentation$SyncRunnable
- (not counted above) 18 Espresso actions ran on the main thread, longest 335 ms: Espresso performs the action and then loops the main thread until the app is idle, so this includes app work

**Frames (dumpsys gfxinfo, whole run)**

- Total frames rendered: 255 · Janky frames: 184 (72.16%) · 50th percentile: 40ms · 90th percentile: 113ms · 95th percentile: 150ms · 99th percentile: 800ms · Number Missed Vsync: 45 · Number High input latency: 0 · Number Slow UI thread: 90 · Number Slow bitmap uploads: 16 · Number Slow issue draw commands: 182 · Number Frame deadline missed: 184

**Memory and threads at the end**

- PSS 81.9 MB · Java heap 32 MB · native 19 MB · Activities alive: 0 · Views: 0 · AppContexts: 5
- threads: 21 at start → 31 at end · changes: DefaultDispatch +8, perf-strictmode +1, HWC release +1, RenderThread +1, GPU completion +1, queued-work-loo +1, Binder:#_# +1, Runtime worker -4


### 4(ii) · Threading (`com.example.threadinglab`)

Tests driven: **0** (0 failed) · run time 0 s · 

**Tool self-check** (deliberate leak, main-thread disk write and 300 ms stall injected by `PerfToolSelfCheckTest`): leak ❌ NOT detected · strictmode ❌ NOT detected · hang ❌ NOT detected

**Leaks (LeakCanary, checked after each test)**

- no listener results

**StrictMode** (violations caused by the app or its libraries; test code and the self-check are listed separately)

- ✅ no violations by the app

**Main thread (every Looper message timed)**

- 0 messages, busy 0.0 s · >100 ms: 0 · >250 ms: 0 · >700 ms (frozen): 0 · >5 s (ANR level): 0

**Frames (dumpsys gfxinfo, whole run)**

- n/a

**Memory and threads at the end**

- PSS 0.0 MB · Java heap 0 MB · native 0 MB · Activities alive: - · Views: - · AppContexts: -
- threads: 0 at start → 0 at end


### 7 · Jetpack Shop (`com.example.jetpackshop`)

Tests driven: **0** (0 failed) · run time 0 s · 

**Tool self-check** (deliberate leak, main-thread disk write and 300 ms stall injected by `PerfToolSelfCheckTest`): leak ❌ NOT detected · strictmode ❌ NOT detected · hang ❌ NOT detected

**Leaks (LeakCanary, checked after each test)**

- no listener results

**StrictMode** (violations caused by the app or its libraries; test code and the self-check are listed separately)

- ✅ no violations by the app

**Main thread (every Looper message timed)**

- 0 messages, busy 0.0 s · >100 ms: 0 · >250 ms: 0 · >700 ms (frozen): 0 · >5 s (ANR level): 0

**Frames (dumpsys gfxinfo, whole run)**

- n/a

**Memory and threads at the end**

- PSS 0.0 MB · Java heap 0 MB · native 0 MB · Activities alive: - · Views: - · AppContexts: -
- threads: 0 at start → 0 at end


### 8 · ConfigLab (`com.example.configlab.free.debug`)

Tests driven: **0** (0 failed) · run time 0 s · 

**Tool self-check** (deliberate leak, main-thread disk write and 300 ms stall injected by `PerfToolSelfCheckTest`): leak ❌ NOT detected · strictmode ❌ NOT detected · hang ❌ NOT detected

**Leaks (LeakCanary, checked after each test)**

- no listener results

**StrictMode** (violations caused by the app or its libraries; test code and the self-check are listed separately)

- ✅ no violations by the app

**Main thread (every Looper message timed)**

- 0 messages, busy 0.0 s · >100 ms: 0 · >250 ms: 0 · >700 ms (frozen): 0 · >5 s (ANR level): 0

**Frames (dumpsys gfxinfo, whole run)**

- n/a

**Memory and threads at the end**

- PSS 0.0 MB · Java heap 0 MB · native 0 MB · Activities alive: - · Views: - · AppContexts: -
- threads: 0 at start → 0 at end


---
## iOS details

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


