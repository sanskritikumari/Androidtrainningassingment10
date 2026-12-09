import XCTest

/// App launch time, measured by XCTest the same way Xcode's Organizer reports it.
final class PerfLaunchUITests: XCTestCase {
    func testLaunchPerformance() {
        let options = XCTMeasureOptions(); options.iterationCount = 3
        measure(metrics: [XCTApplicationLaunchMetric()], options: options) {
            XCUIApplication().launch()
        }
    }
}
