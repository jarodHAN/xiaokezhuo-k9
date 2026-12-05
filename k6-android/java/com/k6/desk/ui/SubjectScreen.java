package com.k6.desk.ui;

import android.view.Gravity;
import android.view.View;
import android.widget.FrameLayout;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;

import com.k6.desk.MainActivity;
import com.k6.desk.core.Curriculum;
import com.k6.desk.core.Progress;

/**
 * 学习地图：当前学科的全部单元与掌握状态，以及换学科 / 换年级 / 换版本的入口。
 * 换学科与换年级必须当前学科已通关（家长在设置里可强制切换）。
 */
public class SubjectScreen extends LinearLayout {

    private final MainActivity a;

    public SubjectScreen(MainActivity act) {
        super(act);
        a = act;
        setOrientation(VERTICAL);
        setBackgroundColor(Ui.BG);
        setPadding(Ui.dp(act, 26), Ui.dp(act, 16), Ui.dp(act, 26), Ui.dp(act, 16));

        Curriculum.Subject s = a.subject();
        if (s == null) {
            addView(Ui.text(act, "还没有选择学习计划", 16, Ui.INK, true));
            return;
        }

        addView(header(s), new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, Ui.dp(act, 44)));

        LinearLayout body = Ui.row(act);
        LinearLayout.LayoutParams blp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, 0, 1f);
        blp.topMargin = Ui.dp(act, 12);
        addView(body, blp);

        body.addView(left(s), new LinearLayout.LayoutParams(Ui.dp(act, 300),
                LinearLayout.LayoutParams.MATCH_PARENT));

        View gap = new View(act);
        body.addView(gap, new LinearLayout.LayoutParams(Ui.dp(act, 16), 1));

        body.addView(units(s), new LinearLayout.LayoutParams(0,
                LinearLayout.LayoutParams.MATCH_PARENT, 1f));
    }

    private View header(final Curriculum.Subject s) {
        LinearLayout bar = Ui.row(getContext());

        TextView back = Ui.text(getContext(), "← 今日任务", 13, Ui.INK3, false);
        back.setOnClickListener(new OnClickListener() {
            @Override public void onClick(View v) { a.showHome(); }
        });
        bar.addView(back);

        TextView title = Ui.text(getContext(), s.grade.name + " · " + s.name + " · 学习地图",
                18, Ui.INK, true);
        LinearLayout.LayoutParams tlp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.WRAP_CONTENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        tlp.leftMargin = Ui.dp(getContext(), 16);
        bar.addView(title, tlp);

        Curriculum.Edition e = a.edition();
        TextView ver = Ui.chip(getContext(), e == null ? "" : e.name,
                Ui.tint(s.color) == Ui.BRAND ? Ui.BRAND_SOFT : Ui.soft(s.color), Ui.deep(s.color), 11);
        LinearLayout.LayoutParams vlp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.WRAP_CONTENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        vlp.leftMargin = Ui.dp(getContext(), 10);
        bar.addView(ver, vlp);

        bar.addView(new View(getContext()), new LinearLayout.LayoutParams(0, 1, 1f));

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

    private View left(Curriculum.Subject s) {
        LinearLayout col = Ui.col(getContext());

        LinearLayout card = Ui.card(getContext(), 18);
        card.setGravity(Gravity.CENTER_HORIZONTAL);
        LinearLayout.LayoutParams clp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, 0, 1f);
        col.addView(card, clp);

        int[] st = a.prog.subjectStats(s, a.cur);
        FrameLayout ringWrap = new FrameLayout(getContext());
        LinearLayout.LayoutParams rlp = new LinearLayout.LayoutParams(
                Ui.dp(getContext(), 150), Ui.dp(getContext(), 150));
        rlp.topMargin = Ui.dp(getContext(), 2);
        card.addView(ringWrap, rlp);

        RingView ring = new RingView(getContext());
        ring.setColors(Ui.tint(s.color), 0xFFEFF1F7);
        ring.setProgress(st[2] == 0 ? 0f : (float) st[0] / st[2]);
        ringWrap.addView(ring, new FrameLayout.LayoutParams(
                FrameLayout.LayoutParams.MATCH_PARENT, FrameLayout.LayoutParams.MATCH_PARENT));

        LinearLayout center = Ui.col(getContext());
        center.setGravity(Gravity.CENTER);
        TextView big = Ui.text(getContext(), st[0] + "", 30, Ui.INK, true);
        big.setGravity(Gravity.CENTER);
        TextView cap = Ui.text(getContext(), "已掌握 / " + st[2], 10.5f, Ui.INK3, false);
        cap.setGravity(Gravity.CENTER);
        center.addView(big);
        center.addView(cap);
        ringWrap.addView(center, new FrameLayout.LayoutParams(
                FrameLayout.LayoutParams.MATCH_PARENT, FrameLayout.LayoutParams.MATCH_PARENT));

        TextView foot = Ui.text(getContext(),
                a.subjectPassed() ? "学科已通关，可换学科或年级" : "初通 " + st[1] + " 个 · 掌握 " + st[0] + " 个",
                11.5f, Ui.INK2, false);
        foot.setGravity(Gravity.CENTER);
        foot.setPadding(0, Ui.dp(getContext(), 8), 0, 0);
        card.addView(foot);

        // 综合测试
        boolean canExam = a.canExam();
        TextView exam = Ui.text(getContext(),
                canExam ? "综合测试 · 20 题" : "综合测试（掌握全部知识点后开启）",
                13, canExam ? 0xFFFFFFFF : Ui.INK3, true);
        exam.setGravity(Gravity.CENTER);
        exam.setBackground(canExam
                ? Ui.ripple(Ui.tint(s.color), Ui.dp(getContext(), 12), 0x55FFFFFF)
                : Ui.round(Ui.FILL, Ui.dp(getContext(), 12), 0, 0));
        exam.setOnClickListener(new OnClickListener() {
            @Override public void onClick(View v) {
                if (!a.canExam()) {
                    a.toast("先把本学科所有知识点掌握，再来综合测试");
                    return;
                }
                a.startExam();
            }
        });
        LinearLayout.LayoutParams elp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, Ui.dp(getContext(), 44));
        elp.topMargin = Ui.dp(getContext(), 12);
        card.addView(exam, elp);

        // 解锁说明
        LinearLayout tip = Ui.col(getContext());
        tip.setBackground(Ui.round(Ui.BRAND_SOFT, Ui.dp(getContext(), 14), 0, 0));
        tip.setPadding(Ui.dp(getContext(), 14), Ui.dp(getContext(), 10),
                Ui.dp(getContext(), 14), Ui.dp(getContext(), 10));
        LinearLayout.LayoutParams tlp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        tlp.topMargin = Ui.dp(getContext(), 12);
        col.addView(tip, tlp);
        tip.addView(Ui.text(getContext(), "通关标准", 11, 0xFF2E4191, true));
        String[] lines = {
                "① 单元内题目 100% 做过",
                "② 单科正确率 ≥ 80%",
                "③ 每知识点连对 ≥ 2 题",
                "④ 复核轮回正确率 ≥ 90%",
                "⑤ 学科综合测试 ≥ 90%"
        };
        for (String line : lines) {
            TextView t = Ui.text(getContext(), line, 10.5f, 0xFF2E4191, false);
            t.setPadding(0, Ui.dp(getContext(), 3), 0, 0);
            tip.addView(t);
        }

        LinearLayout btns = Ui.row(getContext());
        LinearLayout.LayoutParams blp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, Ui.dp(getContext(), 40));
        blp.topMargin = Ui.dp(getContext(), 12);
        col.addView(btns, blp);

        btns.addView(switchBtn("换学科", new Runnable() {
            @Override public void run() { a.pickSubject(); }
        }), new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.MATCH_PARENT, 1f));

        LinearLayout.LayoutParams bp2 = new LinearLayout.LayoutParams(0,
                LinearLayout.LayoutParams.MATCH_PARENT, 1f);
        bp2.leftMargin = Ui.dp(getContext(), 8);
        btns.addView(switchBtn("换年级", new Runnable() {
            @Override public void run() { a.pickGrade(); }
        }), bp2);

        LinearLayout.LayoutParams bp3 = new LinearLayout.LayoutParams(0,
                LinearLayout.LayoutParams.MATCH_PARENT, 1f);
        bp3.leftMargin = Ui.dp(getContext(), 8);
        btns.addView(switchBtn("换版本", new Runnable() {
            @Override public void run() { a.pickEdition(); }
        }), bp3);

        return col;
    }

    private View switchBtn(String label, final Runnable r) {
        boolean locked = !a.subjectPassed();
        TextView t = Ui.text(getContext(), label, 12,
                locked ? Ui.INK3 : Ui.INK2, false);
        t.setGravity(Gravity.CENTER);
        t.setBackground(Ui.round(0xFFFFFFFF, Ui.dp(getContext(), 11),
                Math.max(1, Ui.dp(getContext(), 0.5f)), Ui.LINE));
        t.setOnClickListener(new OnClickListener() {
            @Override public void onClick(View v) {
                if (!a.subjectPassed()) {
                    a.toast("先通关当前学科，才能切换学科或年级");
                    return;
                }
                r.run();
            }
        });
        return t;
    }

    private View units(final Curriculum.Subject s) {
        LinearLayout col = Ui.col(getContext());

        Curriculum.Edition e = a.edition();
        int master = 0, total = 0;
        if (e != null) {
            total = e.units.size();
            for (Curriculum.Unit u : e.units) if (a.prog.unitState(u) == Progress.UNIT_MASTER) master++;
        }
        LinearLayout head = Ui.row(getContext());
        head.setLayoutParams(new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, Ui.dp(getContext(), 34)));
        head.addView(Ui.text(getContext(), "单元列表", 13.5f, Ui.INK, true));
        head.addView(new View(getContext()), new LinearLayout.LayoutParams(0, 1, 1f));
        head.addView(Ui.chip(getContext(), "已掌握 " + master + "/" + total,
                master == total && total > 0 ? Ui.JADE_SOFT : Ui.FILL,
                master == total && total > 0 ? 0xFF0B7A58 : Ui.INK2, 10.5f));
        col.addView(head);

        ScrollView sv = new ScrollView(getContext());
        sv.setFillViewport(false);
        LinearLayout list = Ui.col(getContext());
        sv.addView(list, new ScrollView.LayoutParams(
                ScrollView.LayoutParams.MATCH_PARENT, ScrollView.LayoutParams.WRAP_CONTENT));
        col.addView(sv, new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, 0, 1f));

        if (e == null) return col;
        for (int i = 0; i < e.units.size(); i++) {
            list.addView(unitRow(e.units.get(i), i + 1), unitLp());
        }
        return col;
    }

    private LinearLayout.LayoutParams unitLp() {
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, Ui.minH(getContext(), 84));
        lp.topMargin = Ui.dp(getContext(), 8);
        return lp;
    }

    private View unitRow(final Curriculum.Unit u, int index) {
        int st = a.prog.unitState(u);
        int done = a.prog.unitDone(u);
        int total = a.prog.unitTotal(u);
        int acc = a.prog.unitAcc(u);
        boolean current = a.currentUnit() != null && a.currentUnit().id.equals(u.id);

        LinearLayout card = Ui.card(getContext(), 14);
        card.setOrientation(HORIZONTAL);
        card.setBackground(Ui.round(cardBg(st), Ui.dp(getContext(), 16),
                current ? Ui.dp(getContext(), 2) : Math.max(1, Ui.dp(getContext(), 0.5f)),
                current ? Ui.tint(u.subject.color) : Ui.LINE));

        TextView num = Ui.text(getContext(), String.valueOf(index), 13,
                st == Progress.UNIT_MASTER ? 0xFFFFFFFF : Ui.INK2, true);
        num.setGravity(Gravity.CENTER);
        num.setBackground(Ui.round(st == Progress.UNIT_MASTER ? Ui.JADE : Ui.FILL,
                Ui.dp(getContext(), 10), 0, 0));
        card.addView(num, new LinearLayout.LayoutParams(Ui.dp(getContext(), 34),
                Ui.dp(getContext(), 34)));

        LinearLayout mid = Ui.col(getContext());
        LinearLayout.LayoutParams mlp = new LinearLayout.LayoutParams(0,
                LinearLayout.LayoutParams.WRAP_CONTENT, 1f);
        mlp.leftMargin = Ui.dp(getContext(), 12);
        card.addView(mid, mlp);

        mid.addView(Ui.text(getContext(), u.name, 14, Ui.INK, true));

        String sub;
        if (st == Progress.UNIT_NEW) sub = total + " 道题 · " + u.kp.length + " 个知识点 · 还没开始";
        else if (st == Progress.UNIT_MASTER) sub = "全部知识点已掌握 · 正确率 " + acc + "%";
        else sub = "已做 " + done + "/" + total + " 题 · 正确率 " + acc + "%";
        TextView sd = Ui.text(getContext(), sub, 10.5f, Ui.INK3, false);
        sd.setPadding(0, Ui.dp(getContext(), 3), 0, 0);
        mid.addView(sd);

        TextView chip = Ui.chip(getContext(), stateText(st),
                stateBg(st), stateFg(st), 10);
        card.addView(chip);

        final TextView btn = Ui.text(getContext(), actionText(st), 12,
                st == Progress.UNIT_MASTER ? 0xFF0B7A58 : Ui.INK2, true);
        btn.setGravity(Gravity.CENTER);
        btn.setBackground(Ui.round(st == Progress.UNIT_MASTER ? Ui.JADE_SOFT : 0xFFFFFFFF,
                Ui.dp(getContext(), 11), Math.max(1, Ui.dp(getContext(), 0.5f)),
                st == Progress.UNIT_MASTER ? 0xFFB7E3D2 : Ui.LINE));
        LinearLayout.LayoutParams blp = new LinearLayout.LayoutParams(Ui.dp(getContext(), 96),
                Ui.dp(getContext(), 36));
        blp.leftMargin = Ui.dp(getContext(), 12);
        card.addView(btn, blp);

        btn.setOnClickListener(new OnClickListener() {
            @Override public void onClick(View v) {
                int st2 = a.prog.unitState(u);
                if (st2 == Progress.UNIT_MASTER) {
                    a.toast("这个单元已经掌握了，可以去做综合测试");
                    return;
                }
                if (st2 == Progress.UNIT_FIRST) {
                    a.startReview(u);
                    return;
                }
                a.studyUnit(u);
            }
        });
        return card;
    }

    private int cardBg(int st) {
        if (st == Progress.UNIT_MASTER) return Ui.JADE_SOFT;
        if (st == Progress.UNIT_FIRST) return Ui.BRAND_SOFT;
        return 0xFFFFFFFF;
    }

    private String stateText(int st) {
        if (st == Progress.UNIT_MASTER) return "已掌握";
        if (st == Progress.UNIT_FIRST) return "待复核";
        if (st == Progress.UNIT_DOING) return "学习中";
        return "未开始";
    }

    private int stateBg(int st) {
        if (st == Progress.UNIT_MASTER) return Ui.JADE_SOFT;
        if (st == Progress.UNIT_FIRST) return Ui.BRAND_SOFT;
        if (st == Progress.UNIT_DOING) return Ui.ORANGE_SOFT;
        return Ui.FILL;
    }

    private int stateFg(int st) {
        if (st == Progress.UNIT_MASTER) return 0xFF0B7A58;
        if (st == Progress.UNIT_FIRST) return 0xFF2E4191;
        if (st == Progress.UNIT_DOING) return 0xFF8A4A00;
        return Ui.INK2;
    }

    private String actionText(int st) {
        if (st == Progress.UNIT_MASTER) return "已掌握";
        if (st == Progress.UNIT_FIRST) return "复核";
        if (st == Progress.UNIT_DOING) return "继续";
        return "去学习";
    }
}
