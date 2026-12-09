import XCTest
import UIKit
import QuartzCore

/// Shared performance probes, compiled into every app's (hosted) unit-test target.
/// The tests run INSIDE the app process, so the app's real view controllers can be driven.

// MARK: - Main-thread hang watchdog

/// A background thread pings the main thread every 20 ms and measures how long the answer takes.
/// The answer is late exactly when the main thread is busy, which is when the UI cannot respond.
final class MainThreadWatchdog {
    private let lock = NSLock()
    private var running = false
    private var latencies: [Double] = []

    func start() {
        lock.lock(); running = true; latencies = []; lock.unlock()
        let thread = Thread { [weak self] in
            while let self, self.isRunning {
                let sem = DispatchSemaphore(value: 0)
                let t0 = CACurrentMediaTime()
                DispatchQueue.main.async { sem.signal() }
                if sem.wait(timeout: .now() + 30) == .timedOut { self.add(30_000); continue }
                self.add((CACurrentMediaTime() - t0) * 1000)
                Thread.sleep(forTimeInterval: 0.02)
            }
        }
        thread.name = "perf-watchdog"
        thread.start()
    }

    private var isRunning: Bool { lock.lock(); defer { lock.unlock() }; return running }
    private func add(_ ms: Double) { lock.lock(); latencies.append(ms); lock.unlock() }

    /// Stops and returns the stats of this window.
    func stop() -> HangStats {
        lock.lock(); running = false; let l = latencies; lock.unlock()
        return HangStats(latencies: l)
    }
}

struct HangStats: Codable {
    let pings: Int, maxMs: Int, over100ms: Int, over250ms: Int, over2s: Int
    init(latencies: [Double]) {
        pings = latencies.count
        maxMs = Int(latencies.max() ?? 0)
        over100ms = latencies.filter { $0 > 100 }.count
        over250ms = latencies.filter { $0 > 250 }.count      // Apple counts ≥ 250 ms as a hang
        over2s = latencies.filter { $0 > 2000 }.count
    }
}

// MARK: - Report written for CI

final class PerfReport: Codable {
    struct Step: Codable { let name: String; let ms: Int; let hang: HangStats; var note: String = "" }
    struct Dealloc: Codable { let object: String; let deallocated: Bool }
    var app: String
    var steps: [Step] = []
    var deallocations: [Dealloc] = []
    var residentMBStart: Double = 0
    var residentMBEnd: Double = 0
    var threadsStart: Int = 0
    var threadsEnd: Int = 0
    var selfCheck = false
    init(app: String) { self.app = app }

    static var shared: PerfReport!

    func write() {
        let data = try! JSONEncoder().encode(self)
        print("PERF_REPORT_JSON " + String(decoding: data, as: UTF8.self))   // also in the xcodebuild log
        if let dir = ProcessInfo.processInfo.environment["PERF_DIR"] {
            try? data.write(to: URL(fileURLWithPath: dir).appendingPathComponent("probe-report.json"))
        }
    }
}

// MARK: - Process facts

enum ProcessFacts {
    static func residentMB() -> Double {
        var info = mach_task_basic_info()
        var count = mach_msg_type_number_t(MemoryLayout<mach_task_basic_info>.size) / 4
        let kr = withUnsafeMutablePointer(to: &info) {
            $0.withMemoryRebound(to: integer_t.self, capacity: Int(count)) { task_info(mach_task_self_, task_flavor_t(MACH_TASK_BASIC_INFO), $0, &count) }
        }
        return kr == KERN_SUCCESS ? Double(info.resident_size) / 1_048_576 : 0
    }

    static func threadCount() -> Int {
        var list: thread_act_array_t?
        var count: mach_msg_type_number_t = 0
        guard task_threads(mach_task_self_, &list, &count) == KERN_SUCCESS, let list else { return 0 }
        vm_deallocate(mach_task_self_, vm_address_t(UInt(bitPattern: list)), vm_size_t(Int(count) * MemoryLayout<thread_t>.stride))
        return Int(count)
    }
}

// MARK: - Driving real screens

extension XCTestCase {

    /// Spins the main run loop (timers, async blocks, animations keep running) until `done` or timeout.
    @discardableResult
    func spin(timeout: TimeInterval, until done: () -> Bool = { false }) -> Bool {
        let end = Date().addingTimeInterval(timeout)
        while Date() < end {
            if done() { return true }
            RunLoop.main.run(until: Date().addingTimeInterval(0.05))
        }
        return done()
    }

    func host(_ vc: UIViewController) -> UIWindow {
        let window = UIWindow(frame: UIScreen.main.bounds)
        window.rootViewController = vc
        window.makeKeyAndVisible()
        spin(timeout: 0.5)                       // viewDidLoad / viewDidAppear, timers start
        return window
    }

    func find<T: UIView>(_ type: T.Type, id: String, in root: UIView) -> T? {
        if let v = root as? T, v.accessibilityIdentifier == id { return v }
        for sub in root.subviews { if let hit = find(type, id: id, in: sub) { return hit } }
        return nil
    }

    func tap(_ id: String, in root: UIView, file: StaticString = #filePath, line: UInt = #line) {
        guard let button = find(UIButton.self, id: id, in: root) else { XCTFail("no button \(id)", file: file, line: line); return }
        button.sendActions(for: .touchUpInside)                 // runs the UIAction like a real tap
    }

    /// Runs one UI step under the watchdog and records it in the report.
    func measureStep(_ name: String, note: (() -> String)? = nil, _ body: () -> Void) {
        let dog = MainThreadWatchdog()
        dog.start()
        let t0 = CACurrentMediaTime()
        body()
        let ms = Int((CACurrentMediaTime() - t0) * 1000)
        spin(timeout: 0.1)
        let stats = dog.stop()
        PerfReport.shared.steps.append(.init(name: name, ms: ms, hang: stats, note: note?() ?? ""))
        print("PERF_STEP \(name): \(ms) ms, worst main-thread stall \(stats.maxMs) ms, hangs>250ms \(stats.over250ms)")
    }

    /// Creates an object, uses it, drops every strong reference, and checks that it is really freed.
    func checkDeallocation<T: AnyObject>(_ name: String, make: () -> T, use: (T) -> Void = { _ in }) {
        weak var weakRef: T?
        autoreleasepool {
            let obj = make()
            weakRef = obj
            use(obj)
        }
        spin(timeout: 1.0) { weakRef == nil }
        PerfReport.shared.deallocations.append(.init(object: name, deallocated: weakRef == nil))
        print("PERF_DEALLOC \(name): \(weakRef == nil ? "freed" : "STILL ALIVE (leak / retain cycle)")")
    }

    /// Lets the host (CI) run `leaks`, `heap` and `vmmap` against THIS live process, then continues.
    func requestLeaksInspection() {
        guard let dir = ProcessInfo.processInfo.environment["PERF_DIR"] else { print("PERF_DIR not set: skipping leaks"); return }
        let base = URL(fileURLWithPath: dir)
        let done = base.appendingPathComponent("leaks-done")
        try? FileManager.default.removeItem(at: done)
        try? "\(ProcessInfo.processInfo.processIdentifier)".write(to: base.appendingPathComponent("leaks-request"), atomically: true, encoding: .utf8)
        print("PERF_LEAKS requested for pid \(ProcessInfo.processInfo.processIdentifier)")
        let ok = spin(timeout: 240) { FileManager.default.fileExists(atPath: done.path) }
        print("PERF_LEAKS host inspection \(ok ? "finished" : "timed out")")
    }
}

// MARK: - Tool self-check (positive controls)

/// Leaked ON PURPOSE: the closure captures `self` strongly, so this object can never be freed.
final class PerfDeliberateCycle {
    var closure: (() -> Void)?
    let payload = [UInt8](repeating: 1, count: 4096)
    init() { closure = { _ = self.payload } }
}

/// Raced ON PURPOSE: two threads write `value` without synchronization (Thread Sanitizer must report it).
final class PerfDeliberateRace { var value = 0 }

extension XCTestCase {
    /// Proves that every tool is active in this app: a hang the watchdog must see, an object the
    /// deallocation check and `leaks` must report, and a data race Thread Sanitizer must report.
    /// Everything here is labelled "self-check" in the report and never counted against the app.
    func runToolSelfCheck() {
        PerfReport.shared.selfCheck = true
        measureStep("self-check: 300 ms sleep on the main thread") { Thread.sleep(forTimeInterval: 0.3) }
        checkDeallocation("self-check: deliberate retain cycle", make: { PerfDeliberateCycle() })
        let box = PerfDeliberateRace()
        DispatchQueue.concurrentPerform(iterations: 2) { _ in for _ in 0..<1000 { box.value += 1 } }
        print("PERF_SELFCHECK race value \(box.value)")
    }

    /// Tells the host this process is up, so Instruments can attach to it while the probe runs.
    static func announceStart() {
        guard let dir = ProcessInfo.processInfo.environment["PERF_DIR"] else { return }
        try? "\(ProcessInfo.processInfo.processIdentifier)".write(
            to: URL(fileURLWithPath: dir).appendingPathComponent("started"), atomically: true, encoding: .utf8)
        Thread.sleep(forTimeInterval: 8)            // give xctrace time to attach before the first step
    }
}
