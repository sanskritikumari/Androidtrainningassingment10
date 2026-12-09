import XCTest
import UIKit
@testable import NetworkLayer

/// Performance probe for NetworkLayer: every live request under the hang watchdog.
final class PerfProbeTests: XCTestCase {

    override class func setUp() {
        super.setUp()
        PerfReport.shared = PerfReport(app: "NetworkLayer (iOS)")
        PerfReport.shared.residentMBStart = ProcessFacts.residentMB()
        PerfReport.shared.threadsStart = ProcessFacts.threadCount()
        announceStart()
    }

    func test1_everyRequestUnderTheHangWatchdog() {
        let vc = NetworkViewController()
        let window = host(vc)
        let status = find(UILabel.self, id: "status", in: vc.view)!
        for round in 1...2 {                                   // twice: the 2nd round shows steady state
            for id in ["getPosts", "getPost", "getUsers", "getMissing", "post"] {
                measureStep("\(id) #\(round)", note: { status.text?.components(separatedBy: "\n").first ?? "" }) {
                    tap(id, in: vc.view)
                    XCTAssertTrue(spin(timeout: 30) { !(status.text ?? "").hasPrefix("Sending") }, "\(id) answered")
                    spin(timeout: 0.3)
                }
            }
        }
        window.rootViewController = nil
        window.isHidden = true
    }

    func test2_objectsAreFreed() {
        checkDeallocation("NetworkViewController after requests", make: { NetworkViewController() }) { vc in
            let w = host(vc)
            let status = find(UILabel.self, id: "status", in: vc.view)!
            tap("getPost", in: vc.view)
            spin(timeout: 20) { !(status.text ?? "").hasPrefix("Sending") }
            w.rootViewController = nil; w.isHidden = true
        }
        checkDeallocation("NetworkClient", make: { NetworkClient() }) { _ in }
    }

    func test3_xctestMetrics() {
        let api = JSONPlaceholderAPI()
        let options = XCTMeasureOptions(); options.iterationCount = 3
        measure(metrics: [XCTClockMetric(), XCTCPUMetric(), XCTMemoryMetric()], options: options) {
            let done = expectation(description: "users")
            Task { _ = try? await api.users(); done.fulfill() }
            wait(for: [done], timeout: 30)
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
