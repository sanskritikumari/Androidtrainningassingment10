# Assignment 10 report: performance tools on every sample app

**Task:** for every earlier sample project, run performance tools and measure memory leaks, UI hangs, concurrency and related problems.
**Repository:** `Androidtrainningassingment10`. GitHub Actions runs everything on each push; raw outputs go to the `results` branch (copy in `docs/latest-results.md`).

**Scope:** all 12 apps.
* 8 Android apps (assignments 1, 2, 3, 4, 4(ii), 5, 7, 8) on an Android 10 emulator (API 29, 4 cores).
* 4 iOS apps (assignments 3, 4, 4(ii), 5) on the iOS Simulator.

## 1. Bottom line

| | Android (8 apps) | iOS (4 apps) |
|---|---|---|
| **Memory leaks** | **0** app leaks (LeakCanary, after each of 30 tests) | **0** leaked objects (`leaks`); every screen freed (11 deallocation checks) |
| **UI hangs** | 1 deliberate (TaskRunner `SYNC_MAIN`, 3.8 s); the worst unintended frame is 5.9 s (Jetpack Shop components gallery, first composition on a software-rendered emulator) | 2 deliberate (TaskRunner `SYNC_MAIN` 3.6 s, ThreadingLab `heavyMain` 0.35 s); every other step stayed under 100 ms |
| **Main-thread misuse** | 342 StrictMode disk operations on the main thread, all from two apps: LifecycleDemo's trace logger (332) and ConceptsDemo's `Prefs` (10) | Main Thread Checker: **0** UI calls from background threads |
| **Concurrency** | Perfetto: up to **4 app threads on 4 CPUs at once**; ThreadingLab and Jetpack Shop keep ≥2 threads busy about 40 % of the time | Thread Sanitizer: **1** race, the deliberate unsynchronised counter in TaskRunner `runRace` |
| **Thread leaks** | NetworkLayer leaks a 4-thread pool per `MainActivity` | thread counts stable |

**Every tool was proven to be working in every app.** Each run includes a *positive control* that injects one problem of each kind:
* **Android:** a leaked object, a disk write on the main thread, and a 300 ms main-thread stall.
* **iOS:** a 300 ms stall, a retain cycle, and a data race.

All 12 apps show ✅ in the "Tools verified" column below. A "0" therefore means "measured and nothing found", not "the tool did not run". The injected items are reported separately and never counted against an app.

## 2. Tools and what each one measures

| Concern | Android | iOS |
|---|---|---|
| Memory leaks | **LeakCanary 2.14**: after every test, forces GC, waits for watched objects (activities, fragments, views, ViewModels), dumps and analyses the heap when something is retained | **Deallocation checks** (weak reference must become `nil` after use) + Apple's **`leaks`**, **`heap`** and **`vmmap`** run from macOS against the live app process, with malloc stack logging |
| UI hangs | **Main-Looper monitor**: times every message the UI thread dispatches (>250 ms, >700 ms frozen, >5 s ANR level) · **Perfetto** `Choreographer#doFrame` durations · **dumpsys gfxinfo** frame stats | **Main-thread watchdog** (pings every 20 ms) for each step of driving the real screen · **Instruments (xctrace) Hangs** · XCTest clock metric |
| Main-thread misuse | **StrictMode** thread policy (disk, network, slow calls, unbuffered I/O) + VM policy (leaked closeables, cursors, receivers, activities) | **Main Thread Checker** (UI APIs called off the main thread) |
| Concurrency | **Perfetto system trace**: scheduler events → threads per app, CPU time per thread, peak and average number of app threads running *simultaneously*, main-thread state (running / runnable / sleeping / I/O) | **Thread Sanitizer** over every unit test + the probe (data races, Swift access races) · **Instruments Time Profiler** samples per thread |
| Memory size, threads | **dumpsys meminfo** (PSS, heaps, Activities/Views still alive) + thread inventory at start and end | resident memory and thread count during the probe, `vmmap` footprint, `heap` top allocations, XCTest memory metric |
| Speed | test durations, CPU per thread (Perfetto) | **XCTest** clock/CPU/memory metrics, **app launch time** (XCTApplicationLaunchMetric) |

### How the tools are attached without changing the apps
* **Android:** a Gradle **init script** (`perf/android/perf.init.gradle`) adds three things to each app at build time: LeakCanary, a JUnit `RunListener` (`PerfRunListener`) and the self-check test. The app's **own UI tests** from earlier assignments then drive the app. `run_with_perfetto.sh` records a Perfetto trace for the whole run, and `analyze_android.py` turns the listener JSON and the trace (queried with Perfetto's trace processor) into the report.
* **iOS:** a profiling test (`PerfProbeTests`) and `perf/ios/PerfSupport.swift` are added to each app's unit-test target. For LifecycleDemo, which had only UI tests, a unit-test target was created. Hosted tests run inside the app process, so they can drive the real view controllers. A host script handles two things:
  * When the probe starts, it attaches **Instruments** to the live process.
  * At the end, it runs **`leaks`/`heap`/`vmmap`** against that process; the test waits for this through a file handshake.

  A second build with **Thread Sanitizer** reruns all unit tests.

## 3. Results

### Android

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

### iOS

| App | Probe tests | Tools verified | Steps with hangs >250 ms | Worst stall | Objects not freed | `leaks` (app roots) | Races (TSan) | Main Thread Checker | Instruments hangs | Launch time | Footprint |
|---|---|---|---|---|---|---|---|---|---|---|---|
| 3 · Lifecycle (iOS) | 6/6 | ✅ | 0 of 4 | 91 ms (present + dismiss sheet ×5) | 0 of 3 | 0 (0 B) | 0 | 0 | 1 | 1.042 s | 47.1M |
| 4 · Sync vs async (iOS) | 6/6 | ✅ | 1 of 8 | 3615 ms (SYNC_MAIN) | 0 of 2 | 0 (0 B) | 1 | 0 | 3 | 1.114 s | 41.8M |
| 4(ii) · Threading (iOS) | 6/6 | ✅ | 1 of 6 | 347 ms (heavyMain) | 0 of 2 | 0 (0 B) | 0 | 0 | 2 | 1.033 s | 42.8M |
| 5 · Network layer (iOS) | 6/6 | ✅ | 0 of 10 | 53 ms (getUsers #1) | 0 of 2 | 0 (0 B) | 0 | 0 | 1 | 1.097 s | 45.9M |

How to read these:
* **Tests**: the app's own instrumented tests from its assignment; all passed with the probes attached.
* **StrictMode by app**: test code and test infrastructure are excluded. For example, the screenshot code in the tests writes to disk on the main thread.
* **Main msgs**: Espresso's own actions are excluded, because they loop the main thread internally while waiting for the app. Perfetto's frame times are the more precise hang measure.
* **Janky (gfxinfo):** the emulator renders with a **software GPU** (SwiftShader), so almost every frame misses 16 ms. Absolute frame times are pessimistic; the **outliers** (frames >700 ms) and the comparison between apps are what count.
* **Instruments hangs** includes the 300 ms self-check and stalls the probe causes on purpose. For example, the deallocation and metric tests call blocking engine functions on the main thread. The per-step watchdog table in `docs/latest-results.md` shows which step caused each stall.

## 4. Findings

### Expected (deliberate demonstrations in the apps), correctly detected
| App | What the tools saw |
|---|---|
| 4 Sync vs async (both) | `SYNC_MAIN` blocks the main thread: **3.8 s** Looper message on Android, **3.6 s** stall on iOS (watchdog), **3.62 s "Severe Hang"** in Instruments. Every async mode kept the main thread under 10 ms. |
| 4 Sync vs async (iOS) | **Thread Sanitizer: Swift access race in `TaskEngine.runRace()`**, the intentionally unsynchronised counter. The actor-based counter next to it is race-free. |
| 4(ii) Threading (both) | "Heavy work on the main thread" froze the UI: **347 ms** on iOS (watchdog + Instruments "Microhang"), about 1.1 s on Android. The background version with progress and cancel never stalled the main thread (≤ 1 ms). |

### Real issues the tools found
| # | App | Finding | Evidence | Fix |
|---|---|---|---|---|
| 1 | 3 Lifecycle (both platforms) | The trace logger writes to the trace file **synchronously on the main thread for every lifecycle callback**. | Android StrictMode: **166 disk reads + 164 disk writes** at `LifecycleLog.log:58`. iOS: open/write/close every time (`__open`, `close` among the hottest main-thread functions); 2,000 log calls take **0.28 s** (140 µs each). | Buffer entries and write on a background queue (or batch on the existing 250 ms refresh). |
| 2 | 3 Lifecycle (iOS) | The in-memory log **never shrinks**: +165 entries for 20 screen cycles. After the run, `heap` shows the entry array as one of the largest allocations (**768 KB**). | probe step "lifecycle log growth", `heap` top allocations | Keep a ring buffer of the last N entries on screen; the file already has everything. |
| 3 | 1 Android concepts | `Prefs.sp()` reads **SharedPreferences on the main thread** (first access loads the file from disk). | StrictMode: **10 `DiskReadViolation`** at `util.Prefs.sp:14` | Read once off the main thread, or migrate to DataStore (as TaskFlow 2.0 did). |
| 4 | 5 Network layer (Android) | `MainActivity` creates a new `ApiClient` with **`Executors.newFixedThreadPool(4)` per activity instance and never shuts it down**. | thread inventory: `pool-#-thread-#` **+4** after one run; code: `private val api = ApiClient(...)` in `MainActivity`, no `shutdown()` | Share one client (application scope), or call `shutdown()` in `onDestroy`. |
| 5 | 7 Jetpack Shop | The **slowest frame of all apps: 5.85 s**, when the components gallery is composed for the first time. A `Recomposer:recompose` slice alone takes 1.5 s. | Perfetto `Choreographer#doFrame` max, Looper monitor (in `t6_componentsGalleryAndCustomViews`) | Inflated by the software-GPU emulator, but still the heaviest screen: split the gallery into a `LazyColumn` of sections so it composes on demand. |

### Healthy everywhere
* **No leaked activities, fragments, views or ViewModels** in any Android app: 0 LeakCanary findings, and `meminfo` shows **0 Activities and 0 Views alive** at the end of every run.
* **No leaked objects on iOS**: `leaks` found only the deliberate self-check cycle, and every screen and engine was deallocated after use.
* **No unexpected data races** (TSan) and **no UI calls from background threads** (Main Thread Checker) in any iOS app. ThreadingLab's "update the UI from a background thread" demo hops back to the main queue correctly.
* **Concurrency is real where it should be:** Perfetto shows up to 4 app threads on 4 CPUs simultaneously. Two or more threads ran 40 % of the time in ThreadingLab (parallel prime counting) and Jetpack Shop (Compose + RenderThread + JIT).
* **Launch times** on the simulator are 1.03–1.11 s (XCTest launch metric, 3 iterations).

## 5. Limits of these measurements
* **Software rendering:** the Android emulator uses SwiftShader, so frame times are slower than on real phones. The tables are good for comparing apps and finding outliers, not for absolute jank numbers.
* **Malloc stack logging:** on iOS it is enabled so that `leaks` can show stacks, and it slows allocation. That is why `__thread_stack_pcs`/`uniquing_table…` appear in the Time Profiler.
* **What the tools can see:** they only observe what the tests exercise. Android uses each app's own UI tests; iOS uses the probe's scenarios, which tap every button and screen.
* **Thread Sanitizer** only finds races on paths that actually run concurrently during the tests.

## 6. Project layout
```
apps/android/a1-concepts … a8-config     the 8 Android apps (unchanged copies)
apps/ios/a3-lifecycle … a5-network       the 4 iOS apps + PerfProbeTests in their unit-test targets
perf/android/perf.init.gradle            attaches LeakCanary + PerfRunListener + self-check to any app
perf/android/src/perf/                   PerfRunListener.kt (StrictMode, Looper monitor, LeakCanary, gfxinfo, meminfo, threads), PerfToolSelfCheckTest.kt
perf/android/perfetto.pbtx, run_with_perfetto.sh, analyze_android.py
perf/ios/PerfSupport.swift               watchdog, screen driver, deallocation check, leaks handshake, self-check
perf/ios/PerfLaunchUITests.swift         launch-time metric
perf/ios/leaks_watcher.sh, run_ios_perf.sh, analyze_ios.py
perf/summarize.py                        merges all apps into SUMMARY.md
.github/workflows/perf.yml               8 Android jobs + 4 iOS jobs + summary
```

## 7. How to run locally
* **Android** (an emulator or device connected), from `apps/android/<app>`:
  ```
  ../../../perf/android/run_with_perfetto.sh connectedDebugAndroidTest out
  python3 ../../../perf/android/analyze_android.py "<name>" <package> out
  ```
  Open `out/trace.pftrace` in https://ui.perfetto.dev to see the timeline. LeakCanary's own app ("Leaks") is installed with the debug build.
* **iOS** (a simulator booted, `SIM_UDID` exported):
  ```
  perf/ios/run_ios_perf.sh apps/ios/<app> <Scheme> <UnitTests> <UITests> <bundle id> out
  python3 perf/ios/analyze_ios.py "<name>" out
  ```
  Open the `.trace` in Instruments to inspect the Time Profiler and Hangs tracks.
