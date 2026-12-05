import AppKit

// MARK: - 主题（颜色 / 字号），适配深色与浅色

enum Theme {
    static let brand = NSColor(calibratedRed: 0.20, green: 0.42, blue: 0.96, alpha: 1)  // #3366F5
    static let brandSoft = NSColor(calibratedRed: 0.90, green: 0.94, blue: 1.0, alpha: 1)
    static let green = NSColor(calibratedRed: 0.13, green: 0.66, blue: 0.40, alpha: 1)
    static let red = NSColor(calibratedRed: 0.92, green: 0.30, blue: 0.27, alpha: 1)
    static let orange = NSColor(calibratedRed: 0.96, green: 0.60, blue: 0.20, alpha: 1)

    static var ink: NSColor { NSColor.labelColor }
    static var ink2: NSColor { NSColor.secondaryLabelColor }
    static var ink3: NSColor { NSColor.tertiaryLabelColor }
    static var card: NSColor { NSColor.controlBackgroundColor }
    static var line: NSColor { NSColor.separatorColor }

    /// 字号四档：标准 1.0 / 大 1.15 / 特大 1.3 / 超大 1.45
    static func scale(_ step: Int) -> CGFloat {
        [1.0, 1.15, 1.30, 1.45][min(3, max(0, step))]
    }
    static func sp(_ base: CGFloat) -> CGFloat { base * scale(AppStore.shared.fontStep) }

    static func label(_ text: String, _ size: CGFloat, _ weight: NSFont.Weight = .regular,
                      color: NSColor? = nil) -> NSTextField {
        let t = NSTextField(wrappingLabelWithString: text)
        t.font = NSFont.systemFont(ofSize: sp(size), weight: weight)
        t.textColor = color ?? ink
        t.isSelectable = false
        return t
    }

    static func title(_ text: String) -> NSTextField {
        label(text, 17, .bold)
    }

    /// 圆角卡片容器
    static func card(_ views: [NSView], padding: CGFloat = 16, spacing: CGFloat = 8) -> NSView {
        let stack = NSStackView(views: views)
        stack.orientation = .vertical
        stack.alignment = .leading
        stack.spacing = spacing
        stack.edgeInsets = NSEdgeInsets(top: padding, left: padding, bottom: padding, right: padding)

        let wrap = NSView()
        wrap.wantsLayer = true
        wrap.layer?.backgroundColor = card.cgColor
        wrap.layer?.cornerRadius = 12
        wrap.layer?.borderWidth = 1
        wrap.layer?.borderColor = line.withAlphaComponent(0.4).cgColor

        stack.translatesAutoresizingMaskIntoConstraints = false
        wrap.addSubview(stack)
        NSLayoutConstraint.activate([
            stack.topAnchor.constraint(equalTo: wrap.topAnchor),
            stack.leadingAnchor.constraint(equalTo: wrap.leadingAnchor),
            stack.trailingAnchor.constraint(equalTo: wrap.trailingAnchor),
            stack.bottomAnchor.constraint(equalTo: wrap.bottomAnchor),
        ])
        return wrap
    }
}

/// 带闭包回调的按钮
final class ActionButton: NSButton {
    var onTap: (() -> Void)?
    override init(frame: NSRect) { super.init(frame: frame); setup() }
    required init?(coder: NSCoder) { super.init(coder: coder); setup() }
    private func setup() { target = self; action = #selector(tap) }
    @objc private func tap() { onTap?() }

    static func primary(_ title: String, _ size: CGFloat = 14, action: @escaping () -> Void) -> ActionButton {
        let b = ActionButton()
        b.title = title
        b.font = NSFont.systemFont(ofSize: Theme.sp(size), weight: .medium)
        b.bezelStyle = .rounded
        b.contentTintColor = .white
        b.wantsLayer = true
        b.layer?.backgroundColor = Theme.brand.cgColor
        b.layer?.cornerRadius = 7
        b.isBordered = false
        b.onTap = action
        b.heightAnchor.constraint(greaterThanOrEqualToConstant: 34).isActive = true
        return b
    }
    static func plain(_ title: String, _ size: CGFloat = 13, action: @escaping () -> Void) -> ActionButton {
        let b = ActionButton()
        b.title = title
        b.font = NSFont.systemFont(ofSize: Theme.sp(size))
        b.bezelStyle = .rounded
        b.onTap = action
        return b
    }
    static func danger(_ title: String, action: @escaping () -> Void) -> ActionButton {
        let b = ActionButton()
        b.title = title
        b.font = NSFont.systemFont(ofSize: Theme.sp(13))
        b.bezelStyle = .rounded
        b.contentTintColor = Theme.red
        b.onTap = action
        return b
    }
}
