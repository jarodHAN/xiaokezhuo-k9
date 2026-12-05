import Foundation

// MARK: - 数据模型（与 k6-android/assets 的 JSON 结构一一对应）

struct Question: Codable {
    let id: String
    let g: String
    let s: String
    let kp: String
    let type: String          // "choice" | "fill"
    let stem: String
    let explain: String?
    let options: [String]?
    let answer: Int?
    let answerText: String?

    var isChoice: Bool { type == "choice" }
    var correctText: String {
        if let o = options, let a = answer, a >= 0 && a < o.count { return o[a] }
        if let t = answerText { return t }
        return ""
    }
}

struct Unit: Codable {
    let id: String
    let name: String
    let kp: [String]
    let ls: String
}

struct Edition: Codable {
    let id: String
    let name: String
    let note: String?
    let units: [Unit]
}

struct Subject: Codable {
    let id: String
    let name: String
    let glyph: String?
    let color: String?
    let editions: [Edition]
}

struct Grade: Codable {
    let id: String
    let name: String
    let stage: String?
    let note: String?
    let subjects: [Subject]
}

struct Lesson: Codable {
    let t: String
    let p: [[String]]
}

struct Curriculum: Codable {
    let schema: Int
    let version: String
    let banks: [String]
    let grades: [Grade]
    let lessons: [String: Lesson]
}

// MARK: - 数据中心：加载课程树与全部题库，建立索引

final class DataCenter {
    static let shared = DataCenter()

    private(set) var curriculum: Curriculum?
    private(set) var allQuestions: [Question] = []
    private(set) var questionsByKp: [String: [Question]] = [:]

    private init() {}

    /// 在多个位置查找数据目录（.app 内 Resources / 开发目录 / 仓库相对路径）
    private func assetURL(_ name: String) -> URL? {
        let candidates: [URL] = [
            Bundle.main.resourceURL.map { $0.appendingPathComponent("assets/\(name)") },
            URL(fileURLWithPath: FileManager.default.currentDirectoryPath).appendingPathComponent("assets/\(name)"),
            URL(fileURLWithPath: FileManager.default.currentDirectoryPath).appendingPathComponent("../k6-android/assets/\(name)"),
        ].compactMap { $0 }
        for u in candidates where FileManager.default.fileExists(atPath: u.path) {
            return u
        }
        return nil
    }

    func load() throws {
        guard let curURL = assetURL("curriculum.json") else {
            throw NSError(domain: "K6Desk", code: 1, userInfo: [NSLocalizedDescriptionKey: "找不到 curriculum.json"])
        }
        let curData = try Data(contentsOf: curURL)
        let cur = try JSONDecoder().decode(Curriculum.self, from: curData)
        curriculum = cur

        var qs: [Question] = []
        for b in cur.banks {
            if let url = assetURL(b), let d = try? Data(contentsOf: url),
               let arr = try? JSONDecoder().decode([Question].self, from: d) {
                qs.append(contentsOf: arr)
            }
        }
        allQuestions = qs
        questionsByKp = Dictionary(grouping: qs, by: { $0.kp })
    }

    // MARK: 查找辅助
    func grade(_ id: String?) -> Grade? { curriculum?.grades.first { $0.id == id } }
    func subject(_ gid: String?, _ sid: String?) -> Subject? { grade(gid)?.subjects.first { $0.id == sid } }
    func edition(_ gid: String?, _ sid: String?, _ eid: String?) -> Edition? {
        subject(gid, sid)?.editions.first { $0.id == eid }
    }
    func unit(_ gid: String?, _ sid: String?, _ eid: String?, _ uid: String?) -> Unit? {
        edition(gid, sid, eid)?.units.first { $0.id == uid }
    }
    func lesson(_ key: String?) -> Lesson? {
        guard let k = key else { return nil }
        return curriculum?.lessons[k]
    }
    /// 某单元的知识点对应题目
    func questions(for unit: Unit) -> [Question] {
        unit.kp.flatMap { questionsByKp[$0] ?? [] }
    }
    func question(byId id: String) -> Question? {
        allQuestions.first { $0.id == id }
    }
}
