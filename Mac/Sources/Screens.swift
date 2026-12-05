import AppKit

// 下拉选择（带闭包）
final class CallbackPopUp: NSPopUpButton {
    var onSelect: ((Int) -> Void)?
    convenience init() { self.init(frame: .zero, pullsDown: false) }
    override init(frame frameRect: NSRect, pullsDown flag: Bool) {
        super.init(frame: frameRect, pullsDown: flag)
        target = self; action = #selector(changed)
    }
    required init?(coder: NSCoder) { super.init(coder: coder); target = self; action = #selector(changed) }
    @objc private func changed() { onSelect?(indexOfSelectedItem) }
}

// 柱状图
final class BarChartView: NSView {
    var data: [(label: String, value: Int)] = [] { didSet { needsDisplay = true } }
    override func draw(_ dirtyRect: NSRect) {
        guard !data.isEmpty else { return }
        let maxV = max(data.map { $0.value }.max() ?? 1, 1)
        let n = data.count
        let barW: CGFloat = 34
        let gap: CGFloat = 26
        let totalW = CGFloat(n) * (barW + gap)
        let startX = (bounds.width - totalW) / 2 + gap / 2
        let baseY: CGFloat = 30
        let chartH = bounds.height - baseY - 10

        for (i, d) in data.enumerated() {
            let h = max(2, CGFloat(d.value) / CGFloat(maxV) * chartH)
            let x = startX + CGFloat(i) * (barW + gap)
            let bar = NSBezierPath(roundedRect: NSRect(x: x, y: baseY, width: barW, height: h), xRadius: 4, yRadius: 4)
            (d.value > 0 ? Theme.brand : Theme.ink3.withAlphaComponent(0.3)).setFill()
            bar.fill()
            let label = d.label as NSString
            label.draw(at: NSPoint(x: x + (barW - 34) / 2, y: baseY - 18), withAttributes: [.font: NSFont.systemFont(ofSize: 10), .foregroundColor: Theme.ink3])
        }
    }
}

// MARK: - 各屏幕

enum Screens {

    // ===== 首次引导：选年级/学科/版本 =====
    static func showOnboard() { Router.shared.show { onboard() } }

    private static func onboard() -> NSView {
        let dc = DataCenter.shared
        let grades = dc.curriculum?.grades ?? []

        let gradePop = CallbackPopUp()
        gradePop.addItems(withTitles: grades.map { $0.name })
        let subjectPop = CallbackPopUp()
        let editionPop = CallbackPopUp()

        func refreshSubjects() {
            let g = grades[max(0, gradePop.indexOfSelectedItem)]
            subjectPop.removeAllItems()
            subjectPop.addItems(withTitles: g.subjects.map { $0.name })
            refreshEditions()
        }
        func refreshEditions() {
            let g = grades[max(0, gradePop.indexOfSelectedItem)]
            let s = g.subjects[max(0, min(subjectPop.indexOfSelectedItem, g.subjects.count - 1))]
            editionPop.removeAllItems()
            editionPop.addItems(withTitles: s.editions.map { $0.name })
        }
        gradePop.onSelect = { (_: Int) in refreshSubjects() }
        subjectPop.onSelect = { (_: Int) in refreshEditions() }
        refreshSubjects()

        let nameField = NSTextField(string: AppStore.shared.childName)
        nameField.font = NSFont.systemFont(ofSize: Theme.sp(13))
        nameField.placeholderString = "孩子昵称"

        func row(_ t: String, _ v: NSView) -> NSView {
            let lab = Theme.label(t, 13, .medium)
            let h = NSStackView(views: [lab, v])
            h.orientation = .horizontal
            h.spacing = 12
            h.alignment = .centerY
            lab.widthAnchor.constraint(equalToConstant: 80).isActive = true
            v.widthAnchor.constraint(equalToConstant: 220).isActive = true
            return h
        }

        let start = ActionButton.primary("开始学习") {
            let g = grades[max(0, gradePop.indexOfSelectedItem)]
            let s = g.subjects[max(0, subjectPop.indexOfSelectedItem)]
            let e = s.editions[max(0, editionPop.indexOfSelectedItem)]
            let st = AppStore.shared
            st.childName = nameField.stringValue.isEmpty ? "小同学" : nameField.stringValue
            st.gradeId = g.id; st.subjectId = s.id; st.editionId = e.id
            st.unitId = e.units.first?.id
            st.onboarded = true
            showHome()
        }

        let stack = NSStackView(views: [
            Theme.title("欢迎使用小课桌"),
            Theme.label("完成学习任务，解锁自由使用时间。先选年级、学科和教材版本。", 13, .regular, color: Theme.ink2),
            Theme.card([
                row("年级", gradePop), row("学科", subjectPop), row("版本", editionPop), row("昵称", nameField),
            ]),
            start,
        ])
        return centered(stack)
    }

    // ===== 首页 =====
    static func showHome() { Router.shared.show { home() } }

    private static func home() -> NSView {
        let st = AppStore.shared, dc = DataCenter.shared
        let unit = dc.unit(st.gradeId, st.subjectId, st.editionId, st.unitId)
        let (a, c) = st.todayStats()
        let pct = a > 0 ? Int(Double(c) / Double(a) * 100) : 0
        let qs = unit.map { dc.questions(for: $0) } ?? []
        let done = qs.filter { st.servedIds.contains($0.id) }.count

        let head = NSStackView(views: [
            Theme.title("小课桌"),
            Theme.label("\(st.childName) · \(dc.grade(st.gradeId)?.name ?? "") · \(dc.subject(st.gradeId, st.subjectId)?.name ?? "") · \(dc.edition(st.gradeId, st.subjectId, st.editionId)?.name ?? "")", 12, .regular, color: Theme.ink3),
        ])
        head.orientation = .vertical
        head.spacing = 2

        let reportBtn = ActionButton.plain("学习报告") { showReport() }
        let settingsBtn = ActionButton.plain("家长设置") { showSettings() }
        let topRight = NSStackView(views: [reportBtn, settingsBtn])
        topRight.orientation = .horizontal
        topRight.spacing = 8

        let top = NSStackView(views: [head, spacer(), topRight])
        top.orientation = .horizontal
        top.alignment = .centerY
        top.distribution = .fill
        head.widthAnchor.constraint(greaterThanOrEqualToConstant: 300).isActive = true

        let taskCard = Theme.card([
            Theme.label("今日任务", 13, .bold),
            Theme.label("已答 \(a) 题 · 正确率 \(pct)%", 15, .bold),
            Theme.label(unit.map { "当前单元：\($0.name)（\(qs.count) 题 · 已做 \(done)）" } ?? "请先选择单元", 12, .regular, color: Theme.ink2),
        ])

        let lessonCard = Theme.card([
            Theme.label("单元微课", 13, .bold),
            Theme.label(unit.map { "\($0.name)" } ?? "—", 12, .regular, color: Theme.ink2),
            ActionButton.primary("去学习", action: { showLesson() }),
        ])

        let quizCard = Theme.card([
            Theme.label("单元练习", 13, .bold),
            Theme.label("\(qs.count) 题 · 已做 \(done) 题", 12, .regular, color: Theme.ink2),
            ActionButton.primary("继续练习", action: { startQuiz() }),
        ])

        let wrongCard = Theme.card([
            Theme.label("错题本", 13, .bold),
            Theme.label("有 \(st.wrongIds.count) 道错题待复盘", 12, .regular, color: Theme.ink2),
            ActionButton.plain("去复盘", action: { showWrongBook() }),
        ])

        let stack = NSStackView(views: [top, taskCard, lessonCard, quizCard, wrongCard])
        return padded(stack)
    }

    // ===== 微课 =====
    static func showLesson() { Router.shared.show { lessonView() } }

    private static func lessonView() -> NSView {
        let dc = DataCenter.shared, st = AppStore.shared
        guard let unit = dc.unit(st.gradeId, st.subjectId, st.editionId, st.unitId),
              let lesson = dc.lesson(unit.ls) else {
            return padded(NSStackView(views: [Theme.label("该单元暂无微课内容", 13)]))
        }
        let pageHolder = NSStackView()
        var page = 0
        func render() {
            pageHolder.arrangedSubviews.forEach { $0.removeFromSuperview() }
            let paras = lesson.p[min(page, lesson.p.count - 1)]
            for p in paras {
                let l = Theme.label(p, 13.5)
                l.lineBreakMode = .byWordWrapping
                pageHolder.addArrangedSubview(l)
            }
        }
        pageHolder.orientation = .vertical
        pageHolder.alignment = .leading
        pageHolder.spacing = 10
        render()

        let back = ActionButton.plain("← 返回", action: { showHome() })
        let pageLabel = Theme.label("第 \(page + 1) 页 · 共 \(lesson.p.count) 页", 12, .regular, color: Theme.ink2)
        let prev = ActionButton.plain("上一页") { if page > 0 { page -= 1; render(); pageLabel.stringValue = "第 \(page + 1) 页 · 共 \(lesson.p.count) 页" } }
        let next = ActionButton.plain("下一页") { if page < lesson.p.count - 1 { page += 1; render(); pageLabel.stringValue = "第 \(page + 1) 页 · 共 \(lesson.p.count) 页" } }
        let goQuiz = ActionButton.primary("我看懂了，去练习", action: { startQuiz() })

        let nav = NSStackView(views: [prev, pageLabel, next])
        nav.orientation = .horizontal
        nav.spacing = 12
        nav.alignment = .centerY

        let top = NSStackView(views: [back, Theme.label(lesson.t, 16, .bold)])
        top.orientation = .horizontal
        top.spacing = 12
        top.alignment = .centerY

        return padded(NSStackView(views: [top, Theme.card([pageHolder]), nav, goQuiz]))
    }

    // ===== 答题 =====
    static func startQuiz() { Router.shared.show { quizView() } }

    private static func quizView() -> NSView {
        let st = AppStore.shared, dc = DataCenter.shared
        let unit = dc.unit(st.gradeId, st.subjectId, st.editionId, st.unitId)
        let pool = unit.map { dc.questions(for: $0) } ?? []
        let round = makeRound(from: pool)
        if round.isEmpty {
            return padded(NSStackView(views: [
                Theme.label("当前单元暂无题目", 13),
                ActionButton.plain("返回", action: { showHome() }),
            ]))
        }
        return QuizScreen(questions: round).view
    }

    private static func makeRound(from pool: [Question]) -> [Question] {
        let st = AppStore.shared
        // 优先未做过的题，再做做过的；取每日题量
        let fresh = pool.filter { !st.servedIds.contains($0.id) }.shuffled()
        let rest = pool.filter { st.servedIds.contains($0.id) }.shuffled()
        return Array((fresh + rest).prefix(st.dailyTarget))
    }

    // ===== 结果 =====
    static func showResult(answered: Int, correct: Int, total: Int) {
        Router.shared.show { resultView(answered: answered, correct: correct, total: total) }
    }
    private static func resultView(answered: Int, correct: Int, total: Int) -> NSView {
        let pct = answered > 0 ? Int(Double(correct) / Double(answered) * 100) : 0
        let st = AppStore.shared
        let passed = answered >= total && pct >= st.passRate
        let stack = NSStackView(views: [
            Theme.title(passed ? "达标！" : "本轮练习结束"),
            Theme.label("本轮正确率", 12, .regular, color: Theme.ink2),
            Theme.label("\(pct)%", 34, .bold, color: passed ? Theme.green : Theme.orange),
            Theme.label("作答 \(answered) 题 · 答对 \(correct) 题 · 覆盖 \(min(answered, total))/\(total)", 13, .regular, color: Theme.ink2),
            ActionButton.primary("继续练习", action: { startQuiz() }),
            ActionButton.plain("返回首页", action: { showHome() }),
        ])
        return centered(stack)
    }

    // ===== 错题本 =====
    static func showWrongBook() { Router.shared.show { wrongBookView() } }

    private static func wrongBookView() -> NSView {
        let dc = DataCenter.shared, st = AppStore.shared
        let wrongs = st.wrongIds.compactMap { dc.question(byId: $0) }
        var cards: [NSView] = [Theme.title("错题本"), Theme.label("答对后自动移除", 12, .regular, color: Theme.ink2)]
        if wrongs.isEmpty {
            cards.append(Theme.label("暂无错题，继续保持！", 13, .regular, color: Theme.green))
        } else {
            for q in wrongs {
                cards.append(Theme.card([
                    Theme.label(q.stem, 13, .semibold),
                    Theme.label("正确答案：\(q.correctText)", 12, .regular, color: Theme.green),
                    Theme.label(q.explain ?? "", 12, .regular, color: Theme.ink2),
                ]))
            }
        }
        let top = NSStackView(views: [
            ActionButton.plain("← 返回", action: { showHome() }),
            ActionButton.primary("重练错题", action: { startWrongQuiz() }),
        ])
        top.orientation = .horizontal
        top.spacing = 12
        return padded(NSStackView(views: [top] + cards))
    }

    static func startWrongQuiz() { Router.shared.show { wrongQuizView() } }
    private static func wrongQuizView() -> NSView {
        let dc = DataCenter.shared, st = AppStore.shared
        let wrongs = st.wrongIds.compactMap { dc.question(byId: $0) }
        if wrongs.isEmpty { return wrongBookView() }
        return QuizScreen(questions: wrongs, isWrongReview: true).view
    }

    // ===== 学习报告 =====
    static func showReport() { Router.shared.show { reportView() } }
    private static func reportView() -> NSView {
        let st = AppStore.shared
        let (a, c) = st.todayStats()
        let pct = a > 0 ? Int(Double(c) / Double(a) * 100) : 0
        let chart = BarChartView()
        chart.data = st.last7Days()
        chart.translatesAutoresizingMaskIntoConstraints = false
        chart.heightAnchor.constraint(equalToConstant: 180).isActive = true

        let today = Theme.card([
            Theme.label("今天", 12, .bold),
            NSStackView(views: [
                metric("完成题量", "\(a) 题"), metric("正确率", "\(pct)%"), metric("状态", a > 0 ? "进行中" : "未开始"),
            ]),
        ])
        let stack = NSStackView(views: [
            topBar("学习报告"),
            today,
            Theme.label("近 7 天完成题量", 13, .bold),
            chart,
            Theme.label("数据仅存本机", 11, .regular, color: Theme.ink3),
        ])
        return padded(stack)
    }
    private static func metric(_ t: String, _ v: String) -> NSView {
        let stack = NSStackView(views: [Theme.label(t, 11, .regular, color: Theme.ink3), Theme.label(v, 20, .bold)])
        stack.orientation = .vertical; stack.alignment = .leading; stack.spacing = 2
        stack.widthAnchor.constraint(equalToConstant: 140).isActive = true
        return stack
    }

    // ===== 家长设置 =====
    static func showSettings() { Router.shared.show { settingsView() } }
    private static func settingsView() -> NSView {
        let st = AppStore.shared, dc = DataCenter.shared
        let gradeName = dc.grade(st.gradeId)?.name ?? "—"
        let subjName = dc.subject(st.gradeId, st.subjectId)?.name ?? "—"
        let edName = dc.edition(st.gradeId, st.subjectId, st.editionId)?.name ?? "—"

        var handlers: [NSObject] = []

        // 字号分段选择
        let fontSeg = NSSegmentedControl(labels: ["标准", "大", "特大", "超大"], trackingMode: .selectOne, target: nil, action: nil)
        fontSeg.selectedSegment = st.fontStep
        let segHandler = SegmentHandler { (_: Int) in st.fontStep = fontSeg.selectedSegment }
        handlers.append(segHandler)
        fontSeg.target = segHandler; fontSeg.action = #selector(SegmentHandler.changed(_:))

        func stepperRow(_ t: String, _ val: Int, _ minV: Int, _ maxV: Int, _ on: @escaping (Int) -> Void) -> NSView {
            let lab = Theme.label("\(t)：\(val)", 13)
            let step = NSStepper()
            step.minValue = Double(minV); step.maxValue = Double(maxV); step.integerValue = val
            step.increment = t.contains("正确率") ? 5 : 1
            let h = NSStackView(views: [lab, step])
            h.orientation = .horizontal; h.spacing = 10; h.alignment = .centerY
            let handler = StepperHandler { on(step.integerValue); lab.stringValue = "\(t)：\(step.integerValue)" }
            handlers.append(handler)
            step.target = handler; step.action = #selector(StepperHandler.changed(_:))
            return h
        }

        let plan = Theme.card([
            Theme.label("学习计划", 13, .bold),
            Theme.label("\(gradeName) · \(subjName) · \(edName)", 12, .regular, color: Theme.ink2),
            ActionButton.plain("重新选择年级/学科/版本") {
                st.onboarded = false; showOnboard()
            },
        ])
        let font = Theme.card([
            Theme.label("字号大小", 13, .bold),
            fontSeg,
        ])
        let params = Theme.card([
            Theme.label("练习参数", 13, .bold),
            stepperRow("每日题量", st.dailyTarget, 5, 60) { st.dailyTarget = $0 },
            stepperRow("正确率要求", st.passRate, 60, 100) { st.passRate = $0 },
            stepperRow("自由时长(分)", st.freeMinutes, 10, 120) { st.freeMinutes = $0 },
        ])

        let stack = NSStackView(views: [
            topBar("家长设置"),
            plan, font, params,
            ActionButton.danger("清空学习进度") { st.resetProgress(); showSettings() },
            Theme.label("说明：Mac 版为学习内容闭环版本，不含设备锁定管控（macOS 无 Device Owner 机制）。", 11, .regular, color: Theme.ink3),
        ])
        return padded(stack)
    }

    // 顶部栏（返回 + 标题，右对齐留白）
    private static func topBar(_ title: String) -> NSView {
        let back = ActionButton.plain("← 返回", action: { showHome() })
        let h = NSStackView(views: [back, Theme.title(title), spacer()])
        h.orientation = .horizontal
        h.spacing = 12
        h.alignment = .centerY
        return h
    }
    private static func spacer() -> NSView {
        let v = NSView()
        v.setContentHuggingPriority(.init(1), for: .horizontal)
        v.setContentCompressionResistancePriority(.init(1), for: .horizontal)
        return v
    }

    // ===== 布局辅助 =====
    private static func padded(_ stack: NSStackView) -> NSView {
        stack.orientation = .vertical
        stack.alignment = .leading
        stack.spacing = 14
        stack.edgeInsets = NSEdgeInsets(top: 20, left: 24, bottom: 20, right: 24)

        let scroll = NSScrollView()
        scroll.hasVerticalScroller = true
        scroll.drawsBackground = true
        scroll.backgroundColor = NSColor.windowBackgroundColor
        stack.translatesAutoresizingMaskIntoConstraints = false
        scroll.documentView = stack
        NSLayoutConstraint.activate([
            stack.widthAnchor.constraint(equalTo: scroll.contentView.widthAnchor),
            stack.topAnchor.constraint(equalTo: scroll.contentView.topAnchor),
            stack.leadingAnchor.constraint(equalTo: scroll.contentView.leadingAnchor),
        ])
        return scroll
    }

    private static func centered(_ stack: NSStackView) -> NSView {
        stack.orientation = .vertical
        stack.alignment = .leading
        stack.spacing = 14
        let v = NSView()
        stack.translatesAutoresizingMaskIntoConstraints = false
        v.addSubview(stack)
        NSLayoutConstraint.activate([
            stack.topAnchor.constraint(equalTo: v.topAnchor, constant: 60),
            stack.leadingAnchor.constraint(equalTo: v.leadingAnchor, constant: 80),
            stack.trailingAnchor.constraint(lessThanOrEqualTo: v.trailingAnchor, constant: -80),
        ])
        return v
    }
}

// MARK: - 答题会话界面

final class QuizScreen {
    private let questions: [Question]
    private let isWrongReview: Bool
    private var index = 0
    private var correct = 0
    private var answered = 0
    private var selected: Int?
    private var submitted = false
    private var fillField: NSTextField?

    init(questions: [Question], isWrongReview: Bool = false) {
        self.questions = questions
        self.isWrongReview = isWrongReview
    }

    var view: NSView { build() }

    private func build() -> NSView {
        let q = questions[index]

        let back = ActionButton.plain("← 返回", action: { Screens.showHome() })
        let counter = Theme.label("第 \(index + 1) / \(questions.count) 题", 13, .medium)
        let kpLabel = Theme.label(q.kp, 11, .regular, color: Theme.ink3)
        let top = NSStackView(views: [back, counter, kpLabel])
        top.orientation = .horizontal; top.spacing = 14; top.alignment = .centerY

        let stem = Theme.label(q.stem, 16, .semibold)
        stem.lineBreakMode = .byWordWrapping

        var body: [NSView] = [top, stem]

        if q.isChoice, let options = q.options {
            for (i, o) in options.enumerated() {
                let b = ActionButton()
                b.title = "\(["A","B","C","D"][i]). \(o)"
                b.alignment = .left
                b.font = NSFont.systemFont(ofSize: Theme.sp(14))
                b.bezelStyle = .rounded
                b.wantsLayer = true
                b.layer?.cornerRadius = 6
                b.layer?.borderWidth = 1.5
                let chosen = selected == i
                let isCorrectOpt = i == q.answer
                if submitted {
                    b.layer?.borderColor = (isCorrectOpt ? Theme.green : Theme.line).cgColor
                    b.layer?.backgroundColor = (isCorrectOpt ? Theme.green.withAlphaComponent(0.12) : NSColor.clear).cgColor
                } else {
                    b.layer?.borderColor = (chosen ? Theme.brand : Theme.line).cgColor
                    b.layer?.backgroundColor = (chosen ? Theme.brandSoft.cgColor : Theme.card.cgColor)
                }
                b.isEnabled = !submitted
                b.onTap = {
                    self.selected = i
                    Router.shared.show { self.build() }
                }
                b.widthAnchor.constraint(equalToConstant: 560).isActive = true
                body.append(b)
            }
        } else {
            let f = NSTextField(string: "")
            f.placeholderString = "输入答案"
            f.font = NSFont.systemFont(ofSize: Theme.sp(16))
            f.isEnabled = !submitted
            fillField = f
            f.widthAnchor.constraint(equalToConstant: 300).isActive = true
            body.append(f)
        }

        // 反馈区
        if submitted {
            let isRight = (q.isChoice ? (selected == q.answer) : (fillField?.stringValue.trimmingCharacters(in: .whitespaces) == q.answerText))
            let fb = Theme.label(isRight ? "答对了" : "答错了", 15, .bold, color: isRight ? Theme.green : Theme.red)
            let detail = Theme.label(q.isChoice ? "正确答案：\(q.correctText)" : "正确答案：\(q.answerText ?? "")", 13, .regular, color: Theme.ink2)
            let explain = Theme.label(q.explain ?? "", 12.5, .regular, color: Theme.ink2)
            explain.lineBreakMode = .byWordWrapping
            body.append(Theme.card([fb, detail, explain]))
        }

        // 底部按钮
        var bottom: NSView
        if submitted {
            let isLast = index == questions.count - 1
            bottom = ActionButton.primary(isLast ? "查看结果" : "下一题", action: {
                if isLast {
                    Screens.showResult(answered: self.answered, correct: self.correct, total: self.questions.count)
                } else {
                    self.index += 1; self.selected = nil; self.submitted = false; self.fillField = nil
                    Router.shared.show { self.build() }
                }
            })
        } else {
            bottom = ActionButton.primary("提交答案", action: { self.submit() })
        }
        body.append(bottom)

        let stack = NSStackView(views: body)
        return padded2(stack)
    }

    private func submit() {
        let q = questions[index]
        let st = AppStore.shared
        let isRight: Bool
        if q.isChoice {
            isRight = selected == q.answer
        } else {
            isRight = fillField?.stringValue.trimmingCharacters(in: .whitespaces) == q.answerText
        }
        answered += 1
        if isRight { correct += 1 }
        st.record(q: q, correct: isRight)
        submitted = true
        Router.shared.show { self.build() }
    }

    private func padded2(_ stack: NSStackView) -> NSView {
        stack.orientation = .vertical
        stack.alignment = .leading
        stack.spacing = 12
        stack.edgeInsets = NSEdgeInsets(top: 20, left: 24, bottom: 20, right: 24)
        let scroll = NSScrollView()
        scroll.hasVerticalScroller = true
        scroll.drawsBackground = true
        scroll.backgroundColor = NSColor.windowBackgroundColor
        stack.translatesAutoresizingMaskIntoConstraints = false
        scroll.documentView = stack
        NSLayoutConstraint.activate([
            stack.widthAnchor.constraint(equalTo: scroll.contentView.widthAnchor),
            stack.topAnchor.constraint(equalTo: scroll.contentView.topAnchor),
            stack.leadingAnchor.constraint(equalTo: scroll.contentView.leadingAnchor),
        ])
        return scroll
    }
}

// 让 NSSegmentedControl / NSStepper 能绑定闭包（需被强引用持有）
private final class SegmentHandler: NSObject {
    let action: (Int) -> Void
    init(_ a: @escaping (Int) -> Void) { action = a }
    @objc func changed(_ sender: NSSegmentedControl) { action(sender.selectedSegment) }
}
private final class StepperHandler: NSObject {
    let action: () -> Void
    init(_ a: @escaping () -> Void) { action = a }
    @objc func changed(_ sender: NSStepper) { action() }
}
