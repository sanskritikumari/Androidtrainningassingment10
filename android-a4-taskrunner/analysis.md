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

