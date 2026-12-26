import Foundation
#if canImport(CoreGraphics)
import CoreGraphics
#endif
import HappyLayout
import XCTest

/// The New Tab page's list over new work's composer: Thread, Channel and DM
/// from the top, over Go to or a finder, whichever Start is picked.
final class NewTabLayoutTests: XCTestCase {
    private typealias M = NewTabLayout.Metrics
    private let composer = CGRect(x: 8, y: 729, width: 386, height: 103)

    /// Under a header whose foot is at 116, the composer's top at `y`.
    private func layout(_ y: CGFloat = 729, finder: Bool = false, finderHeight: CGFloat = 0, goTo: CGFloat = 1, held: CGFloat = 0) -> NewTabLayout {
        NewTabLayout(width: 402, top: 116, composer: CGRect(x: 8, y: y, width: 386, height: 103), finder: finder, finderHeight: finderHeight, goTo: goTo, held: held)
    }

    func testThreadsListRunsFromTheHeaderToTheComposer() {
        let layout = layout()
        XCTAssertEqual(layout.area, CGRect(x: 0, y: 116, width: 402, height: 613))
        XCTAssertEqual(layout.frame, layout.area)
        XCTAssertEqual(layout.starts, [
            CGRect(x: 0, y: 4, width: 402, height: 56),
            CGRect(x: 0, y: 60, width: 402, height: 56),
            CGRect(x: 0, y: 116, width: 402, height: 56),
        ])
        XCTAssertEqual(layout.places, CGRect(x: 0, y: 172, width: 402, height: 504))
        XCTAssertEqual(layout.placeRows.count, 9)
        XCTAssertEqual(layout.placeRows.first, CGRect(x: 0, y: 0, width: 402, height: 56))
        XCTAssertEqual(layout.placeRows.last, CGRect(x: 0, y: 448, width: 402, height: 56))
        XCTAssertEqual(layout.contentHeight, 684)
        XCTAssertEqual(layout.maxOffset, 71)
        XCTAssertTrue(layout.scrolls)
        XCTAssertEqual(layout.placesAlpha, 1)
    }

    /// With room for all of it the list stays at the top, and doesn't scroll.
    func testWithRoomTheListStaysAtTheTop() {
        let layout = layout(1000)
        XCTAssertEqual(layout.starts[0].minY, M.top)
        XCTAssertFalse(layout.scrolls)
        XCTAssertEqual(layout.contentHeight, layout.area.height)
    }

    func testAFindersListEndsAtItsTargetRow() {
        let layout = layout(finder: true, finderHeight: 256)
        XCTAssertEqual(layout.target, CGRect(x: 16, y: 687, width: 370, height: 36))
        XCTAssertEqual(layout.area, CGRect(x: 0, y: 116, width: 402, height: 571))
        XCTAssertEqual(layout.frame, CGRect(x: 0, y: 116, width: 402, height: 613))
        XCTAssertEqual(layout.targetInFrame, CGRect(x: 16, y: 571, width: 370, height: 36))
        XCTAssertEqual(layout.field, CGRect(x: 16, y: 10, width: 370, height: 36))
        XCTAssertEqual(layout.rows, CGRect(x: 0, y: 56, width: 402, height: 515))
        XCTAssertEqual(layout.finder(at: 0), CGRect(x: 0, y: 172, width: 402, height: 571))
        // 172 of Starts, the field's 56, its rows and 8 fit in 571.
        XCTAssertFalse(layout.scrolls)
        XCTAssertEqual(layout.reveal, 0)
    }

    /// The Starts are where they are whichever is picked, wherever the
    /// composer is, however much of Go to there is.
    func testNothingMovesTheStarts() {
        let rest = layout().starts
        for y in stride(from: CGFloat(100), through: 900, by: 7) {
            for finder in [false, true] {
                for goTo in [CGFloat(0), 0.3, 1] {
                    let layout = layout(y, finder: finder, finderHeight: 1000, goTo: goTo)
                    XCTAssertEqual(layout.starts, rest, "y \(y)")
                    XCTAssertEqual(layout.places.minY, rest[2].maxY, "y \(y)")
                    XCTAssertEqual(layout.finder(at: 0).minY, rest[2].maxY, "y \(y)")
                }
            }
        }
    }

    /// Never above the header's foot, nor under the composer or the target
    /// row over it: the scroll view is between the two and clips the rest.
    func testNothingGoesAboveTheHeaderOrUnderTheComposer() {
        for y in stride(from: CGFloat(60), through: 900, by: 3) {
            let thread = layout(y), channel = layout(y, finder: true, finderHeight: 600)
            for layout in [thread, channel] {
                XCTAssertEqual(layout.area.minY, 116, "y \(y)")
                XCTAssertGreaterThanOrEqual(layout.area.height, 0, "y \(y)")
            }
            XCTAssertEqual(thread.area.maxY, max(116, y), "y \(y)")
            XCTAssertEqual(channel.area.maxY, max(116, channel.target.minY), "y \(y)")
            XCTAssertLessThanOrEqual(channel.target.maxY, y - M.targetToComposer, "y \(y)")
        }
    }

    /// Scrolled to its end the last row shows whole, over the bottom margin.
    func testTheLastRowShowsWholeAtTheEnd() {
        for y in stride(from: CGFloat(330), through: 780, by: 9) {
            let thread = layout(y)
            XCTAssertEqual(thread.places.maxY - thread.maxOffset, min(676, thread.area.height - M.bottom), accuracy: 0.001, "y \(y)")
            let channel = layout(y, finder: true, finderHeight: 1200)
            let end = channel.finder(at: channel.maxOffset)
            let last = end.minY + channel.rows.minY + 1200 - channel.rowsOffset(at: channel.maxOffset) - channel.maxOffset
            XCTAssertEqual(last, channel.area.height - M.bottom, accuracy: 0.001, "y \(y)")
        }
    }

    /// The finder goes up with the list until its field is at the area's
    /// top, and stays there, its rows going on behind it.
    func testTheFieldStaysAtTheTopAndItsRowsGoOn() {
        let layout = layout(finder: true, finderHeight: 2000)
        XCTAssertEqual(layout.finder(at: 100).minY, 172)
        XCTAssertEqual(layout.rowsOffset(at: 100), 0)
        XCTAssertEqual(layout.finder(at: 172).minY, 172)
        XCTAssertEqual(layout.rowsOffset(at: 172), 0)
        XCTAssertEqual(layout.finder(at: 500).minY, 500)
        XCTAssertEqual(layout.rowsOffset(at: 500), 328)
        // Pulled down past the top it goes with the rest.
        XCTAssertEqual(layout.finder(at: -40).minY, 172)
        XCTAssertEqual(layout.rowsOffset(at: -40), 0)
    }

    /// Typed into, the field shows whole over the keyboard with as many of
    /// its rows as there is room for, up to four, however few it has.
    func testTheFinderTypedIntoShowsOverTheKeyboard() {
        for y in stride(from: CGFloat(116 + 42 + 56), through: 900, by: 3) {
            for height in [CGFloat(0), 56, 3000] {
                let layout = layout(y, finder: true, finderHeight: height)
                XCTAssertLessThanOrEqual(layout.reveal, layout.maxOffset, "y \(y)")
                let top = layout.finder(at: layout.reveal).minY - layout.reveal
                XCTAssertGreaterThanOrEqual(top, 0, "y \(y)")
                XCTAssertLessThanOrEqual(top + layout.field.maxY, layout.area.height, "y \(y)")
                XCTAssertTrue(top == 0 || layout.area.height - top >= M.fieldBlock + 4 * 56, "y \(y)")
                XCTAssertEqual(layout.rowsOffset(at: layout.reveal), 0)
            }
        }
        XCTAssertEqual(layout(430, finder: true).reveal, 172)
        XCTAssertEqual(layout(560, finder: true).reveal, 50)
    }

    /// The reveal goes with the keyboard, never faster than it.
    func testTheRevealFollowsTheKeyboardWithoutAJump() {
        var last = layout(900, finder: true).reveal
        XCTAssertEqual(last, 0)
        for y in stride(from: CGFloat(899), through: 200, by: -1) {
            let reveal = layout(y, finder: true).reveal
            XCTAssertGreaterThanOrEqual(reveal, last, "y \(y)")
            XCTAssertLessThanOrEqual(reveal - last, 1, "y \(y)")
            last = reveal
        }
    }

    /// Scrolled, a switch to a shorter list keeps it where it was.
    func testTheContentStaysLongEnoughForWhereItWasScrolledTo() {
        XCTAssertEqual(layout(finder: true, finderHeight: 100).maxOffset, 0)
        XCTAssertEqual(layout(finder: true, finderHeight: 100, held: 71).maxOffset, 71)
        XCTAssertEqual(layout(held: 20).maxOffset, 71)
    }

    /// Go to giving way fades, and takes its room with it.
    func testGoToGivesWay() {
        let gone = layout(430, goTo: 0)
        XCTAssertEqual(gone.placesAlpha, 0)
        XCTAssertFalse(gone.scrolls)
        let half = layout(430, goTo: 0.5)
        XCTAssertEqual(half.placesAlpha, 0.5)
        XCTAssertEqual(half.contentHeight, 172 + 252 + 8)
        XCTAssertEqual(half.places, gone.places)
    }

    /// A narrow window's list is as wide as it is, clear of the safe area's
    /// sides; a wide one's is held to its widest, in the middle.
    func testTheListsWidth() {
        for width in [CGFloat(320), 375, 507] {
            let layout = NewTabLayout(width: width, top: 80, composer: CGRect(x: 8, y: 900, width: width - 16, height: 100))
            XCTAssertEqual(layout.starts[0], CGRect(x: 0, y: 4, width: width, height: 56))
        }
        let wide = NewTabLayout(width: 1000, top: 80, composer: CGRect(x: 200, y: 700, width: 600, height: 100), finder: true)
        XCTAssertEqual(wide.starts[0], CGRect(x: 220, y: 4, width: 560, height: 56))
        XCTAssertEqual(wide.places.minX, 220)
        XCTAssertEqual(wide.finder(at: 0).minX, 220)
        XCTAssertEqual(wide.area.width, 1000)
        XCTAssertEqual(wide.target.minX, 200)
        XCTAssertEqual(wide.target.width, 600)
        let sideways = NewTabLayout(width: 600, sides: LayoutInsets(top: 0, left: 59, bottom: 21, right: 59), top: 60, composer: CGRect(x: 67, y: 300, width: 466, height: 60))
        XCTAssertEqual(sideways.starts[0], CGRect(x: 59, y: 4, width: 482, height: 56))
    }

    func testARowsParts() {
        let row = NewTabLayout.row(size: CGSize(width: 402, height: 56), name: 19.2, detail: 15.6, pixel: 0.5)
        XCTAssertEqual(row.icon, CGRect(x: 16, y: 13, width: 30, height: 30))
        XCTAssertEqual(row.name, CGRect(x: 60, y: 9, width: 294, height: 20))
        XCTAssertEqual(row.detail, CGRect(x: 60, y: 30, width: 294, height: 16))
        XCTAssertEqual(row.accessory, CGRect(x: 366, y: 18, width: 20, height: 20))
        XCTAssertEqual(row.separator, CGRect(x: 60, y: 55.5, width: 326, height: 0.5))
    }

    /// At least 56, and as high as larger words need.
    func testRowsGrowWithTheirWords() {
        XCTAssertEqual(NewTabLayout.rowHeight(name: 19.2, detail: 15.6), 56)
        XCTAssertEqual(NewTabLayout.rowHeight(name: 34.3, detail: 27.9), 80)
        XCTAssertEqual(NewTabLayout.sectionHeight(line: 15.6), 32)
        XCTAssertEqual(NewTabLayout.sectionHeight(line: 27.9), 44)
        let tall = NewTabLayout(width: 402, top: 116, composer: composer, rowHeight: 80)
        XCTAssertEqual(tall.starts[2], CGRect(x: 0, y: 164, width: 402, height: 80))
        XCTAssertEqual(tall.places, CGRect(x: 0, y: 244, width: 402, height: 720))
        let row = NewTabLayout.row(size: CGSize(width: 402, height: 80), name: 34.3, detail: 27.9, pixel: 0.5)
        XCTAssertEqual(row.name.minY, 8)
        XCTAssertEqual(row.detail.maxY, 72)
    }

    func testTheTargetRowPutsItsLabelSendAndValueBetween() {
        let parts = NewTabLayout.target(size: CGSize(width: 370, height: 36), label: 20, send: 40)
        XCTAssertEqual(parts.label, CGRect(x: M.targetSide, y: 0, width: 20, height: 36))
        XCTAssertEqual(parts.send, CGRect(x: 370 - M.targetSide - 40, y: 0, width: 40, height: 36))
        XCTAssertEqual(parts.value.minX, parts.label.maxX + M.labelToValue)
        XCTAssertEqual(parts.value.maxX, parts.send.minX - M.valueToSend)
    }

    /// A critically damped spring: no overshoot, at rest within half a
    /// second, the same however the time is cut into frames, and a change
    /// of mind partway keeps its speed.
    func testTheSpringSettlesWithoutOvershootWhateverTheFrames() {
        var (value, velocity): (CGFloat, CGFloat) = (1, 0)
        var time: CGFloat = 0
        while time < 0.5 {
            (value, velocity) = NewTabMotion.step(value: value, velocity: velocity, target: 0, dt: 1.0 / 120)
            time += 1.0 / 120
            XCTAssertGreaterThanOrEqual(value, 0)
            XCTAssertLessThanOrEqual(value, 1)
        }
        XCTAssertLessThan(value, 0.02)
        var coarse: (value: CGFloat, velocity: CGFloat) = (1, 0)
        for _ in 0..<6 { coarse = NewTabMotion.step(value: coarse.value, velocity: coarse.velocity, target: 0, dt: 1.0 / 60) }
        var fine: (value: CGFloat, velocity: CGFloat) = (1, 0)
        for _ in 0..<12 { fine = NewTabMotion.step(value: fine.value, velocity: fine.velocity, target: 0, dt: 1.0 / 120) }
        XCTAssertEqual(coarse.value, fine.value, accuracy: 0.0001)
        XCTAssertEqual(coarse.velocity, fine.velocity, accuracy: 0.001)
        // Turned back partway: still heading down at first, then back up.
        let turned = NewTabMotion.step(value: fine.value, velocity: fine.velocity, target: 1, dt: 1.0 / 120)
        XCTAssertLessThan(fine.velocity, 0)
        XCTAssertLessThan(turned.value, fine.value)
        let rest = NewTabMotion.step(value: 0.9999, velocity: 0, target: 1, dt: 1.0 / 120)
        XCTAssertEqual(rest.value, 1)
        XCTAssertEqual(rest.velocity, 0)
    }
}
