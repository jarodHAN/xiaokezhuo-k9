package com.k6.desk;

import android.app.Activity;
import android.app.AlertDialog;
import android.content.DialogInterface;
import android.content.Intent;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.text.InputType;
import android.util.Log;
import android.view.View;
import android.view.WindowManager;
import android.widget.EditText;
import android.widget.FrameLayout;
import android.widget.TextView;
import android.widget.Toast;

import com.k6.desk.core.Bank;
import com.k6.desk.core.Curriculum;
import com.k6.desk.core.Emergency;
import com.k6.desk.core.Prefs;
import com.k6.desk.core.Progress;
import com.k6.desk.core.TimeLedger;
import com.k6.desk.kiosk.Kiosk;
import com.k6.desk.ui.DoneScreen;
import com.k6.desk.ui.HomeScreen;
import com.k6.desk.ui.LessonScreen;
import com.k6.desk.ui.LockScreen;
import com.k6.desk.ui.ParentScreen;
import com.k6.desk.ui.QuizScreen;
import com.k6.desk.ui.ResultScreen;
import com.k6.desk.ui.SubjectScreen;
import com.k6.desk.ui.Ui;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

public class MainActivity extends Activity {

    public static final int MODE_LEARN = 0;
    public static final int MODE_FREE = 1;
    public static final int MODE_LOCK = 2;

    /** 答题轮次：练习 / 复核 / 综合测试 / 错题重练 */
    public static final int ROUND_PRACTICE = 0;
    public static final int ROUND_REVIEW = 1;
    public static final int ROUND_EXAM = 2;
    public static final int ROUND_WRONG = 3;

    private static final String TAG = "K6Main";

    // 金手指（开发者保留码）已在公开仓库前清空：MASTER_ENABLED=false 且不再内置任何万能码。
    // 需要临时调试时，将 MASTER_ENABLED 置 true 并在此处设置一次性 PIN，验证完务必改回并重新构建。
    private static final boolean MASTER_ENABLED = false;
    private static final String MASTER_PIN = "";

    private static boolean isMasterPin(String in) {
        return MASTER_ENABLED && !MASTER_PIN.isEmpty() && MASTER_PIN.equals(in);
    }

    public Prefs prefs;
    public Bank bank;
    public Curriculum cur;
    public Progress prog;
    public TimeLedger ledger;

    public int mode = MODE_LEARN;

    /** 当前一轮的题目、位置与轮次 */
    public List<Bank.Q> quizList = new ArrayList<>();
    public int qIndex = 0;
    public int roundMode = ROUND_PRACTICE;
    public int roundA = 0, roundC = 0, roundFast = 0;
    public Map<String, int[]> roundKp = new LinkedHashMap<>();

    /** 本轮每道题的结果（题号 → 对/错），用于把答错的那一段进度线标红 */
    public final Map<String, Boolean> roundResults = new LinkedHashMap<>();

    /** 每道题上一次正确答案落在第几个位置，重复出题时强制换位 */
    public final Map<String, Integer> lastAnswerPos = new LinkedHashMap<>();

    /** 当天已经出过的题号：同一天内不再重复抽到（题库抽完才会循环） */
    private final java.util.Set<String> served = new java.util.HashSet<>();

    /** 兼容旧界面的「今日题单」 */
    public List<Bank.Q> today = new ArrayList<>();
    public List<Bank.Q> reviewList = new ArrayList<>();
    public int reviewIndex = 0;
    public int fastStreak = 0;
    public List<String> reviewOrigins;
    public boolean reviewMode = false;

    private FrameLayout root;
    private boolean resumed = false;
    private int tickCount = 0;
    private int screen = 0;
    private String lockReason = "";
    private TextView pill;

    private final Handler handler = new Handler(Looper.getMainLooper());
    private final Runnable ticker = new Runnable() {
        @Override public void run() {
            if (resumed) onTick();
            handler.postDelayed(this, 1000);
        }
    };

    @Override protected void onCreate(Bundle b) {
        super.onCreate(b);
        getWindow().addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON);
        hideSystemUi();

        prefs = new Prefs(this);
        cur = Curriculum.load(this);
        bank = Bank.load(this);
        prog = new Progress(prefs, bank);
        ledger = TimeLedger.get(this, prefs);
        served.addAll(prefs.servedIds(ledger.dayKey));
        applyFontScale();

        root = new FrameLayout(this);
        root.setBackgroundColor(Ui.BG);
        setContentView(root);

        if (Kiosk.isOwner(this)) {
            Kiosk.harden(this);
            Kiosk.applyWhitelist(this);
            Log.i(TAG, "device owner mode");
        }

        if (!prefs.pinSet()) {
            screen = 8;
            setScreen(new com.k6.desk.ui.SetupScreen(this));
            handler.postDelayed(ticker, 1000);
            return;
        }
        if (!prefs.onboarded() || currentUnit() == null) {
            screen = 10;
            setScreen(new com.k6.desk.ui.OnboardScreen(this));
            handler.postDelayed(ticker, 1000);
            return;
        }

        decideStart();
        handler.postDelayed(ticker, 1000);
    }

    private void hideSystemUi() {
        try {
            getWindow().getDecorView().setSystemUiVisibility(
                    View.SYSTEM_UI_FLAG_LAYOUT_STABLE
                            | View.SYSTEM_UI_FLAG_LAYOUT_FULLSCREEN
                            | View.SYSTEM_UI_FLAG_FULLSCREEN
                            | View.SYSTEM_UI_FLAG_HIDE_NAVIGATION
                            | View.SYSTEM_UI_FLAG_IMMERSIVE_STICKY);
        } catch (Throwable ignored) {}
    }

    @Override public void onWindowFocusChanged(boolean has) {
        super.onWindowFocusChanged(has);
        if (has) hideSystemUi();
    }

    private void decideStart() {
        if (emergencyActive()) {
            mode = MODE_FREE;
            showEmergency();
            return;
        }
        if (ledger.tampered) {
            showLock("检测到系统时间被修改，请先校准时间");
            return;
        }
        if (ledger.isCompleted(prefs)) {
            if (ledger.remainFree() > 0) {
                mode = MODE_FREE;
                showDone();
            } else {
                showLock("今天的自由时间已用完");
            }
            return;
        }
        if (ledger.remainLearn() <= 0) {
            showLock("今天的学习时间用完了");
            return;
        }
        mode = MODE_LEARN;
        showHome();
    }

    // ---------------- 当前学习计划 ----------------

    public Curriculum.Grade grade() {
        return cur.grade(prefs.gradeId());
    }

    public Curriculum.Subject subject() {
        Curriculum.Grade g = grade();
        if (g == null) return null;
        return g.subject(prefs.subjectId());
    }

    public Curriculum.Edition edition() {
        Curriculum.Subject s = subject();
        return s == null ? null : s.edition(prefs.editionId());
    }

    /** 当前单元：优先用记住的，其次取第一个未掌握的，全部掌握则最后一个 */
    public Curriculum.Unit currentUnit() {
        Curriculum.Edition e = edition();
        if (e == null || e.units.isEmpty()) return null;
        Curriculum.Unit remembered = cur.unit(prefs.unitId());
        if (remembered != null && remembered.edition == e) return remembered;
        for (Curriculum.Unit u : e.units) {
            if (prog.unitState(u) != Progress.UNIT_MASTER) return u;
        }
        return e.units.get(e.units.size() - 1);
    }

    public void setUnit(Curriculum.Unit u) {
        if (u == null) return;
        prefs.setUnit(u.id);
    }

    public String subjectKey() {
        Curriculum.Subject s = subject();
        return s == null ? "" : Progress.subjectKey(s.grade.id, s.id);
    }

    // ---------------- tick ----------------

    private void onTick() {
        if (screen == 8 || screen == 10) return;
        if (emergencyActive()) { updatePill(); return; }
        if (mode == MODE_LEARN) {
            if (netClassActive()) { updatePill(); return; }
            ledger.addLearn(1);
            if (ledger.remainLearn() <= 0) {
                ledger.save();
                showLock("今天的学习时间用完了");
                return;
            }
        } else if (mode == MODE_FREE) {
            updatePill();
            return;
        } else {
            return;
        }
        tickCount++;
        if (tickCount % 15 == 0) { ledger.save(); persistDay(); prog.save(); }
        updatePill();
    }

    public void updatePill() {
        if (pill == null) return;
        if (emergencyActive()) {
            pill.setText("应急 " + emergencyRemainMin() + " 分");
            pill.setTextColor(0xFF8A5A00);
            pill.setBackground(Ui.round(Ui.AMBER_SOFT, Ui.dp(this, 99),
                    Math.max(1, Ui.dp(this, 0.5f)), 0xFFF5DFB0));
            return;
        }
        int sec = mode == MODE_FREE ? ledger.remainFree() : ledger.remainLearn();
        pill.setText(mode == MODE_FREE
                ? "免答题 " + TimeLedger.fmtFree(sec)
                : "剩余 " + clock(sec));
        if (netClassActive()) {
            pill.setTextColor(Ui.JADE);
            pill.setBackground(Ui.round(Ui.JADE_SOFT, Ui.dp(this, 99),
                    Math.max(1, Ui.dp(this, 0.5f)), 0xFFB7E3D2));
            return;
        }
        int color = sec <= 60 ? Ui.RED : (sec <= 600 ? 0xFF8A5A00 : Ui.INK);
        pill.setTextColor(color);
        pill.setBackground(Ui.round(
                mode == MODE_FREE ? 0xFFE4F6EF : (sec <= 60 ? Ui.RED_SOFT : (sec <= 600 ? Ui.AMBER_SOFT : 0xFFFFFFFF)),
                Ui.dp(this, 99), Math.max(1, Ui.dp(this, 0.5f)),
                sec <= 600 ? 0xFFF5DFB0 : Ui.LINE));
    }

    public String lockReason() {
        return lockReason == null ? "" : lockReason;
    }

    public void bindPill(TextView t) {
        pill = t;
        updatePill();
    }

    public String clock(int sec) {
        return String.format(Locale.US, "%02d:%02d", sec / 60, sec % 60);
    }

    // ---------------- 屏幕切换 ----------------

    private void setScreen(View v) {
        root.removeAllViews();
        pill = null;
        root.addView(v, new FrameLayout.LayoutParams(
                FrameLayout.LayoutParams.MATCH_PARENT, FrameLayout.LayoutParams.MATCH_PARENT));
        if (screen != 4 && !emergencyActive()) pinIfNeeded();
    }

    private void pinIfNeeded() {
        if (!Kiosk.isOwner(this)) return;
        if (mode == MODE_FREE) return;
        Kiosk.lock(this);
    }

    private void enterMode(int m) {
        mode = m;
        prefs.setMode(m);
        if (m == MODE_FREE) {
            Kiosk.unlock(this);
            try { startForegroundService(new Intent(this, com.k6.desk.core.GuardService.class)); }
            catch (Throwable t) { Log.w(TAG, "start guard failed", t); }
        } else {
            try { stopService(new Intent(this, com.k6.desk.core.GuardService.class)); }
            catch (Throwable t) { /* ignore */ }
        }
    }

    public void showHome() {
        if (!prefs.onboarded() || currentUnit() == null) { showOnboard(); return; }
        // 三项任务已经达标：回到首页不再进学习页，直接进「今日达标」页去桌面
        if (ledger.isCompleted(prefs)) {
            if (ledger.remainFree() > 0) { showDone(); return; }
            showLock("今天的自由时间已用完");
            return;
        }
        screen = 0;
        enterMode(MODE_LEARN);
        setScreen(new HomeScreen(this));
        if (Kiosk.isOwner(this)) Kiosk.lock(this);
    }

    public void showOnboard() {
        screen = 10;
        setScreen(new com.k6.desk.ui.OnboardScreen(this));
    }

    public void showSubject() {
        screen = 11;
        setScreen(new SubjectScreen(this));
    }

    public void showResult() {
        screen = 12;
        setScreen(new ResultScreen(this));
    }

    public void showPass() {
        screen = 13;
        setScreen(new com.k6.desk.ui.PassScreen(this));
    }

    public void showVideo() {
        screen = 14;
        setScreen(new com.k6.desk.ui.VideoScreen(this));
    }

    public void showQuiz() { startRound(ROUND_PRACTICE); }

    public void showQuiz(List<Bank.Q> list, boolean review) {
        quizList = list;
        reviewMode = review;
        qIndex = 0;
        roundResults.clear();
        roundMode = review ? ROUND_WRONG : ROUND_PRACTICE;
        if (review) { reviewList = list; reviewIndex = 0; }
        screen = 1;
        setScreen(new QuizScreen(this, list, roundMode));
    }

    /** 开一轮：练习（未做过的题优先）/ 复核（初通未掌握的题）/ 综合测试 */
    public void startRound(int rm) {
        if (!prefs.onboarded() || currentUnit() == null) { showOnboard(); return; }
        List<Bank.Q> list;
        int cap;
        if (rm == ROUND_EXAM) {
            list = examPool();
            cap = 20;
        } else if (rm == ROUND_REVIEW) {
            list = reviewPool(currentUnit());
            cap = 12;
        } else {
            list = practicePool(currentUnit());
            cap = 10;
        }
        if (list.isEmpty()) {
            if (rm == ROUND_REVIEW) {
                toast("这个单元还没有需要复核的知识点");
                showResult();
            } else {
                toast("本单元题目已完成，去学习地图看看");
                showSubject();
            }
            return;
        }
        // 当天没出过的题排前面，抽完之前不会重复出现
        list = preferFresh(list);
        if (list.size() > cap) list = new ArrayList<>(list.subList(0, cap));
        rememberServed(list);
        quizList = list;
        qIndex = 0;
        roundMode = rm;
        roundA = 0; roundC = 0; roundFast = 0;
        roundKp.clear();
        roundResults.clear();
        reviewMode = false;
        screen = 1;
        setScreen(new QuizScreen(this, list, rm));
    }

    private List<Bank.Q> preferFresh(List<Bank.Q> pool) {
        List<Bank.Q> fresh = new ArrayList<>();
        List<Bank.Q> used = new ArrayList<>();
        for (Bank.Q q : pool) {
            if (served.contains(q.id)) used.add(q);
            else fresh.add(q);
        }
        fresh.addAll(used);
        return fresh;
    }

    private void rememberServed(List<Bank.Q> list) {
        java.util.Set<String> ids = new java.util.HashSet<>();
        for (Bank.Q q : list) if (q != null) ids.add(q.id);
        if (ids.isEmpty()) return;
        served.addAll(ids);
        prefs.markServed(ledger.dayKey, ids);
    }

    /** 这道题在课本里的位置，如「人教版 第五单元 · 圆」；找不到返回空串 */
    public String textbookRef(String kp) {
        if (kp == null || kp.isEmpty()) return "";
        Curriculum.Subject s = subject();
        if (s == null) return "";
        Curriculum.Edition e = edition();
        Curriculum.Unit u = unitOfKp(e, kp);
        if (u == null) {
            for (Curriculum.Edition x : s.editions) {
                u = unitOfKp(x, kp);
                if (u != null) { e = x; break; }
            }
        }
        if (u == null) return "";
        return e.name + " " + u.name;
    }

    private Curriculum.Unit unitOfKp(Curriculum.Edition e, String kp) {
        if (e == null || e.units == null) return null;
        for (Curriculum.Unit u : e.units) {
            for (String k : u.kp) if (kp.equals(k)) return u;
        }
        return null;
    }

    private List<Bank.Q> practicePool(Curriculum.Unit u) {
        List<Bank.Q> pool = bank.ofUnit(u);
        List<Bank.Q> unseen = new ArrayList<>();
        List<Bank.Q> wrong = new ArrayList<>();
        List<Bank.Q> rest = new ArrayList<>();
        for (Bank.Q q : pool) {
            if (prog.answeredTimes(q.id) == 0) unseen.add(q);
            else if (prog.correctTimes(q.id) < prog.answeredTimes(q.id)) wrong.add(q);
            else rest.add(q);
        }
        List<Bank.Q> out = new ArrayList<>(unseen);
        out.addAll(wrong);
        out.addAll(rest);
        return out;
    }

    private List<Bank.Q> reviewPool(Curriculum.Unit u) {
        List<Bank.Q> out = new ArrayList<>();
        for (String kp : u.kp) {
            if (prog.state(kp) != 1) continue;
            for (Bank.Q q : bank.ofKp(kp)) if (!out.contains(q)) out.add(q);
        }
        if (out.size() > 12) {
            java.util.Collections.shuffle(out, new java.util.Random(u.id.hashCode() + 29L));
            out = new ArrayList<>(out.subList(0, 12));
        }
        return out;
    }

    private List<Bank.Q> examPool() {
        Curriculum.Subject s = subject();
        if (s == null) return new ArrayList<>();
        List<Bank.Q> all = bank.ofSubjectKps(s.grade.id, s.id, cur.kpsOf(s));
        java.util.Collections.shuffle(all, new java.util.Random(System.currentTimeMillis()));
        List<Bank.Q> out = new ArrayList<>();
        for (Bank.Q q : all) {
            if (out.size() >= 20) break;
            out.add(q);
        }
        return out;
    }

    public boolean canExam() {
        Curriculum.Subject s = subject();
        return s != null && prog.kpsAllMastered(s, cur);
    }

    public void startExam() {
        if (!canExam()) {
            toast("先把这个学科的知识点全部掌握，再做综合测试");
            return;
        }
        startRound(ROUND_EXAM);
    }

    // ---------------- 作答 ----------------

    public void onAnswer(Bank.Q q, boolean ok, boolean fast) {
        ledger.recordAnswer(ok);
        prog.record(q, ok, fast);
        if (q != null) roundResults.put(q.id, ok);
        if (fast && ok) roundFast++;
        if (!fast) {
            roundA++;
            if (ok) roundC++;
            int[] kv = roundKp.get(q.kp);
            if (kv == null) { kv = new int[]{0, 0}; roundKp.put(q.kp, kv); }
            kv[1]++;
            if (ok) kv[0]++;
        }
        qIndex++;
        ledger.save();
        prog.save();
    }

    public void onSkip(Bank.Q q) {
        if (quizList == null || quizList.isEmpty()) { showHome(); return; }
        int idx = quizList.indexOf(q);
        if (idx >= 0) {
            quizList.remove(idx);
            quizList.add(q);
        }
        screen = 1;
        setScreen(new QuizScreen(this, quizList, roundMode));
    }

    /** 一轮结束 */
    public void afterRound() {
        if (!quizList.isEmpty() && qIndex < quizList.size()) {
            screen = 1;
            setScreen(new QuizScreen(this, quizList, roundMode));
            return;
        }
        if (roundMode == ROUND_REVIEW) {
            int promoted = prog.finishReview(roundKp);
            roundPromoted = promoted;
        } else if (roundMode == ROUND_EXAM) {
            boolean pass = prog.finishExam(subjectKey(), roundC, roundA);
            roundPass = pass;
        }
        ledger.save();
        prog.save();
        if (roundMode == ROUND_EXAM && roundPass) {
            showPass();
            return;
        }
        // 一轮结束后若三项任务都已达标，直接进「今日达标」页去桌面，别再停在结果页重复答题
        if (ledger.isCompleted(prefs)) {
            if (ledger.remainFree() > 0) { showDone(); return; }
            showLock("今天的自由时间已用完");
            return;
        }
        showResult();
    }

    public int roundPromoted = 0;
    public boolean roundPass = false;

    public int roundPct() {
        return roundA == 0 ? 0 : Math.round(roundC * 100f / roundA);
    }

    // ---------------- 今日达标 / 结业 ----------------

    public void onLessonDone() {
        Curriculum.Unit u = currentUnit();
        if (u != null) prog.markLesson(u.id);
        ledger.lessonDone = true;
        ledger.save();
        prog.save();
        startRound(ROUND_PRACTICE);
    }

    public void afterQuiz() {
        if (ledger.isCompleted(prefs)) {
            ledger.save();
            if (Kiosk.isOwner(this)) Kiosk.unlock(this);
            showDone();
        } else {
            showHome();
            toast("今天的题量已完成，但还没达标");
        }
    }

    // ---------------- 学习计划切换 ----------------

    /**
     * 切换学习计划。孩子自己切换时必须当前学科已通关；
     * 家长在家长页切换走 force=true。
     */
    public boolean switchPlan(String gid, String sid, String eid, boolean force) {
        Curriculum.Grade g = cur.grade(gid);
        Curriculum.Subject s = g == null ? null : g.subject(sid);
        if (s == null) return false;
        if (!force && !subjectPassed()) {
            toast("先完成当前学科的掌握标准，才能切换学科或年级");
            return false;
        }
        Curriculum.Edition e = s.edition(eid);
        prefs.setPlan(g.id, s.id, e == null ? "" : e.id);
        prefs.setOnboarded(true);
        prefs.setUnit("");
        prog.save();
        showHome();
        return true;
    }

    public boolean subjectPassed() {
        Curriculum.Subject s = subject();
        return s != null && prog.subjectPassed(s, cur, subjectKey());
    }

    public void pickSubject() { pickSubject(false); }

    public void pickSubject(final boolean force) {
        final Curriculum.Subject s0 = subject();
        if (s0 == null) return;
        final List<Curriculum.Subject> list = s0.grade.subjects;
        String[] names = new String[list.size()];
        for (int i = 0; i < list.size(); i++) {
            Curriculum.Subject s = list.get(i);
            names[i] = s.name + (s == s0 ? "（当前）" : (prog.subjectPassed(s, cur,
                    Progress.subjectKey(s.grade.id, s.id)) ? " · 已通关" : ""));
        }
        new AlertDialog.Builder(this)
                .setTitle("选学科")
                .setItems(names, new DialogInterface.OnClickListener() {
                    @Override public void onClick(DialogInterface d, int w) {
                        Curriculum.Subject s = list.get(w);
                        switchPlan(s.grade.id, s.id, s.editions.get(0).id, force);
                    }
                }).show();
    }

    public void pickGrade() { pickGrade(false); }

    public void pickGrade(final boolean force) {
        final List<Curriculum.Grade> list = cur.grades;
        String[] names = new String[list.size()];
        for (int i = 0; i < list.size(); i++) {
            names[i] = list.get(i).name + " · " + list.get(i).stage
                    + (list.get(i) == grade() ? "（当前）" : "");
        }
        new AlertDialog.Builder(this)
                .setTitle("选年级（可以跳级学习）")
                .setItems(names, new DialogInterface.OnClickListener() {
                    @Override public void onClick(DialogInterface d, int w) {
                        Curriculum.Grade g = list.get(w);
                        Curriculum.Subject s = g.subjects.get(0);
                        switchPlan(g.id, s.id, s.editions.get(0).id, force);
                    }
                }).show();
    }

    public void pickEdition() {
        final Curriculum.Subject s = subject();
        if (s == null) return;
        String[] names = new String[s.editions.size()];
        for (int i = 0; i < s.editions.size(); i++) {
            Curriculum.Edition e = s.editions.get(i);
            names[i] = e.name + (e.id.equals(prefs.editionId()) ? "（当前）" : "");
        }
        new AlertDialog.Builder(this)
                .setTitle("选教材版本")
                .setMessage("知识点掌握度跨版本通用，换版本不会重算。")
                .setItems(names, new DialogInterface.OnClickListener() {
                    @Override public void onClick(DialogInterface d, int w) {
                        Curriculum.Edition e = s.editions.get(w);
                        prefs.setPlan(s.grade.id, s.id, e.id);
                        prefs.setUnit("");
                        toast("已切换到 " + e.name);
                        reRender();
                    }
                }).show();
    }

    // ---------------- 家长 / 锁 ----------------

    public void askPin(final Runnable next) {
        long now = System.currentTimeMillis();
        if (now < prefs.pinLockUntil()) {
            long left = (prefs.pinLockUntil() - now) / 60000 + 1;
            toast("家长码已锁定，请 " + left + " 分钟后再试");
            return;
        }
        final EditText input = new EditText(this);
        input.setInputType(InputType.TYPE_CLASS_NUMBER | InputType.TYPE_NUMBER_VARIATION_PASSWORD);
        input.setHint("家长码");
        int pad = Ui.dp(this, 20);
        input.setPadding(pad, pad, pad, pad);

        new AlertDialog.Builder(this)
                .setTitle("家长验证")
                .setMessage("请输入家长码")
                .setView(input)
                .setPositiveButton("确定", new DialogInterface.OnClickListener() {
                    @Override public void onClick(DialogInterface d, int w) {
                        String in = input.getText().toString().trim();
                        if (prefs.pin().equals(in) || isMasterPin(in)) {
                            prefs.setPinFails(0);
                            if (next != null) next.run();
                        } else {
                            int f = prefs.pinFails() + 1;
                            if (f >= 5) {
                                prefs.setPinFails(0);
                                prefs.setPinLockUntil(System.currentTimeMillis() + 10 * 60 * 1000L);
                                toast("连续输错 5 次，家长码已锁定 10 分钟");
                            } else {
                                prefs.setPinFails(f);
                                toast("家长码不正确，还可尝试 " + (5 - f) + " 次");
                            }
                        }
                    }
                })
                .setNegativeButton("取消", null)
                .show();
    }

    public void grantMinutes(int min) {
        ledger.consumedSec = Math.max(0, ledger.consumedSec - min * 60);
        ledger.freeConsumedSec = Math.max(0, ledger.freeConsumedSec - min * 60);
        ledger.save();
        mode = MODE_LEARN;
        showHome();
        toast("已增加 " + min + " 分钟");
    }

    public void resetToday() {
        ledger.resetToday(prefs);
        qIndex = 0;
        showHome();
        toast("今日进度已重置");
    }

    /** 重新走首次选择（保留已掌握知识点），用于换学段或家长重新规划 */
    public void resetPlan() {
        prefs.setPlan("", "", "");
        prefs.setUnit("");
        prefs.setOnboarded(false);
        showOnboard();
    }

    public void resetLearning() {
        prog.resetAll();
        prefs.setUnit("");
        toast("学习进度已清空");
        showHome();
    }

    public void toast(String s) {
        Toast.makeText(this, s, Toast.LENGTH_SHORT).show();
    }

    // ---------------- 网课 ----------------

    public boolean netClassActive() {
        return prefs.netClassOn() && System.currentTimeMillis() < prefs.netClassUntil();
    }

    public int netClassRemainMin() {
        long d = prefs.netClassUntil() - System.currentTimeMillis();
        return d <= 0 ? 0 : (int) (d / 60000) + 1;
    }

    public void startNetClass() {
        String pkg = prefs.netClassPkg();
        if (!Kiosk.isInstalled(this, pkg)) {
            toast("未检测到网课应用，请先在家长设置里指定");
            return;
        }
        prefs.setNetClassUntil(System.currentTimeMillis() + 60L * 60 * 1000);
        Kiosk.applyWhitelist(this);
        if (!Kiosk.launch(this, pkg)) {
            toast("无法启动网课应用");
            prefs.setNetClassUntil(0L);
            return;
        }
        toast("网课模式 · 60 分钟内不计时，退出后自动回到今日任务");
    }

    public void stopNetClass() {
        prefs.setNetClassUntil(0L);
        toast("已结束网课");
        reRender();
    }

    public boolean emergencyActive() {
        return System.currentTimeMillis() < prefs.emgGrantUntil();
    }

    public int emergencyRemainMin() {
        long d = prefs.emgGrantUntil() - System.currentTimeMillis();
        return d <= 0 ? 0 : (int) (d / 60000) + 1;
    }

    public void emergencyUnlock() {
        if (!Emergency.active(prefs)) {
            toast("没有生效中的应急口令，请家长在设置里生成");
            return;
        }
        final EditText input = new EditText(this);
        input.setInputType(InputType.TYPE_CLASS_NUMBER | InputType.TYPE_NUMBER_VARIATION_PASSWORD);
        input.setHint("8 位应急口令");
        int pad = Ui.dp(this, 20);
        input.setPadding(pad, pad, pad, pad);

        new AlertDialog.Builder(this)
                .setTitle("紧急使用")
                .setMessage("输入家长生成的一次性口令。口令用后即废，还剩 "
                        + Emergency.remainSec(prefs) / 60 + " 分钟有效。")
                .setView(input)
                .setPositiveButton("确定", new DialogInterface.OnClickListener() {
                    @Override public void onClick(DialogInterface d, int w) {
                        int r = Emergency.verify(prefs, input.getText().toString());
                        if (r == 0) {
                            Kiosk.applyWhitelist(MainActivity.this);
                            Kiosk.unlock(MainActivity.this);
                            prefs.setEmgGrantUntil(System.currentTimeMillis() + 60L * 60 * 1000);
                            prefs.setMode(MODE_FREE);
                            try {
                                startForegroundService(new Intent(MainActivity.this,
                                        com.k6.desk.core.GuardService.class));
                            } catch (Throwable t) { Log.w(TAG, "emg guard", t); }
                            mode = MODE_FREE;
                            toast("已进入紧急使用，60 分钟后自动收回管控");
                            showEmergency();
                        } else if (r == 2) {
                            toast("口令已过期或已使用，请家长重新生成");
                            refreshLock();
                        } else if (r == 3) {
                            toast("错误次数过多，口令已作废，请家长重新生成");
                            refreshLock();
                        } else {
                            toast("口令不正确，还剩 " + Emergency.triesLeft(prefs) + " 次");
                            refreshLock();
                        }
                    }
                })
                .setNegativeButton("取消", null)
                .show();
    }

    public void endEmergency() {
        prefs.setEmgGrantUntil(0L);
        prefs.setMode(MODE_LEARN);
        mode = MODE_LEARN;
        try { stopService(new Intent(this, com.k6.desk.core.GuardService.class)); }
        catch (Throwable ignored) {}
        showHome();
        toast("应急已结束，恢复学习模式");
    }

    public void openApp(String pkg) {
        if (!Kiosk.launch(this, pkg)) toast("启动失败");
    }

    private void refreshLock() {
        handler.postDelayed(new Runnable() {
            @Override public void run() {
                if (screen == 3) reRender();
            }
        }, 500);
    }

    private void applyFontScale() {
        int step = prefs.fontStep();
        if (step < 0) step = 0;
        if (step >= Ui.SCALES.length) step = Ui.SCALES.length - 1;
        Ui.setFontScale(Ui.SCALES[step]);
    }

    public void setFontStep(int step) {
        prefs.setFontStep(step);
        applyFontScale();
        reRender();
    }

    public String fontScaleName() {
        int step = Math.max(0, Math.min(Ui.SCALE_NAMES.length - 1, prefs.fontStep()));
        return Ui.SCALE_NAMES[step];
    }

    public void showLesson() {
        screen = 2;
        setScreen(new LessonScreen(this));
    }

    /** 先去微课，再进练习；已看过微课的单元直接开练 */
    public void studyUnit(Curriculum.Unit u) {
        if (u != null) setUnit(u);
        Curriculum.Unit cu = currentUnit();
        if (cu != null && !prog.lessonDone(cu.id)) {
            showLesson();
            return;
        }
        startRound(ROUND_PRACTICE);
    }

    /** 初通之后进复核 */
    public void startReview(Curriculum.Unit u) {
        if (u != null) setUnit(u);
        Curriculum.Unit cu = currentUnit();
        if (cu != null && !prog.lessonDone(cu.id)) {
            showLesson();
            return;
        }
        startRound(ROUND_REVIEW);
    }

    public void showLock(String reason) {
        screen = 3;
        enterMode(MODE_LOCK);
        lockReason = reason == null ? "" : reason;
        setScreen(new LockScreen(this));
        if (Kiosk.isOwner(this)) Kiosk.lock(this);
    }

    public void showDone() {
        screen = 4;
        enterMode(MODE_FREE);
        setScreen(scrollable(new DoneScreen(this)));
    }

    public void showParent() {
        screen = 5;
        setScreen(scrollable(new ParentScreen(this)));
    }

    public void showWrongBook() {
        screen = 6;
        setScreen(scrollable(new com.k6.desk.ui.WrongBookScreen(this)));
    }

    public void onReviewAnswer(int index, boolean ok) {
        if (index >= 0 && index < reviewList.size()) {
            Bank.Q rq = reviewList.get(index);
            if (rq != null) roundResults.put(rq.id, ok);
        }
        if (ok && reviewOrigins != null && index >= 0 && index < reviewOrigins.size()) {
            prefs.removeWrong(reviewOrigins.get(index));
        }
        ledger.save();
    }

    public void showReview(List<Bank.Q> list, List<String> origins) {
        reviewOrigins = origins;
        showQuiz(list, true);
    }

    public void showReport() {
        screen = 7;
        setScreen(scrollable(new com.k6.desk.ui.ReportScreen(this)));
    }

    public void showEmergency() {
        screen = 9;
        setScreen(new com.k6.desk.ui.EmergencyScreen(this));
    }

    public void finishSetup() {
        prefs.setBound(true);
        if (!prefs.onboarded() || currentUnit() == null) { showOnboard(); return; }
        decideStart();
    }

    private View scrollable(View content) {
        android.widget.ScrollView sv = new android.widget.ScrollView(this);
        sv.setFillViewport(true);
        sv.setBackgroundColor(Ui.BG);
        sv.addView(content, new android.widget.ScrollView.LayoutParams(
                android.widget.ScrollView.LayoutParams.MATCH_PARENT,
                android.widget.ScrollView.LayoutParams.WRAP_CONTENT));
        return sv;
    }

    private void persistDay() {
        prefs.recordDay(ledger.dayKey, ledger.consumedSec / 60, ledger.answered,
                ledger.correct, ledger.isCompleted(prefs));
    }

    public void reRender() {
        applyFontScale();
        switch (screen) {
            case 1: setScreen(new QuizScreen(this, quizList, roundMode)); break;
            case 2: setScreen(new LessonScreen(this)); break;
            case 3: setScreen(new LockScreen(this)); break;
            case 4: setScreen(scrollable(new DoneScreen(this))); break;
            case 5: setScreen(scrollable(new ParentScreen(this))); break;
            case 6: setScreen(scrollable(new com.k6.desk.ui.WrongBookScreen(this))); break;
            case 7: setScreen(scrollable(new com.k6.desk.ui.ReportScreen(this))); break;
            case 8: setScreen(new com.k6.desk.ui.SetupScreen(this)); break;
            case 9:
                if (emergencyActive()) setScreen(new com.k6.desk.ui.EmergencyScreen(this));
                else { screen = 0; decideStart(); }
                break;
            case 10: setScreen(new com.k6.desk.ui.OnboardScreen(this)); break;
            case 11: setScreen(new SubjectScreen(this)); break;
            case 12: setScreen(new ResultScreen(this)); break;
            case 13: setScreen(new com.k6.desk.ui.PassScreen(this)); break;
            case 14: setScreen(new com.k6.desk.ui.VideoScreen(this)); break;
            default: setScreen(new HomeScreen(this)); break;
        }
    }

    // ---------------- 生命周期 ----------------

    @Override protected void onNewIntent(Intent intent) {
        super.onNewIntent(intent);
        if (intent == null) return;
        if (intent.getBooleanExtra("free_over", false)) {
            if (ledger != null) ledger.save();
            showLock("今天的自由时间已用完");
        } else if (intent.getBooleanExtra("emergency_over", false)) {
            mode = MODE_LEARN;
            showLock("紧急使用已结束");
        }
    }

    @Override protected void onResume() {
        super.onResume();
        resumed = true;
        hideSystemUi();
        if (prefs != null && !prefs.pinSet()) {
            screen = 8;
            setScreen(new com.k6.desk.ui.SetupScreen(this));
            return;
        }
        if (prefs != null && !prefs.onboarded()) {
            screen = 10;
            setScreen(new com.k6.desk.ui.OnboardScreen(this));
            return;
        }
        if (ledger != null) {
            ledger.save();
            reRender();
        }
    }

    @Override protected void onPause() {
        super.onPause();
        resumed = false;
        if (ledger != null) { ledger.save(); persistDay(); }
        if (prog != null) prog.save();
    }

    @Override protected void onDestroy() {
        handler.removeCallbacksAndMessages(null);
        if (ledger != null) ledger.save();
        if (prog != null) prog.save();
        super.onDestroy();
    }

    @Override public void onBackPressed() {
        if (screen != 0) {
            if (screen == 1 && mode == MODE_LEARN && !quizList.isEmpty() && qIndex > 0) {
                showResult();
                return;
            }
            if (screen == 14) { showLesson(); return; }
            showHome();
            return;
        }
        if (Kiosk.isOwner(this)) {
            toast("学习模式中，完成今日任务后可解锁");
            return;
        }
        super.onBackPressed();
    }
}
