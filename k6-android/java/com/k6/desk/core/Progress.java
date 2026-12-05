package com.k6.desk.core;

import android.util.Log;

import org.json.JSONArray;
import org.json.JSONObject;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * 掌握度账本：以「知识点」为最小单位记录，教材版本只是知识点的不同编排方式。
 *
 * <p><b>单元初通</b>：该单元每个知识点都满足 ①题目全部做过一遍 ②累计正确率 ≥ 80%
 * ③连续答对 ≥ 2 题（答错即清零，防蒙对）。<br>
 * <b>知识点已掌握</b>：初通之后再完成一轮「复核」，该知识点本轮回正确率 ≥ 90%。<br>
 * <b>学科通关</b>：该学科全部知识点已掌握，且跨单元综合测试正确率 ≥ 90%。</p>
 *
 * <p>防刷题：单题作答短于 {@link #FAST_MS} 且答对的，只记「做过」，不计入正确率与连对，
 * 因此快速乱点不可能凑出掌握度。</p>
 */
public class Progress {

    public static final int FAST_MS = 3500;

    public static final float COVER_ALL = 1.0f;
    public static final int PASS_ACC = 80;
    public static final int STREAK_NEED = 2;
    public static final int REVIEW_ACC = 90;
    public static final int EXAM_ACC = 90;

    public static final int UNIT_NEW = 0;
    public static final int UNIT_DOING = 1;
    public static final int UNIT_FIRST = 2;
    public static final int UNIT_MASTER = 3;

    private final Prefs prefs;
    private final Bank bank;

    /** 每题：{作答次数, 答对次数} */
    private final Map<String, int[]> qs = new HashMap<>();
    /** 每知识点：{连对, 作答, 答对, 是否已复核} */
    private final Map<String, int[]> kps = new HashMap<>();
    private final Set<String> lessons = new HashSet<>();
    private final Set<String> exams = new HashSet<>();

    public Progress(Prefs p, Bank b) {
        prefs = p;
        bank = b;
        load();
    }

    // ---------------- 记录 ----------------

    /** @param fast 作答过快（<3.5s）且答对时，不计入掌握度 */
    public synchronized void record(Bank.Q q, boolean ok, boolean fast) {
        if (q == null) return;
        int[] qv = qs.get(q.id);
        if (qv == null) { qv = new int[]{0, 0}; qs.put(q.id, qv); }
        qv[0]++;
        if (ok) qv[1]++;

        if (fast) return;   // 秒答只算「做过」，不给掌握度

        int[] kv = kps.get(q.kp);
        if (kv == null) { kv = new int[]{0, 0, 0, 0}; kps.put(q.kp, kv); }
        kv[1]++;
        if (ok) {
            kv[0]++;
            kv[2]++;
        } else {
            kv[0] = 0;
        }
    }

    /** 复核结果：kpStats 为 kp → {答对, 作答} */
    public synchronized int finishReview(Map<String, int[]> kpStats) {
        int promoted = 0;
        for (Map.Entry<String, int[]> e : kpStats.entrySet()) {
            int[] s = e.getValue();
            if (s[1] < 3) continue;          // 复核抽样不足 3 题不判定，避免一题定生死
            if (state(e.getKey()) < 1) continue;
            if (s[0] * 100 < s[1] * REVIEW_ACC) continue;
            int[] kv = kps.get(e.getKey());
            if (kv == null) continue;
            if (kv[3] == 0) {
                kv[3] = 1;
                promoted++;
            }
        }
        save();
        return promoted;
    }

    public synchronized boolean finishExam(String subjectKey, int correct, int total) {
        // 有效作答不足 10 题不判定：秒答不计入，防止连点凑通过率
        boolean pass = total >= 10 && correct * 100 >= total * EXAM_ACC;
        if (pass) {
            exams.add(subjectKey);
            save();
        }
        return pass;
    }

    public synchronized void markLesson(String unitId) {
        if (lessonId(unitId) == null && lessons.add(unitId)) save();
    }

    public boolean lessonDone(String unitId) {
        return unitId != null && lessons.contains(unitId);
    }

    public boolean examPassed(String subjectKey) {
        return exams.contains(subjectKey);
    }

    // ---------------- 判定 ----------------

    public int answeredTimes(String qid) {
        int[] v = qs.get(qid);
        return v == null ? 0 : v[0];
    }

    public int correctTimes(String qid) {
        int[] v = qs.get(qid);
        return v == null ? 0 : v[1];
    }

    public int streak(String kp) {
        int[] v = kps.get(kp);
        return v == null ? 0 : v[0];
    }

    public int kpAcc(String kp) {
        int[] v = kps.get(kp);
        if (v == null || v[1] == 0) return 0;
        return Math.round(v[2] * 100f / v[1]);
    }

    public boolean kpCovered(String kp) {
        List<Bank.Q> list = bank.ofKp(kp);
        if (list.isEmpty()) return false;
        for (Bank.Q q : list) if (answeredTimes(q.id) == 0) return false;
        return true;
    }

    /** 0 未通，1 初通，2 已掌握 */
    public int state(String kp) {
        int[] v = kps.get(kp);
        if (v != null && v[3] == 1) return 2;
        if (kpCovered(kp) && kpAcc(kp) >= PASS_ACC && streak(kp) >= STREAK_NEED) return 1;
        return 0;
    }

    public int unitState(Curriculum.Unit u) {
        if (u == null) return UNIT_NEW;
        int sum = 0;
        for (String kp : u.kp) {
            sum += state(kp);
        }
        if (sum == 0) return anyAnswered(u) ? UNIT_DOING : UNIT_NEW;
        if (sum >= 2 * u.kp.length) return UNIT_MASTER;
        if (sum >= u.kp.length) return UNIT_FIRST;
        return UNIT_DOING;
    }

    private boolean anyAnswered(Curriculum.Unit u) {
        for (Bank.Q q : bank.ofUnit(u)) if (answeredTimes(q.id) > 0) return true;
        return false;
    }

    public int unitTotal(Curriculum.Unit u) {
        return bank.ofUnit(u).size();
    }

    public int unitDone(Curriculum.Unit u) {
        int n = 0;
        for (Bank.Q q : bank.ofUnit(u)) if (answeredTimes(q.id) > 0) n++;
        return n;
    }

    public int unitAcc(Curriculum.Unit u) {
        int a = 0, c = 0;
        for (Bank.Q q : bank.ofUnit(u)) {
            a += answeredTimes(q.id);
            c += correctTimes(q.id);
        }
        return a == 0 ? 0 : Math.round(c * 100f / a);
    }

    public int masteredCount(Curriculum.Subject s, Curriculum c) {
        if (s == null) return 0;
        int n = 0;
        for (String kp : c.kpsOf(s)) if (state(kp) == 2) n++;
        return n;
    }

    public int firstCount(Curriculum.Subject s, Curriculum c) {
        if (s == null) return 0;
        int n = 0;
        for (String kp : c.kpsOf(s)) if (state(kp) >= 1) n++;
        return n;
    }

    /** 学科全部知识点已掌握（不含综合测试） */
    public boolean kpsAllMastered(Curriculum.Subject s, Curriculum c) {
        List<String> all = c.kpsOf(s);
        if (all.isEmpty()) return false;
        for (String kp : all) if (state(kp) != 2) return false;
        return true;
    }

    /** 学科通关：全部知识点已掌握 + 综合测试达标 */
    public boolean subjectPassed(Curriculum.Subject s, Curriculum c, String key) {
        return kpsAllMastered(s, c) && examPassed(key);
    }

    /** 当前单元里离初通还差的项，用于界面提示 */
    public String[] gaps(Curriculum.Unit u) {
        int total = unitTotal(u);
        int done = unitDone(u);
        int needAcc = unitAcc(u);
        int weakStreak = 0, weakCover = 0, weakAcc = 0;
        for (String kp : u.kp) {
            if (!kpCovered(kp)) weakCover++;
            else if (kpAcc(kp) < PASS_ACC) weakAcc++;
            else if (streak(kp) < STREAK_NEED) weakStreak++;
        }
        List<String> out = new ArrayList<>();
        if (done < total) out.add("题目还差 " + (total - done) + " 道没做");
        if (weakAcc > 0) out.add(weakAcc + " 个知识点正确率不足 " + PASS_ACC + "%");
        if (weakStreak > 0) out.add(weakStreak + " 个知识点连对不足 " + STREAK_NEED + " 题");
        if (needAcc < PASS_ACC && done >= total) out.add("单元正确率 " + needAcc + "%，需要 " + PASS_ACC + "%");
        return out.toArray(new String[0]);
    }

    /** 该学科有多少知识点已掌握 / 总数 */
    public int[] subjectStats(Curriculum.Subject s, Curriculum c) {
        List<String> all = c.kpsOf(s);
        int m = 0, f = 0;
        for (String kp : all) {
            int st = state(kp);
            if (st == 2) m++;
            if (st >= 1) f++;
        }
        return new int[]{m, f, all.size()};
    }

    // ---------------- 持久化 ----------------

    private void load() {
        try {
            String raw = prefs.learnJson();
            if (raw == null || raw.isEmpty()) return;
            JSONObject o = new JSONObject(raw);
            JSONObject qo = o.optJSONObject("q");
            if (qo != null) {
                java.util.Iterator<String> it = qo.keys();
                while (it.hasNext()) {
                    String k = it.next();
                    JSONArray a = qo.getJSONArray(k);
                    qs.put(k, new int[]{a.optInt(0, 0), a.optInt(1, 0)});
                }
            }
            JSONObject ko = o.optJSONObject("kp");
            if (ko != null) {
                java.util.Iterator<String> it = ko.keys();
                while (it.hasNext()) {
                    String k = it.next();
                    JSONArray a = ko.getJSONArray(k);
                    kps.put(k, new int[]{a.optInt(0, 0), a.optInt(1, 0),
                            a.optInt(2, 0), a.optInt(3, 0)});
                }
            }
            JSONArray l = o.optJSONArray("ls");
            for (int i = 0; l != null && i < l.length(); i++) lessons.add(l.getString(i));
            JSONArray e = o.optJSONArray("ex");
            for (int i = 0; e != null && i < e.length(); i++) exams.add(e.getString(i));
        } catch (Exception ex) {
            Log.w("K6Progress", "load failed: " + ex);
        }
    }

    public synchronized void save() {
        try {
            JSONObject o = new JSONObject();

            JSONObject qo = new JSONObject();
            for (Map.Entry<String, int[]> e : qs.entrySet()) {
                JSONArray a = new JSONArray();
                a.put(e.getValue()[0]);
                a.put(e.getValue()[1]);
                qo.put(e.getKey(), a);
            }
            o.put("q", qo);

            JSONObject ko = new JSONObject();
            for (Map.Entry<String, int[]> e : kps.entrySet()) {
                JSONArray a = new JSONArray();
                for (int v : e.getValue()) a.put(v);
                ko.put(e.getKey(), a);
            }
            o.put("kp", ko);

            JSONArray l = new JSONArray();
            for (String s : lessons) l.put(s);
            o.put("ls", l);

            JSONArray ex = new JSONArray();
            for (String s : exams) ex.put(s);
            o.put("ex", ex);

            prefs.setLearnJson(o.toString());
        } catch (Exception e) {
            Log.e("K6Progress", "save failed", e);
        }
    }

    public synchronized void resetAll() {
        qs.clear();
        kps.clear();
        lessons.clear();
        exams.clear();
        save();
    }

    /** 验收演示用：直接把一个学科标为已掌握（家长页二次确认后调用） */
    public synchronized void forceMaster(Curriculum.Subject s, Curriculum c, String key) {
        if (s == null) return;
        for (String kp : c.kpsOf(s)) {
            int[] kv = kps.get(kp);
            if (kv == null) { kv = new int[]{0, 0, 0, 0}; kps.put(kp, kv); }
            kv[3] = 1;
        }
        exams.add(key);
        save();
    }

    private String lessonId(String unitId) {
        return lessons.contains(unitId) ? unitId : null;
    }

    /** 学科键：年级|学科 */
    public static String subjectKey(String gid, String sid) {
        return gid + "|" + sid;
    }
}
