import XCTest
import UIKit
@testable import TaskRunner

/// Performance probe for the TaskRunner app: drives the real screen while measuring hangs,
/// checks that objects are freed, records XCTest metrics, then lets CI run `leaks` on this process.
final class PerfProbeTests: XCTestCase {

    override class func setUp() {
        super.setUp()
        PerfReport.shared = PerfReport(app: "TaskRunner (iOS)")
        PerfReport.shared.residentMBStart = ProcessFacts.residentMB()
        PerfReport.shared.threadsStart = ProcessFacts.threadCount()
        announceStart()
    }

    func test1_everyModeUnderTheHangWatchdog() {
        let vc = MainViewController()
        let window = host(vc)
        let summary = find(UILabel.self, id: "summary", in: vc.view)!
        let order: [RunMode] = [.asyncAwait, .asyncThreads, .syncBackground, .dependencies, .timeout, .failure, .race, .syncMain]
        for mode in order {
            measureStep(mode.rawValue, note: { summary.text?.components(separatedBy: "\n").last ?? "" }) {
                tap(mode.rawValue, in: vc.view)            // SYNC_MAIN blocks the main thread right here
                XCTAssertTrue(spin(timeout: 20) { summary.text?.hasPrefix("Done: \(mode.rawValue)") == true }, "\(mode) finished")
            }
        }
        window.rootViewController = nil
        window.isHidden = true
    }

    func test2_objectsAreFreed() {
        checkDeallocation("MainViewController after a run", make: { MainViewController() }) { vc in
            let w = host(vc)
            tap("ASYNC_AWAIT", in: vc.view)
            spin(timeout: 3)
            w.rootViewController = nil; w.isHidden = true
        }
        checkDeallocation("TaskEngine", make: { TaskEngine() }) { engine in _ = engine.runSyncOnCurrentThread() }
    }

    func test3_xctestMetrics() {
        let engine = TaskEngine()
        let options = XCTMeasureOptions(); options.iterationCount = 3
        measure(metrics: [XCTClockMetric(), XCTCPUMetric(), XCTMemoryMetric()], options: options) {
            let done = expectation(description: "async threads")
            engine.runAsyncThreads { _ in done.fulfill() }
            wait(for: [done], timeout: 10)
        }
    }

    func test8_toolSelfCheck() { runToolSelfCheck() }

    func test9_leaksInspection() {
        PerfReport.shared.residentMBEnd = ProcessFacts.residentMB()
        PerfReport.shared.threadsEnd = ProcessFacts.threadCount()
        PerfReport.shared.write()
        requestLeaksInspection()
    }
}
