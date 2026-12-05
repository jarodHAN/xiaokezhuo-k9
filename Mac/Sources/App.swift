import AppKit

/// 屏幕路由：替换窗口内容视图
final class Router {
    static let shared = Router()
    weak var window: NSWindow?
    private var root: NSView?   // 窗口内容根视图

    func setWindow(_ w: NSWindow) {
        window = w
        let root = NSView()
        w.contentView = root
        self.root = root
    }

    func show(_ builder: @escaping () -> NSView) {
        guard let root = root else { return }
        root.subviews.forEach { $0.removeFromSuperview() }
        let v = builder()
        v.translatesAutoresizingMaskIntoConstraints = false
        root.addSubview(v)
        NSLayoutConstraint.activate([
            v.topAnchor.constraint(equalTo: root.topAnchor),
            v.leadingAnchor.constraint(equalTo: root.leadingAnchor),
            v.trailingAnchor.constraint(equalTo: root.trailingAnchor),
            v.bottomAnchor.constraint(equalTo: root.bottomAnchor),
        ])
    }
}

final class AppDelegate: NSObject, NSApplicationDelegate {
    private var window: NSWindow!

    func applicationDidFinishLaunching(_ notification: Notification) {
        window = NSWindow(
            contentRect: NSRect(x: 0, y: 0, width: 920, height: 660),
            styleMask: [.titled, .closable, .miniaturizable, .resizable],
            backing: .buffered, defer: false)
        window.title = "小课桌 K6（Mac 版）"
        window.minSize = NSSize(width: 760, height: 560)
        window.center()
        window.setFrameAutosaveName("K6DeskMacMain")

        Router.shared.setWindow(window)

        // 加载数据；失败则显示错误页
        do {
            try DataCenter.shared.load()
        } catch {
            window.contentView = errorView(error)
            window.makeKeyAndOrderFront(nil)
            NSApp.activate(ignoringOtherApps: true)
            return
        }

        if AppStore.shared.onboarded {
            Screens.showHome()
        } else {
            Screens.showOnboard()
        }

        window.makeKeyAndOrderFront(nil)
        NSApp.activate(ignoringOtherApps: true)
    }

    func applicationShouldTerminateAfterLastWindowClosed(_ sender: NSApplication) -> Bool { true }

    private func errorView(_ e: Error) -> NSView {
        let l = Theme.label("数据加载失败：\(e.localizedDescription)\n请确认 assets/ 目录包含 curriculum.json 与 banks/*.json", 13)
        let stack = NSStackView(views: [l])
        stack.orientation = .vertical
        stack.alignment = .centerX
        stack.translatesAutoresizingMaskIntoConstraints = false
        let v = NSView()
        v.addSubview(stack)
        NSLayoutConstraint.activate([
            stack.centerXAnchor.constraint(equalTo: v.centerXAnchor),
            stack.centerYAnchor.constraint(equalTo: v.centerYAnchor),
        ])
        return v
    }
}
