# Performance lab: leaks, UI hangs and concurrency (Android training assignment 10)

Performance tools run on **all 12 sample apps** from assignments 1–8: 8 Android apps and 4 iOS apps.

* **Android:** LeakCanary, StrictMode, a main-Looper hang monitor, Perfetto system traces, `dumpsys gfxinfo`/`meminfo`, thread inventory.
* **iOS:** a main-thread hang watchdog, deallocation checks, `leaks`/`heap`/`vmmap`, Thread Sanitizer, Main Thread Checker, Instruments Time Profiler + Hangs, XCTest metrics, launch time.

Every run includes a self-check that proves each tool is active in each app. GitHub Actions runs everything on every push; results go to the `results` branch.

See **[REPORT.md](REPORT.md)** for the results and findings, and `docs/latest-results.md` for every app's full details.
