package com.k6.desk.ui;

import android.view.Gravity;
import android.view.View;
import android.widget.FrameLayout;
import android.widget.LinearLayout;
import android.widget.TextView;

import com.k6.desk.MainActivity;
import com.k6.desk.core.Curriculum;
import com.k6.desk.core.Progress;

/** 今日任务（首页）：围绕「当前单元的微课 + 练习 + 错题」组织 */
public class HomeScreen extends LinearLayout {

    private final MainActivity a;

    public HomeScreen(MainActivity act) {
        super(act);
        a = act;
        setOrientation(VERTICAL);
        setBackgroundColor(Ui.BG);
        setPadding(Ui.dp(act, 26), Ui.dp(act, 16), Ui.dp(act, 26), Ui.dp(act, 18));

        addView(topBar());
        addView(body(), new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, 0, 1f));
        addView(cta());
    }

    private View topBar() {
        LinearLayout bar = Ui.row(getContext());
        bar.setLayoutParams(new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, Ui.dp(getContext(), 44)));

        View mark = new View(getContext());
        mark.setBackground(Ui.round(Ui.BRAND, Ui.dp(getContext(), 8), 0, 0));
        bar.addView(mark, new LinearLayout.LayoutParams(Ui.dp(getContext(), 26),
                Ui.dp(getContext(), 26)));

        TextView title = Ui.text(getContext(), "小课桌", 15.5f, Ui.INK, true);
        LinearLayout.LayoutParams tlp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.WRAP_CONTENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        tlp.leftMargin = Ui.dp(getContext(), 10);
        bar.addView(title, tlp);

        Curriculum.Subject s = a.subject();
        Curriculum.Grade g = a.grade();
        String who = a.prefs.childName() + (g == null ? "" : " · " + g.name)
                + (s == null ? "" : " · " + s.name);
        TextView sub = Ui.text(getContext(), who, 11.5f, Ui.INK3, false);
        LinearLayout.LayoutParams wlp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.WRAP_CONTENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        wlp.leftMargin = Ui.dp(getContext(), 10);
        bar.addView(sub, wlp);

        bar.addView(new View(getContext()), new LinearLayout.LayoutParams(0, 1, 1f));

        TextView map = Ui.text(getContext(), "学习地图", 12.5f, Ui.INK2, true);
        map.setGravity(Gravity.CENTER);
        int mx = Ui.dp(getContext(), 13), my = Ui.dp(getContext(), 7);
        map.setPadding(mx, my, mx, my);
        map.setBackground(Ui.round(0xFFFFFFFF, Ui.dp(getContext(), 99),
                Math.max(1, Ui.dp(getContext(), 0.5f)), Ui.LINE));
        map.setOnClickListener(new OnClickListener() {
            @Override public void onClick(View v) { a.showSubject(); }
        });
        LinearLayout.LayoutParams mlp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.WRAP_CONTENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        mlp.rightMargin = Ui.dp(getContext(), 10);
        bar.addView(map, mlp);

        if (a.prefs.netClassOn()
                && com.k6.desk.kiosk.Kiosk.isInstalled(getContext(), a.prefs.netClassPkg())) {
            boolean on = a.netClassActive();
            TextView net = Ui.text(getContext(), on ? "网课中 " + a.netClassRemainMin() + "m" : "上网课",
                    12.5f, on ? Ui.JADE : Ui.INK2, true);
            net.setGravity(Gravity.CENTER);
            int nx = Ui.dp(getContext(), 13), ny = Ui.dp(getContext(), 7);
            net.setPadding(nx, ny, nx, ny);
            net.setBackground(Ui.round(on ? Ui.JADE_SOFT : 0xFFFFFFFF, Ui.dp(getContext(), 99),
                    Math.max(1, Ui.dp(getContext(), 0.5f)), on ? 0xFFB7E3D2 : Ui.LINE));
            net.setOnClickListener(new OnClickListener() {
                @Override public void onClick(View v) { a.startNetClass(); }
            });
            LinearLayout.LayoutParams nlp = new LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.WRAP_CONTENT, LinearLayout.LayoutParams.WRAP_CONTENT);
            nlp.rightMargin = Ui.dp(getContext(), 10);
            bar.addView(net, nlp);
        }

        TextView pill = Ui.text(getContext(), "剩余 00:00", 13.5f, Ui.INK, true);
        pill.setGravity(Gravity.CENTER);
        int px = Ui.dp(getContext(), 14), py = Ui.dp(getContext(), 7);
        pill.setPadding(px, py, px, py);
        pill.setBackground(Ui.round(0xFFFFFFFF, Ui.dp(getContext(), 99),
                Math.max(1, Ui.dp(getContext(), 0.5f)), Ui.LINE));
        pill.setOnLongClickListener(new OnLongClickListener() {
            @Override public boolean onLongClick(View v) {
                a.askPin(new Runnable() {
                    @Override public void run() { a.showParent(); }
                });
                return true;
            }
        });
        bar.addView(pill);
        a.bindPill(pill);
        return bar;
    }

    private View body() {
        LinearLayout row = Ui.row(getContext());
        row.setPadding(0, Ui.dp(getContext(), 14), 0, 0);

        row.addView(leftCol(), new LinearLayout.LayoutParams(Ui.dp(getContext(), 300),
                LinearLayout.LayoutParams.MATCH_PARENT));

        View gap = new View(getContext());
        row.addView(gap, new LinearLayout.LayoutParams(Ui.dp(getContext(), 20), 1));

        LinearLayout right = Ui.col(getContext());
        row.addView(right, new LinearLayout.LayoutParams(0,
                LinearLayout.LayoutParams.MATCH_PARENT, 1f));

        Curriculum.Unit u = a.currentUnit();
        Curriculum.Subject s = a.subject();
        boolean lessonDone = u != null && a.prog.lessonDone(u.id);

        right.addView(taskCard("\u25B6", Ui.BRAND_SOFT, Ui.BRAND,
                "单元微课 · " + (u == null ? "" : u.name),
                lessonDone ? "已看完 · " + kpNames(u) : "约 3 分钟 · " + kpNames(u),
                lessonDone ? 1f : 0f, Ui.BRAND,
                lessonDone ? "已完成" : "去学习", lessonDone, new OnClickListener() {
                    @Override public void onClick(View v) {
                        Curriculum.Unit c = a.currentUnit();
                        if (c != null) a.studyUnit(c);
                    }
                }), fixedTaskLp(0));

        int done = u == null ? 0 : a.prog.unitDone(u);
        int total = u == null ? 0 : a.prog.unitTotal(u);
        int acc = u == null ? 0 : a.prog.unitAcc(u);
        right.addView(taskCard("\u270E", Ui.ORANGE_SOFT, Ui.ORANGE,
                "单元练习 · " + total + " 题",
                "已做 " + done + " 题" + (done > 0 ? "，正确率 " + acc + "%" : "")
                        + (u == null ? "" : " · 初通 " + firstCount(u) + "/" + u.kp.length),
                total == 0 ? 0 : (float) done / total, Ui.ORANGE,
                done >= total ? "已完成" : "继续", done >= total,
                new OnClickListener() {
                    @Override public void onClick(View v) { a.startRound(MainActivity.ROUND_PRACTICE); }
                }), lpTask());

        int wrong = a.prefs.wrongCount();
        boolean wrongCleared = a.ledger.answered > 0 && wrong == 0;
        right.addView(taskCard("\u21BB", Ui.JADE_SOFT, Ui.JADE,
                "错题本",
                a.ledger.answered == 0 ? "做完练习后自动收集错题"
                        : (wrong == 0 ? "今天没有错题，保持住" : "有 " + wrong + " 道错题待复盘"),
                a.ledger.answered == 0 ? 0f : (wrongCleared ? 1f : 0.3f), Ui.JADE,
                wrongCleared ? "已清空" : (a.ledger.answered == 0 ? "待开始" : "去复盘"),
                wrongCleared, new OnClickListener() {
                    @Override public void onClick(View v) { a.showWrongBook(); }
                }), lpTask());

        right.addView(new View(getContext()), new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, 0, 1f));

        return row;
    }

    private String kpNames(Curriculum.Unit u) {
        if (u == null || u.kp.length == 0) return "知识点微课";
        StringBuilder sb = new StringBuilder();
        for (String kp : u.kp) {
            if (sb.length() > 0) sb.append(" · ");
            sb.append(kp.substring(kp.lastIndexOf('/') + 1));
            if (sb.length() > 26) break;
        }
        return sb.toString();
    }

    private int firstCount(Curriculum.Unit u) {
        int n = 0;
        for (String kp : u.kp) if (a.prog.state(kp) >= 1) n++;
        return n;
    }

    private LinearLayout.LayoutParams fixedTaskLp(int topDp) {
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, Ui.minH(getContext(), 100));
        lp.topMargin = Ui.dp(getContext(), topDp);
        return lp;
    }

    private LinearLayout.LayoutParams lpTask() {
        return fixedTaskLp(10);
    }

    private View leftCol() {
        LinearLayout col = Ui.col(getContext());

        LinearLayout ringCard = Ui.card(getContext(), 16);
        ringCard.setGravity(Gravity.CENTER);
        col.addView(ringCard, new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, 0, 1f));

        int done = (a.ledger.lessonDone ? 1 : 0)
                + (a.ledger.answered >= a.prefs.targetQ() ? 1 : 0)
                + ((a.ledger.answered - a.ledger.correct) <= 0 && a.ledger.answered > 0 ? 1 : 0);

        FrameLayout ringWrap = new FrameLayout(getContext());
        LinearLayout.LayoutParams rlp = new LinearLayout.LayoutParams(
                Ui.dp(getContext(), 140), Ui.dp(getContext(), 140));
        rlp.topMargin = Ui.dp(getContext(), 2);
        ringCard.addView(ringWrap, rlp);

        RingView ring = new RingView(getContext());
        ring.setProgress(done / 3f);
        ringWrap.addView(ring, new FrameLayout.LayoutParams(
                FrameLayout.LayoutParams.MATCH_PARENT, FrameLayout.LayoutParams.MATCH_PARENT));

        LinearLayout center = Ui.col(getContext());
        center.setGravity(Gravity.CENTER);
        TextView big = Ui.text(getContext(), String.valueOf(done), 28, Ui.INK, true);
        big.setGravity(Gravity.CENTER);
        TextView cap = Ui.text(getContext(), "今日任务", 10.5f, Ui.INK3, false);
        cap.setGravity(Gravity.CENTER);
        center.addView(big);
        center.addView(cap);
        ringWrap.addView(center, new FrameLayout.LayoutParams(
                FrameLayout.LayoutParams.MATCH_PARENT, FrameLayout.LayoutParams.MATCH_PARENT));

        TextView foot = Ui.text(getContext(),
                "已答 " + a.ledger.answered + " 题 · 正确率 " + a.ledger.accuracyPct() + "%",
                11, Ui.INK2, false);
        foot.setGravity(Gravity.CENTER);
        foot.setPadding(0, Ui.dp(getContext(), 4), 0, 0);
        ringCard.addView(foot);

        Curriculum.Subject s = a.subject();
        if (s != null) {
            int[] st = a.prog.subjectStats(s, a.cur);
            LinearLayout bar = Ui.row(getContext());
            bar.setPadding(0, Ui.dp(getContext(), 10), 0, 0);
            ringCard.addView(bar);
            BarView bv = new BarView(getContext());
            bv.setColors(Ui.tint(s.color), 0xFFEFF1F7);
            bv.setProgress(st[2] == 0 ? 0f : (float) st[0] / st[2]);
            LinearLayout.LayoutParams blp = new LinearLayout.LayoutParams(
                    Ui.dp(getContext(), 150), Ui.dp(getContext(), 6));
            bar.addView(bv, blp);
            TextView cnt = Ui.text(getContext(), "  已掌握 " + st[0] + "/" + st[2], 10, Ui.INK3, false);
            bar.addView(cnt);
        }

        LinearLayout tip = Ui.col(getContext());
        tip.setBackground(Ui.round(Ui.BRAND_SOFT, Ui.dp(getContext(), 16), 0, 0));
        tip.setPadding(Ui.dp(getContext(), 16), Ui.dp(getContext(), 12),
                Ui.dp(getContext(), 16), Ui.dp(getContext(), 12));
        LinearLayout.LayoutParams tlp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        tlp.topMargin = Ui.dp(getContext(), 12);
        col.addView(tip, tlp);
        TextView t1 = Ui.text(getContext(), "完成三项任务解锁 " + a.prefs.freeLabel()
                + " 免答题时间。", 11, 0xFF2E4191, false);
        TextView t2 = Ui.text(getContext(), "单元要先做到「初通」，复核达标才算掌握。",
                11, 0xFF2E4191, false);
        t2.setPadding(0, Ui.dp(getContext(), 3), 0, 0);
        tip.addView(t1);
        tip.addView(t2);

        return col;
    }

    private View taskCard(String glyph, int iconBg, int iconFg, String title, String sub,
                          float progress, int barColor, String chipText, boolean done,
                          OnClickListener click) {
        LinearLayout card = Ui.card(getContext(), 16);
        card.setOrientation(HORIZONTAL);
        card.setGravity(Gravity.CENTER_VERTICAL);
        card.setOnClickListener(click);

        card.addView(Ui.squareIcon(getContext(), glyph, iconBg, iconFg, 42));

        LinearLayout mid = Ui.col(getContext());
        LinearLayout.LayoutParams mlp = new LinearLayout.LayoutParams(0,
                LinearLayout.LayoutParams.WRAP_CONTENT, 1f);
        mlp.leftMargin = Ui.dp(getContext(), 14);
        card.addView(mid, mlp);

        mid.addView(Ui.text(getContext(), title, 14.5f, Ui.INK, true));
        TextView s = Ui.text(getContext(), sub, 11, Ui.INK3, false);
        s.setPadding(0, Ui.dp(getContext(), 3), 0, 0);
        mid.addView(s);

        BarView bar = new BarView(getContext());
        bar.setColors(barColor, 0xFFEFF1F7);
        bar.setProgress(progress);
        LinearLayout.LayoutParams blp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, Ui.dp(getContext(), 6));
        blp.topMargin = Ui.dp(getContext(), 9);
        mid.addView(bar, blp);

        TextView chip = done
                ? Ui.chip(getContext(), "✓ " + chipText, Ui.JADE_SOFT, 0xFF0B7A58, 10.5f)
                : Ui.chip(getContext(), chipText, 0xFFF1F3F9, Ui.INK2, 10.5f);
        LinearLayout.LayoutParams clp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.WRAP_CONTENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        clp.leftMargin = Ui.dp(getContext(), 12);
        card.addView(chip, clp);

        return card;
    }

    private View cta() {
        Curriculum.Unit u = a.currentUnit();
        boolean lessonDone = u != null && a.prog.lessonDone(u.id);
        String label;
        if (!lessonDone) label = "先看这个单元的微课 →";
        else if (a.canExam()) label = "做学科综合测试 →";
        else label = "继续练习 →";

        TextView btn = Ui.primaryButton(getContext(), label);
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, Ui.dp(getContext(), 54));
        lp.topMargin = Ui.dp(getContext(), 12);
        btn.setLayoutParams(lp);
        btn.setOnClickListener(new OnClickListener() {
            @Override public void onClick(View v) {
                Curriculum.Unit c = a.currentUnit();
                if (c == null) { a.showSubject(); return; }
                if (!a.prog.lessonDone(c.id)) { a.studyUnit(c); return; }
                if (a.canExam()) { a.startExam(); return; }
                a.startRound(MainActivity.ROUND_PRACTICE);
            }
        });
        return btn;
    }
}
