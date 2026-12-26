import Foundation
#if canImport(CoreGraphics)
import CoreGraphics
#endif

/// The New Tab page: one plain list over new work's composer, in place of
/// the kind's picture and note. What it starts (Thread, Channel, DM), then
/// the places Thread's Go to opens, or a channel's or a DM's finder: its
/// field over its rows. Every row is as high, its picture, words and
/// separator in the same places.
///
/// The list is the content of one scroll view, from the header's foot down
/// to the composer, or to the "In:" or "To:" row that stands over it for a
/// channel or a DM; it draws nowhere else. It lies from the top, whatever
/// the room, and scrolls when it is longer. The scroll view moves its foot
/// with the composer on every frame of the keyboard; the Starts never move
/// for it, nor for a switch.
///
/// The finder scrolls with the rest, but makes only the rows that show: it
/// is as high as the area, its field stays at the area's top once the
/// Starts have scrolled off, and its rows' offset is what the list has
/// scrolled past there (`finder(at:)`, `rowsOffset(at:)`). While it is typed
/// into, the list scrolls by `reveal`, as far as the field and a few rows
/// need to show over the keyboard, which grows and goes with it.
///
///     bar ─────────────────────────     area's top
///      ◉  Thread                ✓       starts
///         What it does
///         ─────────────────────
///      ◉  Channel
///         ─────────────────────
///      ◉  DM
///         ─────────────────────
///      ◉  Spaces                ›       places, or the finder: a field
///         …                             over its rows
///     composer ────────────────────     area's foot (Channel, DM: the
///                                       target row's top)
public struct NewTabLayout: Equatable, Sendable {
    public enum Metrics {
        /// A row's picture from its left, and what trails it from its right.
        public static let side: CGFloat = 16
        public static let maxWidth: CGFloat = 560
        /// Over the first row and under the last, in the content.
        public static let top: CGFloat = 4
        public static let bottom: CGFloat = 8
        public static let starts = 3
        public static let places = 9
        /// A row's animated emoji, its name and one line of what it does.
        public static let icon: CGFloat = 30
        public static let iconToText: CGFloat = 14
        public static var textX: CGFloat { side + icon + iconToText }
        public static let leastRow: CGFloat = 56
        public static let rowPadding: CGFloat = 8
        public static let nameToDetail: CGFloat = 1
        /// The checkmark's or the chevron's square.
        public static let accessory: CGFloat = 20
        /// The chevron in it, and a finder row's glyph in the picture's square.
        public static let chevron: CGFloat = 16
        public static let glyph: CGFloat = 20
        public static let textToAccessory: CGFloat = 12
        /// The finder's field, and the room over and under it.
        public static let fieldHeight: CGFloat = 36
        public static let fieldInset: CGFloat = 10
        public static var fieldBlock: CGFloat { fieldHeight + 2 * fieldInset }
        public static let leastSection: CGFloat = 32
        public static let sectionPadding: CGFloat = 8
        /// The rows that show under the field while it is typed into, where
        /// scrolling the Starts away makes the room.
        public static let revealedRows: CGFloat = 4
        public static let targetHeight: CGFloat = 36
        public static let targetToComposer: CGFloat = 6
        /// The target row's words from its ends, and between "In:" and its
        /// value and the value and Send.
        public static let targetSide: CGFloat = 12
        public static let labelToValue: CGFloat = 6
        public static let valueToSend: CGFloat = 8
    }

    /// The scroll view, in the screen: its whole width, the header's foot
    /// to the composer's top, or the target row's.
    public var area: CGRect
    /// Its content's height; more than the area's when it scrolls.
    public var contentHeight: CGFloat
    public var maxOffset: CGFloat { max(0, contentHeight - area.height) }
    /// There is more than the area holds.
    public var scrolls: Bool { maxOffset > 0 }
    /// Thread, Channel and DM, in the content.
    public var starts: [CGRect]
    /// The Go to rows' box, in the content, and the rows in it.
    public var places: CGRect
    public var placeRows: [CGRect]
    /// The box's opacity, as Go to gives way.
    public var placesAlpha: CGFloat
    /// The finder's field and its rows under it, in the finder.
    public var field: CGRect
    public var rows: CGRect
    /// How far the list scrolls for the finder typed into to show.
    public var reveal: CGFloat
    /// The "In:" or "To:" row over the composer, in the screen.
    public var target: CGRect

    /// The view's own frame, the screen's width from the area's top to the
    /// composer; the area and the target row in it.
    public var frame: CGRect
    public var areaInFrame: CGRect { area.offsetBy(dx: 0, dy: -frame.minY) }
    public var targetInFrame: CGRect { target.offsetBy(dx: 0, dy: -frame.minY) }

    /// `top` is the header's foot, its floating buttons included, and
    /// `composer` the composer's frame, in the screen, as drawn this frame.
    /// The list stands centred in what the safe area's `sides` leave of the
    /// screen's `width`, at most `maxWidth` wide. `finder` is whether the
    /// finder and its target row show (Channel and DM), its rows
    /// `finderHeight` high in all, in place of Go to. `goTo` is how much of
    /// Go to there is, 1 whole and 0 none, as it gives way to the composer.
    /// `held` is an offset the content stays long enough for, so a switch
    /// to a shorter list moves nothing.
    public init(width: CGFloat, sides: LayoutInsets = .zero, top: CGFloat, composer: CGRect, rowHeight: CGFloat = Metrics.leastRow, finder: Bool = false, finderHeight: CGFloat = 0, goTo: CGFloat = 1, held: CGFloat = 0) {
        typealias M = Metrics
        let band = sides.sides(of: CGSize(width: width, height: 0))
        let listWidth = max(0, min(M.maxWidth, band.width))
        let listX = (band.minX + (band.width - listWidth) / 2).rounded(.down)
        let targetX = max(band.minX + M.side, composer.minX)
        let targetRight = min(band.maxX - M.side, composer.maxX)
        target = CGRect(x: targetX, y: composer.minY - M.targetToComposer - M.targetHeight, width: max(0, targetRight - targetX), height: M.targetHeight)
        let foot = finder ? target.minY : composer.minY
        area = CGRect(x: 0, y: top, width: width, height: max(0, foot - top))
        frame = CGRect(x: 0, y: top, width: width, height: max(0, composer.minY - top))
        starts = (0..<M.starts).map { CGRect(x: listX, y: M.top + CGFloat($0) * rowHeight, width: listWidth, height: rowHeight) }
        let startsFoot = M.top + CGFloat(M.starts) * rowHeight
        places = CGRect(x: listX, y: startsFoot, width: listWidth, height: CGFloat(M.places) * rowHeight)
        placeRows = (0..<M.places).map { CGRect(x: 0, y: CGFloat($0) * rowHeight, width: listWidth, height: rowHeight) }
        let shown = min(1, max(0, goTo))
        placesAlpha = shown
        field = CGRect(x: M.side, y: M.fieldInset, width: max(0, listWidth - 2 * M.side), height: M.fieldHeight)
        rows = CGRect(x: 0, y: M.fieldBlock, width: listWidth, height: max(0, area.height - M.fieldBlock))
        reveal = finder ? min(startsFoot, max(0, startsFoot + M.fieldBlock + M.revealedRows * rowHeight - area.height)) : 0
        let content = startsFoot + (finder ? M.fieldBlock + finderHeight : shown * places.height) + M.bottom
        contentHeight = max(content, area.height + max(reveal, held))
    }

    /// The finder, in the content, with the list scrolled to `offset`: under
    /// the Starts, or at the area's top once they are gone.
    public func finder(at offset: CGFloat) -> CGRect {
        CGRect(x: places.minX, y: max(places.minY, offset), width: places.width, height: area.height)
    }

    /// The finder's rows' own offset then: what has gone up behind the field.
    public func rowsOffset(at offset: CGFloat) -> CGFloat {
        max(0, offset - places.minY)
    }

    /// Every row's height, for the lines its name and what it does are drawn in.
    public static func rowHeight(name: CGFloat, detail: CGFloat) -> CGFloat {
        typealias M = Metrics
        return max(M.leastRow, 2 * M.rowPadding + ceil(name) + M.nameToDetail + ceil(detail))
    }

    /// "Recent" or "People" in the finder.
    public static func sectionHeight(line: CGFloat) -> CGFloat {
        max(Metrics.leastSection, 2 * Metrics.sectionPadding + ceil(line))
    }

    /// A row's picture, its name over one line of what it does, the
    /// checkmark or chevron at its end, and the separator at its foot, one
    /// `pixel` high from where the words start.
    public static func row(size: CGSize, name: CGFloat, detail: CGFloat, pixel: CGFloat) -> (icon: CGRect, name: CGRect, detail: CGRect, accessory: CGRect, separator: CGRect) {
        typealias M = Metrics
        let icon = CGRect(x: M.side, y: ((size.height - M.icon) / 2).rounded(.down), width: M.icon, height: M.icon)
        let accessory = CGRect(x: size.width - M.side - M.accessory, y: ((size.height - M.accessory) / 2).rounded(.down), width: M.accessory, height: M.accessory)
        let width = max(0, accessory.minX - M.textToAccessory - M.textX)
        let (nameHeight, detailHeight) = (ceil(name), ceil(detail))
        let nameY = ((size.height - nameHeight - M.nameToDetail - detailHeight) / 2).rounded(.down)
        let nameFrame = CGRect(x: M.textX, y: nameY, width: width, height: nameHeight)
        let detailFrame = CGRect(x: M.textX, y: nameFrame.maxY + M.nameToDetail, width: width, height: detailHeight)
        let separator = CGRect(x: M.textX, y: size.height - pixel, width: max(0, size.width - M.side - M.textX), height: pixel)
        return (icon, nameFrame, detailFrame, accessory, separator)
    }

    /// The row's "In:" or "To:" at its start, Send at its end, and what it
    /// goes to between them, truncated, all its height.
    public static func target(size: CGSize, label: CGFloat, send: CGFloat) -> (label: CGRect, value: CGRect, send: CGRect) {
        typealias M = Metrics
        let labelFrame = CGRect(x: M.targetSide, y: 0, width: label, height: size.height)
        let sendFrame = CGRect(x: size.width - M.targetSide - send, y: 0, width: send, height: size.height)
        let valueX = labelFrame.maxX + M.labelToValue
        let value = CGRect(x: valueX, y: 0, width: max(0, sendFrame.minX - M.valueToSend - valueX), height: size.height)
        return (labelFrame, value, sendFrame)
    }
}

/// How Thread's Go to gives way and comes back: on a spring, critically
/// damped, about 0.35 s, so it never overshoots, and a change of mind
/// partway keeps its speed. Stepped once a frame by the New Tab page.
public enum NewTabMotion {
    /// Its natural frequency, ω, in radians a second.
    public static let frequency: CGFloat = 2 * .pi / 0.4
    /// Close enough to rest to stop.
    public static let rest: CGFloat = 0.001

    /// `value` and `velocity` after `dt` seconds towards `target`: the
    /// exact solution of a critically damped spring, so a long frame lands
    /// where many short ones would.
    public static func step(value: CGFloat, velocity: CGFloat, target: CGFloat, dt: CGFloat) -> (value: CGFloat, velocity: CGFloat) {
        let w = frequency
        let x0 = value - target
        let t = max(0, dt)
        let decay = CGFloat(exp(Double(-w * t)))
        let b = velocity + w * x0
        let x = (x0 + b * t) * decay
        let v = (velocity - w * b * t) * decay
        if abs(x) < rest, abs(v) < rest { return (target, 0) }
        return (target + x, v)
    }
}
