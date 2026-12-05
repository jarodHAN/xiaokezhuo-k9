import Foundation

/// 应用状态与进度（UserDefaults 持久化，等价于 Android 的 Prefs / Progress）
final class AppStore {
    static let shared = AppStore()
    private let d = UserDefaults.standard
    private init() {}

    // MARK: 基本设置
    var childName: String {
        get { d.string(forKey: "childName") ?? "小同学" }
        set { d.set(newValue, forKey: "childName") }
    }
    var onboarded: Bool {
        get { d.bool(forKey: "onboarded") }
        set { d.set(newValue, forKey: "onboarded") }
    }
    var gradeId: String? {
        get { d.string(forKey: "gradeId") }
        set { d.set(newValue, forKey: "gradeId") }
    }
    var subjectId: String? {
        get { d.string(forKey: "subjectId") }
        set { d.set(newValue, forKey: "subjectId") }
    }
    var editionId: String? {
        get { d.string(forKey: "editionId") }
        set { d.set(newValue, forKey: "editionId") }
    }
    var unitId: String? {
        get { d.string(forKey: "unitId") }
        set { d.set(newValue, forKey: "unitId") }
    }

    var dailyTarget: Int {
        get { max(1, d.object(forKey: "dailyTarget") as? Int ?? 15) }
        set { d.set(newValue, forKey: "dailyTarget") }
    }
    var passRate: Int {   // 百分数，默认 80
        get { min(100, max(1, d.object(forKey: "passRate") as? Int ?? 80)) }
        set { d.set(newValue, forKey: "passRate") }
    }
    var freeMinutes: Int {
        get { max(1, d.object(forKey: "freeMinutes") as? Int ?? 60) }
        set { d.set(newValue, forKey: "freeMinutes") }
    }
    var fontStep: Int {   // 0 标准 / 1 大 / 2 特大 / 3 超大
        get { min(3, max(0, d.object(forKey: "fontStep") as? Int ?? 1)) }
        set { d.set(newValue, forKey: "fontStep") }
    }

    // MARK: 学习进度
    var servedIds: Set<String> {
        get { Set(d.stringArray(forKey: "servedIds") ?? []) }
        set { d.set(Array(newValue), forKey: "servedIds") }
    }
    var wrongIds: Set<String> {
        get { Set(d.stringArray(forKey: "wrongIds") ?? []) }
        set { d.set(Array(newValue), forKey: "wrongIds") }
    }
    var kpStreak: [String: Int] {
        get { d.dictionary(forKey: "kpStreak") as? [String: Int] ?? [:] }
        set { d.set(newValue, forKey: "kpStreak") }
    }
    var kpDone: [String: Int] {   // kp -> 已做对数量
        get { d.dictionary(forKey: "kpDone") as? [String: Int] ?? [:] }
        set { d.set(newValue, forKey: "kpDone") }
    }
    var masteredKp: Set<String> {
        get { Set(d.stringArray(forKey: "masteredKp") ?? []) }
        set { d.set(Array(newValue), forKey: "masteredKp") }
    }

    /// 今日统计 key：dateString -> "答对,已答"
    private func dayKey(_ date: Date = Date()) -> String {
        let f = DateFormatter(); f.dateFormat = "yyyy-MM-dd"; return f.string(from: date)
    }
    func todayStats() -> (answered: Int, correct: Int) {
        let k = "dayStats." + dayKey()
        let arr = d.stringArray(forKey: k) ?? []
        let a = arr.count > 1 ? (Int(arr[1]) ?? 0) : 0
        let c = arr.count > 0 ? (Int(arr[0]) ?? 0) : 0
        return (a, c)
    }
    func addAnswer(correct: Bool) {
        let (a, c) = todayStats()
        d.set(["\(c + (correct ? 1 : 0))", "\(a + 1)"], forKey: "dayStats." + dayKey())
    }

    // MARK: 记录答题结果
    func record(q: Question, correct: Bool) {
        servedIds.insert(q.id)
        addAnswer(correct: correct)
        if correct {
            kpStreak[q.kp] = (kpStreak[q.kp] ?? 0) + 1
            kpDone[q.kp] = (kpDone[q.kp] ?? 0) + 1
            if (kpStreak[q.kp] ?? 0) >= 2 { masteredKp.insert(q.kp) }
            wrongIds.remove(q.id)
        } else {
            kpStreak[q.kp] = 0
            wrongIds.insert(q.id)
        }
    }

    // MARK: 近 7 天统计
    func last7Days() -> [(label: String, value: Int)] {
        var out: [(String, Int)] = []
        let f = DateFormatter(); f.dateFormat = "MM/dd"
        for i in stride(from: 6, through: 0, by: -1) {
            let day = Calendar.current.date(byAdding: .day, value: -i, to: Date())!
            let k = "dayStats." + dayKey(day)
            let arr = d.stringArray(forKey: k) ?? []
            let a = arr.count > 1 ? (Int(arr[1]) ?? 0) : 0
            out.append((f.string(from: day), a))
        }
        return out
    }

    func resetProgress() {
        servedIds = []; wrongIds = []; kpStreak = [:]; kpDone = [:]; masteredKp = []
    }

    func resetAll() {
        if let bundle = Bundle.main.bundleIdentifier {
            d.removePersistentDomain(forName: bundle)
        }
    }
}
