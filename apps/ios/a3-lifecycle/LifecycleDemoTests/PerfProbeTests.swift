import XCTest
import UIKit
@testable import LifecycleDemo

/// Performance probe for LifecycleDemo: navigation and modal cycles under the hang watchdog,
/// screens freed after use, and growth of the in-memory lifecycle log.
final class PerfProbeTests: XCTestCase {

    override class func setUp() {
        super.setUp()
        PerfReport.shared = PerfReport(app: "LifecycleDemo (iOS)")
        PerfReport.shared.residentMBStart = ProcessFacts.residentMB()
        PerfReport.shared.threadsStart = ProcessFacts.threadCount()
        announceStart()
    }

    func test1_navigationCyclesUnderTheHangWatchdog() {
        let nav = UINavigationController(rootViewController: ScreenAViewController())
        let window = host(nav)
        let entriesBefore = LifecycleLog.shared.entries.count
        measureStep("push + pop Screen B ×10") {
            for _ in 0..<10 {
                nav.pushViewController(ScreenBViewController(), animated: true); spin(timeout: 0.6)
                nav.popViewController(animated: true); spin(timeout: 0.6)
            }
        }
        measureStep("present + dismiss sheet ×5") {
            for _ in 0..<5 {
                nav.present(ModalViewController(style: .pageSheet), animated: true); spin(timeout: 0.8)
                nav.dismiss(animated: true); spin(timeout: 0.8)
            }
        }
        measureStep("present + dismiss full screen ×5") {
            for _ in 0..<5 {
                nav.present(ModalViewController(style: .fullScreen), animated: true); spin(timeout: 0.8)
                nav.dismiss(animated: true); spin(timeout: 0.8)
            }
        }
        let grown = LifecycleLog.shared.entries.count - entriesBefore
        PerfReport.shared.steps.append(.init(name: "lifecycle log growth", ms: 0, hang: HangStats(latencies: []),
                                             note: "+\(grown) entries kept in memory for 20 screen cycles (never trimmed)"))
        window.rootViewController = nil
        window.isHidden = true
    }

    func test2_screensAreFreed() {
        checkDeallocation("ScreenBViewController after push/pop", make: { ScreenBViewController() }) { b in
            let nav = UINavigationController(rootViewController: ScreenAViewController())
            let w = host(nav)
            nav.pushViewController(b, animated: false); spin(timeout: 0.5)
            nav.popViewController(animated: false); spin(timeout: 0.5)
            w.rootViewController = nil; w.isHidden = true
        }
        checkDeallocation("ModalViewController after dismiss", make: { ModalViewController(style: .pageSheet) }) { m in
            let root = ScreenAViewController()
            let w = host(root)
            root.present(m, animated: false); spin(timeout: 0.5)
            root.dismiss(animated: false); spin(timeout: 0.5)
            w.rootViewController = nil; w.isHidden = true
        }
        checkDeallocation("ScreenAViewController in a navigation stack", make: { ScreenAViewController() }) { a in
            let w = host(UINavigationController(rootViewController: a))
            w.rootViewController = nil; w.isHidden = true
        }
    }

    func test3_xctestMetrics() {
        let options = XCTMeasureOptions(); options.iterationCount = 3
        measure(metrics: [XCTClockMetric(), XCTCPUMetric(), XCTMemoryMetric()], options: options) {
            for i in 0..<2_000 { LifecycleLog.shared.log(.job, "Perf", "event \(i)") }   // logging cost incl. file append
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
