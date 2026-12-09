import XCTest
import UIKit
@testable import ThreadingLab

/// Performance probe for ThreadingLab: every experiment button under the hang watchdog.
final class PerfProbeTests: XCTestCase {

    override class func setUp() {
        super.setUp()
        PerfReport.shared = PerfReport(app: "ThreadingLab (iOS)")
        PerfReport.shared.residentMBStart = ProcessFacts.residentMB()
        PerfReport.shared.threadsStart = ProcessFacts.threadCount()
        announceStart()
    }

    /// Waits until the output label changed and then stayed the same for `quiet` seconds.
    private func waitForResult(_ label: UILabel, from before: String?, timeout: TimeInterval = 40, quiet: TimeInterval = 1.0) {
        var last = label.text, stableSince = Date()
        _ = spin(timeout: timeout) {
            if label.text != last { last = label.text; stableSince = Date() }
            return label.text != before && Date().timeIntervalSince(stableSince) > quiet
        }
    }

    func test1_everyExperimentUnderTheHangWatchdog() {
        let vc = LabViewController()
        let window = host(vc)
        let output = find(UILabel.self, id: "output", in: vc.view)!
        let note = { output.text?.components(separatedBy: "\n").prefix(2).joined(separator: " | ") ?? "" }
        for id in ["ui", "heavyMain", "serialParallel", "priorityQueue", "qos"] {
            measureStep(id, note: note) {
                let before = output.text
                tap(id, in: vc.view)                       // heavyMain blocks the main thread right here
                waitForResult(output, from: before)
            }
        }
        measureStep("heavyBg + cancel", note: note) {
            let before = output.text
            tap("heavyBg", in: vc.view)
            spin(timeout: 1.5)                             // background work + progress updates
            tap("cancel", in: vc.view)
            waitForResult(output, from: before)
        }
        window.rootViewController = nil
        window.isHidden = true
    }

    func test2_objectsAreFreed() {
        checkDeallocation("LabViewController after experiments", make: { LabViewController() }) { vc in
            let w = host(vc)
            tap("priorityQueue", in: vc.view)
            spin(timeout: 3)
            w.rootViewController = nil; w.isHidden = true
        }
        checkDeallocation("ThreadingEngine", make: { ThreadingEngine() }) { _ = $0.priorityQueue() }
    }

    func test3_xctestMetrics() {
        let engine = ThreadingEngine()
        let options = XCTMeasureOptions(); options.iterationCount = 3
        measure(metrics: [XCTClockMetric(), XCTCPUMetric(), XCTMemoryMetric()], options: options) {
            _ = engine.parallel()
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
