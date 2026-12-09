# Performance results

## Android (API 29 emulator, 4 cores): LeakCanary · StrictMode · main-Looper monitor · gfxinfo · meminfo · Perfetto

| App | Tests | Tools verified | App leaks | Library leaks | StrictMode by app: main / VM | Main msgs >250 ms / >700 ms / >5 s | Longest app main msg | Perfetto frames >16 ms / >700 ms | Janky (gfxinfo) | Peak parallel threads | Threads start→end | PSS |
|---|---|---|---|---|---|---|---|---|---|---|---|---|
| 1 · Android concepts | 4/4 | ✅ | 0 | 0 | 10 / 0 | 10 / 4 / 0 | 1168 ms | 88 / 2 of 129 | 102 (98.08%) | 4 | 23→37 | 105.1 MB |
| 2 · TaskFlow 2.0 | 6/6 | ✅ | 0 | 0 | 0 / 0 | 16 / 2 / 0 | 1959 ms | 103 / 2 of 196 | 125 (100.00%) | 4 | 27→41 | 141.6 MB |
| 3 · Lifecycle | 1/1 | ✅ | 0 | 0 | 332 / 0 | 8 / 2 / 0 | 1508 ms | 36 / 2 of 55 | 45 (93.75%) | 4 | 22→26 | 85.1 MB |
| 4 · Sync vs async | 1/1 | ✅ | 0 | 0 | 0 / 0 | 8 / 3 / 0 | 3812 ms | 91 / 1 of 288 | 208 (73.24%) | 4 | 21→30 | 89.4 MB |
| 4(ii) · Threading | 1/1 | ✅ | 0 | 0 | 0 / 0 | 3 / 2 / 0 | 1148 ms | 152 / 1 of 308 | 273 (90.10%) | 4 | 21→25 | 87.8 MB |
| 5 · Network layer | 1/1 | ✅ | 0 | 0 | 0 / 0 | 2 / 2 / 0 | 960 ms | 38 / 1 of 62 | 56 (100.00%) | 4 | 21→31 | 68.7 MB |
| 7 · Jetpack Shop | 6/6 | ✅ | 0 | 0 | 0 / 0 | 18 / 6 / 1 | 5852 ms | 114 / 5 of 242 | 182 (98.91%) | 4 | 21→27 | 128.8 MB |
| 8 · ConfigLab | 10/10 | ✅ | 0 | 0 | 0 / 0 | 11 / 2 / 0 | 1980 ms | 27 / 2 of 67 | 39 (100.00%) | 4 | 20→24 | 127.3 MB |

## iOS (Simulator): hang watchdog · deallocation checks · leaks/heap/vmmap · Thread Sanitizer · Main Thread Checker · XCTest metrics · Instruments

| App | Probe tests | Tools verified | Steps with hangs >250 ms | Worst stall | Objects not freed | `leaks` (app roots) | Races (TSan) | Main Thread Checker | Instruments hangs | Launch time | Footprint |
|---|---|---|---|---|---|---|---|---|---|---|---|
| 3 · Lifecycle (iOS) | 6/6 | ✅ | 0 of 4 | 91 ms (present + dismiss sheet ×5) | 0 of 3 | 0 (0 B) | 0 | 0 | 1 | 1.042 s | 47.1M |
| 4 · Sync vs async (iOS) | 6/6 | ✅ | 1 of 8 | 3615 ms (SYNC_MAIN) | 0 of 2 | 0 (0 B) | 1 | 0 | 3 | 1.114 s | 41.8M |
| 4(ii) · Threading (iOS) | 6/6 | ✅ | 1 of 6 | 347 ms (heavyMain) | 0 of 2 | 0 (0 B) | 0 | 0 | 2 | 1.033 s | 42.8M |
| 5 · Network layer (iOS) | 6/6 | ✅ | 0 of 10 | 53 ms (getUsers #1) | 0 of 2 | 0 (0 B) | 0 | 0 | 1 | 1.097 s | 45.9M |

---
## Android details

### 1 · Android concepts (`com.example.conceptsdemo`)

Tests driven: **5** (0 failed) · run time 46 s · unknown Android SDK built for x86_64 API 29

**Tool self-check** (deliberate leak, main-thread disk write and 300 ms stall injected by `PerfToolSelfCheckTest`): leak ✅ detected · strictmode ✅ detected · hang ✅ detected

**Leaks (LeakCanary, checked after each test)**

- ✅ no retained objects in 5 checks

**StrictMode** (violations caused by the app or its libraries; test code and the self-check are listed separately)

- (not counted) 40 violation(s) caused by test code / test infrastructure, e.g. DiskReadViolation in test infrastructure: AbstractFileContentProvider.openFile
- main-thread · `DiskReadViolation` × 10 · app: util.Prefs.sp:14

**Main thread (every Looper message timed)**

- 294 messages, busy 10.6 s · >100 ms: 28 · >250 ms: 10 · >700 ms (frozen): 4 · >5 s (ANR level): 0
  - 1168 ms in `AppFlowTest.emptyTitle_isRejected`: android.app.ActivityThread$H
  - 1059 ms in `AppFlowTest.settings_nameShowsInToolbar`: android.view.Choreographer$FrameHandler → android.view.Choreographer$FrameDisplayEventReceiver
  - 858 ms in `AppFlowTest.emptyTitle_isRejected`: android.view.Choreographer$FrameHandler → android.view.Choreographer$FrameDisplayEventReceiver
  - 708 ms in `AppFlowTest.openTask_showsDetailActivity`: android.app.ActivityThread$H
  - 585 ms in `AppFlowTest.addTask_showsInRecyclerView`: android.view.Choreographer$FrameHandler → android.view.Choreographer$FrameDisplayEventReceiver
  - 515 ms in `AppFlowTest.openTask_showsDetailActivity`: android.view.Choreographer$FrameHandler → android.view.Choreographer$FrameDisplayEventReceiver
- (not counted above) 60 Espresso actions ran on the main thread, longest 1638 ms: Espresso performs the action and then loops the main thread until the app is idle, so this includes app work

**Frames (dumpsys gfxinfo, whole run)**

- Total frames rendered: 104 · Janky frames: 102 (98.08%) · 50th percentile: 150ms · 90th percentile: 350ms · 95th percentile: 600ms · 99th percentile: 1000ms · Number Missed Vsync: 61 · Number High input latency: 12 · Number Slow UI thread: 74 · Number Slow bitmap uploads: 9 · Number Slow issue draw commands: 89 · Number Frame deadline missed: 91

**Perfetto system trace**

- main-thread frames (`Choreographer#doFrame`): 129 · >16.7 ms: 88 · >33 ms: 70 · >700 ms: 2 · p50 48.7 ms · p90 216.7 ms · p99 857.2 ms · max 1058.2 ms
- main thread time by state (ms): {'S': 33322, 'Running': 7211, 'R': 3552, 'D': 1950, 'R+': 1762, 'Z': 0}
- longest main-thread slices: Choreographer#doFrame 1058.2 ms, bindApplication 873.9 ms, Choreographer#doFrame 857.2 ms, activityStart 688.5 ms, Choreographer#doFrame 584.8 ms
- concurrency: 60 app threads ran, peak **4** on a CPU at once (4 CPUs), ≥2 running 24.9 % of busy time, app CPU 33.1 s
- busiest threads (CPU ms): RenderThread 8068, roidJUnitRunner 7616, le.conceptsdemo 7211, Jit thread pool 5986, HeapTaskDaemon 2725, WM.task-1 129

**Memory and threads at the end**

- PSS 105.1 MB · Java heap 36 MB · native 26 MB · Activities alive: 0 · Views: 0 · AppContexts: 5
- threads: 23 at start → 37 at end · changes: arch_disk_io_# +4, Binder:#_# +4, pool-#-thread-# +2, perf-strictmode +1, magnifier pixel +1, queued-work-loo +1, AsyncTask ## +1, Espresso Key Ev +1


### 2 · TaskFlow 2.0 (`com.example.taskflow`)

Tests driven: **7** (0 failed) · run time 64 s · unknown Android SDK built for x86_64 API 29

**Tool self-check** (deliberate leak, main-thread disk write and 300 ms stall injected by `PerfToolSelfCheckTest`): leak ✅ detected · strictmode ✅ detected · hang ✅ detected

**Leaks (LeakCanary, checked after each test)**

- ✅ no retained objects in 7 checks

**StrictMode** (violations caused by the app or its libraries; test code and the self-check are listed separately)

- ✅ no violations by the app

**Main thread (every Looper message timed)**

- 926 messages, busy 16.7 s · >100 ms: 38 · >250 ms: 16 · >700 ms (frozen): 2 · >5 s (ANR level): 0
  - 1959 ms in `AppFlowTest.editTask_changesPriority`: android.view.Choreographer$FrameHandler → android.view.Choreographer$FrameDisplayEventReceiver
  - 762 ms in `AppFlowTest.search_filtersTheList`: android.view.Choreographer$FrameHandler → android.view.Choreographer$FrameDisplayEventReceiver
  - 613 ms in `AppFlowTest.editTask_changesPriority`: android.app.ActivityThread$H
  - 601 ms in `AppFlowTest.focusSession_showsLiveBannerAndStops`: android.view.Choreographer$FrameHandler → android.view.Choreographer$FrameDisplayEventReceiver
  - 537 ms in `AppFlowTest.swipeToDelete_thenUndo`: android.view.Choreographer$FrameHandler → android.view.Choreographer$FrameDisplayEventReceiver
  - 431 ms in `AppFlowTest.focusSession_showsLiveBannerAndStops`: android.app.ActivityThread$H
- (not counted above) 152 Espresso actions ran on the main thread, longest 1295 ms: Espresso performs the action and then loops the main thread until the app is idle, so this includes app work

**Frames (dumpsys gfxinfo, whole run)**

- Total frames rendered: 125 · Janky frames: 125 (100.00%) · 50th percentile: 133ms · 90th percentile: 450ms · 95th percentile: 650ms · 99th percentile: 950ms · Number Missed Vsync: 0 · Number High input latency: 125 · Number Slow UI thread: 0 · Number Slow bitmap uploads: 0 · Number Slow issue draw commands: 0 · Number Frame deadline missed: 0

**Perfetto system trace**

- main-thread frames (`Choreographer#doFrame`): 196 · >16.7 ms: 103 · >33 ms: 62 · >700 ms: 2 · p50 17.8 ms · p90 122.2 ms · p99 601.4 ms · max 1958.9 ms
- main thread time by state (ms): {'S': 37117, 'Running': 14539, 'R': 6939, 'D': 5689, 'R+': 2423, 'Z': 0}
- longest main-thread slices: Choreographer#doFrame 1958.9 ms, bindApplication 1938.9 ms, IdleResource.Compose-Espresso link 916.5 ms, Choreographer#doFrame 762.0 ms, IdleResource.Compose-Espresso link 760.1 ms
- concurrency: 66 app threads ran, peak **4** on a CPU at once (4 CPUs), ≥2 running 35.4 % of busy time, app CPU 57.4 s
- busiest threads (CPU ms): Jit thread pool 19709, xample.taskflow 14539, roidJUnitRunner 10571, RenderThread 6620, HeapTaskDaemon 3221, ReferenceQueueD 388

**Memory and threads at the end**

- PSS 141.6 MB · Java heap 37 MB · native 26 MB · Activities alive: 0 · Views: 0 · AppContexts: 5
- threads: 27 at start → 41 at end · changes: arch_disk_io_# +4, Binder:#_# +3, WM.task-# +3, DefaultDispatch +1, ConnectivityThr +1, GPU completion +1, perf-strictmode +1, magnifier pixel +1


### 3 · Lifecycle (`com.example.lifecycledemo`)

Tests driven: **2** (0 failed) · run time 61 s · unknown Android SDK built for x86_64 API 29

**Tool self-check** (deliberate leak, main-thread disk write and 300 ms stall injected by `PerfToolSelfCheckTest`): leak ✅ detected · strictmode ✅ detected · hang ✅ detected

**Leaks (LeakCanary, checked after each test)**

- ✅ no retained objects in 2 checks

**StrictMode** (violations caused by the app or its libraries; test code and the self-check are listed separately)

- main-thread · `DiskReadViolation` × 166 · app: LifecycleLog.log:58
- main-thread · `DiskWriteViolation` × 164 · app: LifecycleLog.log:58
- main-thread · `DiskReadViolation` × 2 · app: AppData.flush:44

**Main thread (every Looper message timed)**

- 228 messages, busy 7.3 s · >100 ms: 18 · >250 ms: 8 · >700 ms (frozen): 2 · >5 s (ANR level): 0
  - 1508 ms in `LifecycleScenarioTest.runAllLifecycleScenarios`: android.app.ActivityThread$H
  - 923 ms in `LifecycleScenarioTest.runAllLifecycleScenarios`: android.view.Choreographer$FrameHandler → android.view.Choreographer$FrameDisplayEventReceiver
  - 415 ms in `LifecycleScenarioTest.runAllLifecycleScenarios`: android.view.Choreographer$FrameHandler → android.view.Choreographer$FrameDisplayEventReceiver
  - 390 ms in `LifecycleScenarioTest.runAllLifecycleScenarios`: android.view.Choreographer$FrameHandler → android.view.Choreographer$FrameDisplayEventReceiver
  - 385 ms in `LifecycleScenarioTest.runAllLifecycleScenarios`: android.view.Choreographer$FrameHandler → android.view.Choreographer$FrameDisplayEventReceiver
  - 321 ms in `LifecycleScenarioTest.runAllLifecycleScenarios`: android.view.Choreographer$FrameHandler → android.view.Choreographer$FrameDisplayEventReceiver
- (not counted above) 24 Espresso actions ran on the main thread, longest 2587 ms: Espresso performs the action and then loops the main thread until the app is idle, so this includes app work

**Frames (dumpsys gfxinfo, whole run)**

- Total frames rendered: 48 · Janky frames: 45 (93.75%) · 50th percentile: 250ms · 90th percentile: 750ms · 95th percentile: 950ms · 99th percentile: 1200ms · Number Missed Vsync: 10 · Number High input latency: 31 · Number Slow UI thread: 13 · Number Slow bitmap uploads: 2 · Number Slow issue draw commands: 14 · Number Frame deadline missed: 15

**Perfetto system trace**

- main-thread frames (`Choreographer#doFrame`): 55 · >16.7 ms: 36 · >33 ms: 34 · >700 ms: 2 · p50 96.1 ms · p90 368.1 ms · p99 716.0 ms · max 920.2 ms
- main thread time by state (ms): {'S': 52301, 'Running': 6116, 'R': 2283, 'D': 1801, 'R+': 1185, 'Z': 0}
- longest main-thread slices: bindApplication 1546.5 ms, activityStart 1459.2 ms, Choreographer#doFrame 920.2 ms, Choreographer#doFrame 415.0 ms, Choreographer#doFrame 389.5 ms
- concurrency: 46 app threads ran, peak **4** on a CPU at once (4 CPUs), ≥2 running 28.9 % of busy time, app CPU 29.5 s
- busiest threads (CPU ms): roidJUnitRunner 8458, Jit thread pool 6825, e.lifecycledemo 6116, RenderThread 4028, HeapTaskDaemon 2656, perf-strictmode 319

**Memory and threads at the end**

- PSS 85.1 MB · Java heap 26 MB · native 26 MB · Activities alive: 0 · Views: 0 · AppContexts: 5
- threads: 22 at start → 26 at end · changes: magnifier pixel +1, perf-strictmode +1, GPU completion +1, Espresso Key Ev +1, AsyncTask ## +1, Binder:#_# +1, HWC release +1, RenderThread +1


### 4 · Sync vs async (`com.example.taskrunner`)

Tests driven: **2** (0 failed) · run time 59 s · unknown Android SDK built for x86_64 API 29

**Tool self-check** (deliberate leak, main-thread disk write and 300 ms stall injected by `PerfToolSelfCheckTest`): leak ✅ detected · strictmode ✅ detected · hang ✅ detected

**Leaks (LeakCanary, checked after each test)**

- ✅ no retained objects in 2 checks

**StrictMode** (violations caused by the app or its libraries; test code and the self-check are listed separately)

- ✅ no violations by the app

**Main thread (every Looper message timed)**

- 883 messages, busy 17.9 s · >100 ms: 15 · >250 ms: 8 · >700 ms (frozen): 3 · >5 s (ANR level): 0
  - 3812 ms in `TaskRunnerUiTest.allModes_behaveAsExpected`: android.app.ActivityThread$H → android.app.Instrumentation$SyncRunnable
  - 2385 ms in `TaskRunnerUiTest.allModes_behaveAsExpected`: android.app.ActivityThread$H
  - 2219 ms in `TaskRunnerUiTest.allModes_behaveAsExpected`: android.view.Choreographer$FrameHandler → android.view.Choreographer$FrameDisplayEventReceiver
  - 531 ms in `TaskRunnerUiTest.allModes_behaveAsExpected`: android.view.Choreographer$FrameHandler → android.view.Choreographer$FrameDisplayEventReceiver
  - 481 ms in `TaskRunnerUiTest.allModes_behaveAsExpected`: android.app.ActivityThread$H
  - 331 ms in `TaskRunnerUiTest.allModes_behaveAsExpected`: android.view.Choreographer$FrameHandler → android.view.Choreographer$FrameDisplayEventReceiver
- (not counted above) 18 Espresso actions ran on the main thread, longest 292 ms: Espresso performs the action and then loops the main thread until the app is idle, so this includes app work

**Frames (dumpsys gfxinfo, whole run)**

- Total frames rendered: 284 · Janky frames: 208 (73.24%) · 50th percentile: 29ms · 90th percentile: 97ms · 95th percentile: 125ms · 99th percentile: 2300ms · Number Missed Vsync: 38 · Number High input latency: 0 · Number Slow UI thread: 95 · Number Slow bitmap uploads: 12 · Number Slow issue draw commands: 200 · Number Frame deadline missed: 208

**Perfetto system trace**

- main-thread frames (`Choreographer#doFrame`): 288 · >16.7 ms: 91 · >33 ms: 37 · >700 ms: 1 · p50 9.1 ms · p90 41.1 ms · p99 285.0 ms · max 2218.9 ms
- main thread time by state (ms): {'S': 49796, 'Running': 7177, 'R': 3777, 'R+': 1682, 'D': 1287, 'Z': 0}
- longest main-thread slices: bindApplication 3362.5 ms, Choreographer#doFrame 2218.9 ms, activityStart 2059.0 ms, Choreographer#doFrame 531.6 ms, activityDestroy 365.5 ms
- concurrency: 39 app threads ran, peak **4** on a CPU at once (4 CPUs), ≥2 running 23.5 % of busy time, app CPU 37.4 s
- busiest threads (CPU ms): roidJUnitRunner 12252, RenderThread 7848, mple.taskrunner 7177, Jit thread pool 5637, HeapTaskDaemon 2749, UiAutomation 230

**Memory and threads at the end**

- PSS 89.4 MB · Java heap 32 MB · native 27 MB · Activities alive: 0 · Views: 0 · AppContexts: 5
- threads: 21 at start → 30 at end · changes: DefaultDispatch +8, HWC release +1, GPU completion +1, queued-work-loo +1, perf-strictmode +1, RenderThread +1, Runtime worker -4


### 4(ii) · Threading (`com.example.threadinglab`)

Tests driven: **2** (0 failed) · run time 45 s · unknown Android SDK built for x86_64 API 29

**Tool self-check** (deliberate leak, main-thread disk write and 300 ms stall injected by `PerfToolSelfCheckTest`): leak ✅ detected · strictmode ✅ detected · hang ✅ detected

**Leaks (LeakCanary, checked after each test)**

- ✅ no retained objects in 2 checks

**StrictMode** (violations caused by the app or its libraries; test code and the self-check are listed separately)

- ✅ no violations by the app

**Main thread (every Looper message timed)**

- 878 messages, busy 13.7 s · >100 ms: 13 · >250 ms: 3 · >700 ms (frozen): 2 · >5 s (ANR level): 0
  - 1148 ms in `ThreadingLabUiTest.allExperiments`: android.app.ActivityThread$H
  - 800 ms in `ThreadingLabUiTest.allExperiments`: android.view.Choreographer$FrameHandler → android.view.Choreographer$FrameDisplayEventReceiver
  - 525 ms in `ThreadingLabUiTest.allExperiments`: android.app.ActivityThread$H → android.app.Instrumentation$SyncRunnable
  - 192 ms in `ThreadingLabUiTest.allExperiments`: android.view.Choreographer$FrameHandler → android.view.Choreographer$FrameDisplayEventReceiver
  - 192 ms in `ThreadingLabUiTest.allExperiments`: android.view.Choreographer$FrameHandler → android.view.Choreographer$FrameDisplayEventReceiver
  - 191 ms in `ThreadingLabUiTest.allExperiments`: android.view.Choreographer$FrameHandler → android.view.Choreographer$FrameDisplayEventReceiver
- (not counted above) 16 Espresso actions ran on the main thread, longest 166 ms: Espresso performs the action and then loops the main thread until the app is idle, so this includes app work

**Frames (dumpsys gfxinfo, whole run)**

- Total frames rendered: 303 · Janky frames: 273 (90.10%) · 50th percentile: 65ms · 90th percentile: 121ms · 95th percentile: 150ms · 99th percentile: 250ms · Number Missed Vsync: 86 · Number High input latency: 1 · Number Slow UI thread: 142 · Number Slow bitmap uploads: 24 · Number Slow issue draw commands: 265 · Number Frame deadline missed: 272

**Perfetto system trace**

- main-thread frames (`Choreographer#doFrame`): 308 · >16.7 ms: 152 · >33 ms: 89 · >700 ms: 1 · p50 16.4 ms · p90 66.5 ms · p99 190.0 ms · max 800.2 ms
- main thread time by state (ms): {'S': 36173, 'Running': 4803, 'R': 3734, 'D': 1127, 'R+': 935, 'Z': 0}
- longest main-thread slices: activityStart 1108.1 ms, bindApplication 1042.5 ms, Choreographer#doFrame 800.2 ms, Choreographer#doFrame 191.9 ms, Choreographer#doFrame 190.7 ms
- concurrency: 49 app threads ran, peak **4** on a CPU at once (4 CPUs), ≥2 running 40.1 % of busy time, app CPU 44.6 s
- busiest threads (CPU ms): RenderThread 9336, DefaultDispatch 9141, roidJUnitRunner 7364, Jit thread pool 6191, le.threadinglab 4803, HeapTaskDaemon 2262

**Memory and threads at the end**

- PSS 87.8 MB · Java heap 33 MB · native 24 MB · Activities alive: 0 · Views: 0 · AppContexts: 5
- threads: 21 at start → 25 at end · changes: DefaultDispatch +2, perf-strictmode +1, HWC release +1, RenderThread +1, GPU completion +1, queued-work-loo +1, Binder:#_# +1, Runtime worker -4


### 5 · Network layer (`com.example.networklayer`)

Tests driven: **2** (0 failed) · run time 26 s · unknown Android SDK built for x86_64 API 29

**Tool self-check** (deliberate leak, main-thread disk write and 300 ms stall injected by `PerfToolSelfCheckTest`): leak ✅ detected · strictmode ✅ detected · hang ✅ detected

**Leaks (LeakCanary, checked after each test)**

- ✅ no retained objects in 2 checks

**StrictMode** (violations caused by the app or its libraries; test code and the self-check are listed separately)

- ✅ no violations by the app

**Main thread (every Looper message timed)**

- 285 messages, busy 5.8 s · >100 ms: 11 · >250 ms: 2 · >700 ms (frozen): 2 · >5 s (ANR level): 0
  - 960 ms in `LiveApiUiTest.liveRequests`: android.app.ActivityThread$H
  - 774 ms in `LiveApiUiTest.liveRequests`: android.view.Choreographer$FrameHandler → android.view.Choreographer$FrameDisplayEventReceiver
  - 223 ms in `LiveApiUiTest.liveRequests`: android.view.Choreographer$FrameHandler → android.view.Choreographer$FrameDisplayEventReceiver
  - 194 ms in `LiveApiUiTest.liveRequests`: android.view.Choreographer$FrameHandler → android.view.Choreographer$FrameDisplayEventReceiver
  - 171 ms in `LiveApiUiTest.liveRequests`: android.view.Choreographer$FrameHandler → android.view.Choreographer$FrameDisplayEventReceiver
  - 142 ms in `LiveApiUiTest.liveRequests`: android.view.Choreographer$FrameHandler → android.view.Choreographer$FrameDisplayEventReceiver

**Frames (dumpsys gfxinfo, whole run)**

- Total frames rendered: 56 · Janky frames: 56 (100.00%) · 50th percentile: 93ms · 90th percentile: 200ms · 95th percentile: 300ms · 99th percentile: 850ms · Number Missed Vsync: 26 · Number High input latency: 0 · Number Slow UI thread: 29 · Number Slow bitmap uploads: 4 · Number Slow issue draw commands: 56 · Number Frame deadline missed: 56

**Perfetto system trace**

- main-thread frames (`Choreographer#doFrame`): 62 · >16.7 ms: 38 · >33 ms: 29 · >700 ms: 1 · p50 28.4 ms · p90 128.1 ms · p99 222.3 ms · max 773.4 ms
- main thread time by state (ms): {'S': 24858, 'Running': 1620, 'R': 737, 'D': 675, 'R+': 109, 'Z': 0}
- longest main-thread slices: activityStart 899.8 ms, Choreographer#doFrame 773.4 ms, bindApplication 641.9 ms, Choreographer#doFrame 222.3 ms, Choreographer#doFrame 193.7 ms
- concurrency: 39 app threads ran, peak **4** on a CPU at once (4 CPUs), ≥2 running 29.7 % of busy time, app CPU 16.8 s
- busiest threads (CPU ms): roidJUnitRunner 5827, Jit thread pool 3447, RenderThread 3010, HeapTaskDaemon 1820, le.networklayer 1620, pool-1-thread-1 180

**Memory and threads at the end**

- PSS 68.7 MB · Java heap 26 MB · native 18 MB · Activities alive: 0 · Views: 0 · AppContexts: 5
- threads: 21 at start → 31 at end · changes: pool-#-thread-# +4, GPU completion +1, queued-work-loo +1, perf-strictmode +1, AsyncTask ## +1, Okio Watchdog +1, RenderThread +1, Binder:#_# +1


### 7 · Jetpack Shop (`com.example.jetpackshop`)

Tests driven: **7** (0 failed) · run time 95 s · unknown Android SDK built for x86_64 API 29

**Tool self-check** (deliberate leak, main-thread disk write and 300 ms stall injected by `PerfToolSelfCheckTest`): leak ✅ detected · strictmode ✅ detected · hang ✅ detected

**Leaks (LeakCanary, checked after each test)**

- ✅ no retained objects in 7 checks

**StrictMode** (violations caused by the app or its libraries; test code and the self-check are listed separately)

- ✅ no violations by the app

**Main thread (every Looper message timed)**

- 961 messages, busy 23.9 s · >100 ms: 37 · >250 ms: 18 · >700 ms (frozen): 6 · >5 s (ANR level): 1
  - 5852 ms in `ShopUiTest.t6_componentsGalleryAndCustomViews`: android.view.Choreographer$FrameHandler → android.view.Choreographer$FrameDisplayEventReceiver
  - 1512 ms in `ShopUiTest.t1_defaultTemplateGreetingAndState`: android.view.Choreographer$FrameHandler → android.view.Choreographer$FrameDisplayEventReceiver
  - 928 ms in `ShopUiTest.t3_editScreenReturnsResultToPreviousScreen`: android.view.Choreographer$FrameHandler → android.view.Choreographer$FrameDisplayEventReceiver
  - 917 ms in `ShopUiTest.t4_cartSharedAcrossScreensBadgeAndCheckout`: android.view.Choreographer$FrameHandler → android.view.Choreographer$FrameDisplayEventReceiver
  - 906 ms in `ShopUiTest.t5_ratingFromCustomViewUpdatesEverywhere`: android.view.Choreographer$FrameHandler → android.view.Choreographer$FrameDisplayEventReceiver
  - 810 ms in `ShopUiTest.t6_componentsGalleryAndCustomViews`: android.app.ActivityThread$H
- (not counted above) 257 Espresso actions ran on the main thread, longest 2296 ms: Espresso performs the action and then loops the main thread until the app is idle, so this includes app work

**Frames (dumpsys gfxinfo, whole run)**

- Total frames rendered: 184 · Janky frames: 182 (98.91%) · 50th percentile: 150ms · 90th percentile: 400ms · 95th percentile: 650ms · 99th percentile: 3350ms · Number Missed Vsync: 121 · Number High input latency: 3 · Number Slow UI thread: 131 · Number Slow bitmap uploads: 13 · Number Slow issue draw commands: 180 · Number Frame deadline missed: 180

**Perfetto system trace**

- main-thread frames (`Choreographer#doFrame`): 242 · >16.7 ms: 114 · >33 ms: 72 · >700 ms: 5 · p50 14.5 ms · p90 126.1 ms · p99 927.1 ms · max 5852.0 ms
- main thread time by state (ms): {'S': 55727, 'Running': 24103, 'R': 8490, 'D': 5267, 'R+': 3310, 'Z': 0}
- longest main-thread slices: Choreographer#doFrame 5852.0 ms, Choreographer#doFrame 1511.7 ms, Recomposer:recompose 1499.0 ms, bindApplication 1392.0 ms, Choreographer#doFrame 927.1 ms
- concurrency: 52 app threads ran, peak **4** on a CPU at once (4 CPUs), ≥2 running 39.9 % of busy time, app CPU 84.8 s
- busiest threads (CPU ms): Jit thread pool 30009, ple.jetpackshop 24103, RenderThread 13656, roidJUnitRunner 10942, HeapTaskDaemon 3903, Profile Saver 330

**Memory and threads at the end**

- PSS 128.8 MB · Java heap 36 MB · native 24 MB · Activities alive: 0 · Views: 0 · AppContexts: 5
- threads: 21 at start → 27 at end · changes: hwuiTask# +2, Binder:#_# +2, HWC release +1, perf-strictmode +1, GPU completion +1, RenderThread +1, queued-work-loo +1, magnifier pixel +1


### 8 · ConfigLab (`com.example.configlab.free.debug`)

Tests driven: **11** (0 failed) · run time 52 s · unknown Android SDK built for x86_64 API 29

**Tool self-check** (deliberate leak, main-thread disk write and 300 ms stall injected by `PerfToolSelfCheckTest`): leak ✅ detected · strictmode ✅ detected · hang ✅ detected

**Leaks (LeakCanary, checked after each test)**

- ✅ no retained objects in 11 checks

**StrictMode** (violations caused by the app or its libraries; test code and the self-check are listed separately)

- ✅ no violations by the app

**Main thread (every Looper message timed)**

- 461 messages, busy 10.8 s · >100 ms: 20 · >250 ms: 11 · >700 ms (frozen): 2 · >5 s (ANR level): 0
  - 1980 ms in `ConfigUiTest.a_everyTab`: android.view.Choreographer$FrameHandler → android.view.Choreographer$FrameDisplayEventReceiver
  - 710 ms in `ConfigUiTest.b_permissionGrantedOutsideAppIsPickedUp`: android.view.Choreographer$FrameHandler → android.view.Choreographer$FrameDisplayEventReceiver
  - 607 ms in `ConfigUiTest.c_systemPermissionDialog`: android.view.Choreographer$FrameHandler → android.view.Choreographer$FrameDisplayEventReceiver
  - 590 ms in `DeepLinkTest.deepLinkOpensManifestTab`: android.view.Choreographer$FrameHandler → android.view.Choreographer$FrameDisplayEventReceiver
  - 583 ms in `DeepLinkTest.deepLinkOpensManifestTab`: android.app.ActivityThread$H
  - 510 ms in `ConfigUiTest.a_everyTab`: android.app.ActivityThread$H
- (not counted above) 61 Espresso actions ran on the main thread, longest 750 ms: Espresso performs the action and then loops the main thread until the app is idle, so this includes app work

**Frames (dumpsys gfxinfo, whole run)**

- Total frames rendered: 39 · Janky frames: 39 (100.00%) · 50th percentile: 150ms · 90th percentile: 700ms · 95th percentile: 850ms · 99th percentile: 1950ms · Number Missed Vsync: 24 · Number High input latency: 0 · Number Slow UI thread: 31 · Number Slow bitmap uploads: 3 · Number Slow issue draw commands: 37 · Number Frame deadline missed: 39

**Perfetto system trace**

- main-thread frames (`Choreographer#doFrame`): 67 · >16.7 ms: 27 · >33 ms: 16 · >700 ms: 2 · p50 10.4 ms · p90 180.3 ms · p99 709.5 ms · max 1979.7 ms
- main thread time by state (ms): {'S': 40180, 'Running': 8231, 'R': 3027, 'R+': 1808, 'D': 1428, 'Z': 0}
- longest main-thread slices: Choreographer#doFrame 1979.7 ms, bindApplication 1680.6 ms, Choreographer#doFrame 709.5 ms, Choreographer#doFrame 606.7 ms, Choreographer#doFrame 589.3 ms
- concurrency: 43 app threads ran, peak **4** on a CPU at once (4 CPUs), ≥2 running 31.4 % of busy time, app CPU 33.0 s
- busiest threads (CPU ms): Jit thread pool 9686, roidJUnitRunner 8768, glab.free.debug 8231, RenderThread 2827, HeapTaskDaemon 2481, Binder:3743_4 151

**Memory and threads at the end**

- PSS 127.3 MB · Java heap 36 MB · native 26 MB · Activities alive: 0 · Views: 0 · AppContexts: 5
- threads: 20 at start → 24 at end · changes: Binder:#_# +3, GPU completion +1, queued-work-loo +1, perf-strictmode +1, HWC release +1, RenderThread +1, Runtime worker -4


---
## iOS details

### 3 · Lifecycle (iOS)

Probe tests: 6 (0 failed) · Thread Sanitizer run: 1 unit tests

**Tool self-check** (deliberate 300 ms stall, retain cycle and data race injected by `runToolSelfCheck`): hang watchdog ✅ detected · deallocation check ✅ detected · leaks ✅ detected · thread sanitizer ✅ detected

**UI hangs (main-thread watchdog, 20 ms pings, while driving the real screen)**

| Step | Duration | Worst main-thread stall | Stalls > 250 ms | Result line |
|---|---|---|---|---|
| push + pop Screen B ×10 | 12407 ms | 20 ms | 0 |  |
| present + dismiss sheet ×5 | 8379 ms | 91 ms | 0 |  |
| present + dismiss full screen ×5 | 8263 ms | 9 ms | 0 |  |
| lifecycle log growth | 0 ms | 0 ms | 0 | +165 entries kept in memory for 20 screen cycles (never trimmed) |

**Memory**

- deallocation checks: ✅ ScreenBViewController after push/pop, ✅ ModalViewController after dismiss, ✅ ScreenAViewController in a navigation stack
- `leaks` on the live process: **0 leak root(s) from the app** (0 bytes) · total reported incl. self-check: 3 blocks
- `vmmap`: physical footprint 47.1M (peak 49.8M) · resident 175 → 185 MB during the probe · threads 8 → 6
- `heap` largest allocations: CFString ×6320 (1429 KB), CFString ×21401 (1427 KB), Class.methodCache._buckets ×2152 (830 KB), NSMutableDictionary ×1749 (787 KB), Swift._ContiguousArrayStorage<LifecycleDemo.LifecycleEntry> ×1 (768 KB)

**Concurrency (Thread Sanitizer, Main Thread Checker)**

- ✅ no data races reported

**XCTest metrics**

- `test3_xctestMetrics` Memory Physical, kB: **152.917** (±5.051 %)
- `test3_xctestMetrics` CPU Cycles, kC: **0.0** (±0.0 %)
- `test3_xctestMetrics` Clock Monotonic Time, s: **0.281** (±2.103 %)
- `test3_xctestMetrics` CPU Time, s: **0.236** (±1.469 %)
- `test3_xctestMetrics` CPU Instructions Retired, kI: **0.0** (±0.0 %)
- `test3_xctestMetrics` Memory Peak Physical, kB: **50470.272** (±0.332 %)
- `testLaunchPerformance` Duration (AppLaunch), s: **1.042** (±1.762 %)

**Instruments Time Profiler, attached to the app during the probe**

- 2770 samples · by thread: Main Thread 2552, LifecycleDemo 164, perf-watchdog 54
- main-thread hottest leaf functions: `mach_msg2_trap` 240, `__thread_stack_pcs` 195, `uniquing_table_stack_retain_internal` 174, `__open` 166, `close` 108, `DYLD-STUB$$pthread_stack_frame_decode_np` 107
- Instruments **Hangs** detected: 1: 00:35.975.468 · 1.95 s · Hang


### 4 · Sync vs async (iOS)

Probe tests: 6 (0 failed) · Thread Sanitizer run: 1 unit tests

**Tool self-check** (deliberate 300 ms stall, retain cycle and data race injected by `runToolSelfCheck`): hang watchdog ✅ detected · deallocation check ✅ detected · leaks ✅ detected · thread sanitizer ✅ detected

**UI hangs (main-thread watchdog, 20 ms pings, while driving the real screen)**

| Step | Duration | Worst main-thread stall | Stalls > 250 ms | Result line |
|---|---|---|---|---|
| ASYNC_AWAIT | 1241 ms | 15 ms | 0 | [total=1205 ticks=13 expected=12 responsive=true threads=1 cancelled=0 failed=0] |
| ASYNC_THREADS | 1230 ms | 5 ms | 0 | [total=1209 ticks=12 expected=12 responsive=true threads=4 cancelled=0 failed=0] |
| SYNC_BACKGROUND | 3640 ms | 5 ms | 0 | [total=3623 ticks=36 expected=36 responsive=true threads=1 cancelled=0 failed=0] |
| DEPENDENCIES | 1946 ms | 0 ms | 0 | [total=1912 ticks=19 expected=19 responsive=true threads=1 cancelled=0 failed=0] |
| TIMEOUT | 972 ms | 0 ms | 0 | [total=924 ticks=9 expected=9 responsive=true threads=1 cancelled=2 failed=0] |
| FAILURE | 563 ms | 4 ms | 0 | [total=511 ticks=5 expected=5 responsive=true threads=1 cancelled=3 failed=1] |
| RACE | 779 ms | 3 ms | 0 | [total=728 ticks=7 expected=7 responsive=true threads=4 cancelled=0 failed=0] |
| SYNC_MAIN | 3610 ms | ❌ 3615 ms | 1 | [total=3607 ticks=0 expected=36 responsive=false threads=1 cancelled=0 failed=0] |

**Memory**

- deallocation checks: ✅ MainViewController after a run, ✅ TaskEngine
- `leaks` on the live process: **0 leak root(s) from the app** (0 bytes) · total reported incl. self-check: 2 blocks
- `vmmap`: physical footprint 41.8M (peak 49.3M) · resident 169 → 166 MB during the probe · threads 9 → 9
- `heap` largest allocations: CFString ×6289 (1426 KB), CFString ×21061 (1398 KB), NSMutableDictionary ×1558 (734 KB), Class.methodCache._buckets ×1827 (567 KB), malloc ×1 (528 KB)

**Concurrency (Thread Sanitizer, Main Thread Checker)**

- ❌ Swift access race in `closure #1 @Sendable (Swift.Int) -> () in closure #1 @Sendable () -> () in closure #1 (Swift.CheckedContinuation<(), Swift.Never>) -> () in TaskRunner.TaskEngin` (reported 2×)

**XCTest metrics**

- `test3_xctestMetrics` CPU Cycles, kC: **0.0** (±0.0 %)
- `test3_xctestMetrics` Clock Monotonic Time, s: **1.188** (±0.216 %)
- `test3_xctestMetrics` CPU Time, s: **0.022** (±8.056 %)
- `test3_xctestMetrics` CPU Instructions Retired, kI: **0.0** (±0.0 %)
- `test3_xctestMetrics` Memory Peak Physical, kB: **42649.259** (±0.018 %)
- `testLaunchPerformance` Duration (AppLaunch), s: **1.114** (±5.555 %)

**Instruments Time Profiler, attached to the app during the probe**

- 2646 samples · by thread: TaskRunner 1539, Main Thread 1077, perf-watchdog 30
- main-thread hottest leaf functions: `uniquing_table_stack_retain_internal` 92, `__thread_stack_pcs` 62, `objc_msgSend` 46, `mach_msg2_trap` 32, `pthread_stack_frame_decode_np` 30, `A8_mark_constmask(BltDepth const*, BltOp const*, MODE)` 26
- Instruments **Hangs** detected: 3: 00:10.374.541 · 3.62 s · Severe Hang; 00:17.729.493 · 3.61 s · Severe Hang; 00:26.176.284 · 837.03 ms · Hang


### 4(ii) · Threading (iOS)

Probe tests: 6 (0 failed) · Thread Sanitizer run: 6 unit tests

**Tool self-check** (deliberate 300 ms stall, retain cycle and data race injected by `runToolSelfCheck`): hang watchdog ✅ detected · deallocation check ✅ detected · leaks ✅ detected · thread sanitizer ✅ detected

**UI hangs (main-thread watchdog, 20 ms pings, while driving the real screen)**

| Step | Duration | Worst main-thread stall | Stalls > 250 ms | Result line |
|---|---|---|---|---|
| ui | 1077 ms | 4 ms | 0 | WRONG (from 'background-thread'): |   → refused: UIKit called on 'thread-34819 [default]'  |
| heavyMain | 1370 ms | ❌ 347 ms | 1 | Heavy work on: main thread | Primes found: 41538 in 344 ms |
| serialParallel | 1864 ms | 2 ms | 0 | CPU cores: 5 | Serial:     451 ms, 1 thread(s) on 5 cores; total primes = 78498 |
| priorityQueue | 1137 ms | 6 ms | 0 | submitted: a(LOW) b(NORMAL) c(HIGH) d(LOW) e(VERY HIGH) f(NORMAL) | ran: e(VERY HIGH) → c( |
| qos | 1357 ms | 0 ms | 0 | avg finish: userInteractive = 226 ms, background = 267 ms (finished first: H4) | Done: qos |
| heavyBg + cancel | 2620 ms | 1 ms | 0 | Heavy work on: background queue (.userInitiated) | CANCELLED after 1550 ms (at 63 %) |

**Memory**

- deallocation checks: ✅ LabViewController after experiments, ✅ ThreadingEngine
- `leaks` on the live process: **0 leak root(s) from the app** (0 bytes) · total reported incl. self-check: 2 blocks
- `vmmap`: physical footprint 42.8M (peak 49.6M) · resident 171 → 173 MB during the probe · threads 9 → 8
- `heap` largest allocations: CFString ×6293 (1426 KB), CFString ×21120 (1403 KB), NSMutableDictionary ×1609 (740 KB), Class.methodCache._buckets ×1850 (595 KB), malloc ×1 (528 KB)

**Concurrency (Thread Sanitizer, Main Thread Checker)**

- ✅ no data races reported

**XCTest metrics**

- `test3_xctestMetrics` Memory Physical, kB: **5.461** (±141.421 %)
- `test3_xctestMetrics` CPU Cycles, kC: **0.0** (±0.0 %)
- `test3_xctestMetrics` Clock Monotonic Time, s: **0.301** (±8.74 %)
- `test3_xctestMetrics` CPU Time, s: **1.012** (±8.519 %)
- `test3_xctestMetrics` CPU Instructions Retired, kI: **0.0** (±0.0 %)
- `test3_xctestMetrics` Memory Peak Physical, kB: **47837.589** (±0.043 %)
- `testLaunchPerformance` Duration (AppLaunch), s: **1.033** (±3.677 %)

**Instruments Time Profiler, attached to the app during the probe**

- 8908 samples · by thread: ThreadingLab 7783, Main Thread 1108, perf-watchdog 17
- main-thread hottest leaf functions: `__thread_stack_pcs` 97, `uniquing_table_stack_retain_internal` 76, `pthread_stack_frame_decode_np` 51, `static Primes.isPrime(_:)` 51, `DYLD-STUB$$pthread_stack_frame_decode_np` 46, `objc_msgSend` 35
- Instruments **Hangs** detected: 2: 00:00.701.551 · 347.63 ms · Microhang; 00:13.209.729 · 2.10 s · Severe Hang


### 5 · Network layer (iOS)

Probe tests: 6 (0 failed) · Thread Sanitizer run: 7 unit tests

**Tool self-check** (deliberate 300 ms stall, retain cycle and data race injected by `runToolSelfCheck`): hang watchdog ✅ detected · deallocation check ✅ detected · leaks ✅ detected · thread sanitizer ✅ detected

**UI hangs (main-thread watchdog, 20 ms pings, while driving the real screen)**

| Step | Duration | Worst main-thread stall | Stalls > 250 ms | Result line |
|---|---|---|---|---|
| getPosts #1 | 481 ms | 51 ms | 0 | ✅ GET https://jsonplaceholder.typicode.com/posts?_limit=10 |
| getPost #1 | 355 ms | 15 ms | 0 | ✅ GET https://jsonplaceholder.typicode.com/posts/1 |
| getUsers #1 | 402 ms | 53 ms | 0 | ✅ GET https://jsonplaceholder.typicode.com/users |
| getMissing #1 | 357 ms | 6 ms | 0 | ❌ HTTP error |
| post #1 | 355 ms | 6 ms | 0 | ✅ POST https://jsonplaceholder.typicode.com/posts |
| getPosts #2 | 380 ms | 37 ms | 0 | ✅ GET https://jsonplaceholder.typicode.com/posts?_limit=10 |
| getPost #2 | 357 ms | 6 ms | 0 | ✅ GET https://jsonplaceholder.typicode.com/posts/1 |
| getUsers #2 | 371 ms | 35 ms | 0 | ✅ GET https://jsonplaceholder.typicode.com/users |
| getMissing #2 | 358 ms | 2 ms | 0 | ❌ HTTP error |
| post #2 | 353 ms | 4 ms | 0 | ✅ POST https://jsonplaceholder.typicode.com/posts |

**Memory**

- deallocation checks: ✅ NetworkViewController after requests, ✅ NetworkClient
- `leaks` on the live process: **0 leak root(s) from the app** (0 bytes) · total reported incl. self-check: 3 blocks
- `vmmap`: physical footprint 45.9M (peak 58.8M) · resident 187 → 185 MB during the probe · threads 10 → 9
- `heap` largest allocations: CFString ×21522 (1431 KB), CFString ×6326 (1429 KB), NSMutableDictionary ×1707 (832 KB), Class.methodCache._buckets ×2188 (751 KB), malloc ×1 (528 KB)

**Concurrency (Thread Sanitizer, Main Thread Checker)**

- ✅ no data races reported

**XCTest metrics**

- `test3_xctestMetrics` Memory Physical, kB: **10.923** (±70.711 %)
- `test3_xctestMetrics` CPU Cycles, kC: **0.0** (±0.0 %)
- `test3_xctestMetrics` Clock Monotonic Time, s: **0.015** (±2.321 %)
- `test3_xctestMetrics` CPU Time, s: **0.005** (±6.821 %)
- `test3_xctestMetrics` CPU Instructions Retired, kI: **0.0** (±0.0 %)
- `test3_xctestMetrics` Memory Peak Physical, kB: **46947.456** (±0.028 %)
- `testLaunchPerformance` Duration (AppLaunch), s: **1.097** (±2.652 %)

**Instruments Time Profiler, attached to the app during the probe**

- 796 samples · by thread: Main Thread 621, NetworkLayer 154, perf-watchdog 19, com.apple.NSURLConnectionLoader 2
- main-thread hottest leaf functions: `__thread_stack_pcs` 47, `uniquing_table_stack_retain_internal` 45, `DYLD-STUB$$pthread_stack_frame_decode_np` 28, `pthread_stack_frame_decode_np` 26, `objc_msgSend` 17, `TASCIIEncoder::Encode(bool)` 12
- Instruments **Hangs** detected: 1: 00:05.112.588 · 767.27 ms · Hang


