package com.k6.desk.ui;

import android.view.Gravity;
import android.view.View;
import android.widget.LinearLayout;
import android.widget.TextView;

import com.k6.desk.MainActivity;
import com.k6.desk.core.Curriculum;
import com.k6.desk.core.Progress;

/** 一轮答题结束后的结果页：练习 / 复核 / 综合测试共用 */
public class ResultScreen extends LinearLayout {

    private final MainActivity a;

    public ResultScreen(MainActivity act) {
        super(act);
        a = act;
        setOrientation(VERTICAL);
        setBackgroundColor(Ui.BG);
        setPadding(Ui.dp(act, 40), Ui.dp(act, 22), Ui.dp(act, 40), Ui.dp(act, 22));

        Curriculum.Unit u = a.currentUnit();
        Curriculum.Subject s = a.subject();

        addView(header(u, s), new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, Ui.dp(act, 44)));

        LinearLayout body = Ui.row(act);
        LinearLayout.LayoutParams blp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, 0, 1f);
        blp.topMargin = Ui.dp(act, 14);
        addView(body, blp);

        body.addView(summary(u), new LinearLayout.LayoutParams(0,
                LinearLayout.LayoutParams.MATCH_PARENT, 1.15f));

        View gap = new View(act);
        body.addView(gap, new LinearLayout.LayoutParams(Ui.dp(act, 16), 1));

        body.addView(detail(u, s), new LinearLayout.LayoutParams(0,
                LinearLayout.LayoutParams.MATCH_PARENT, 1f));

        addView(actions(u), new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, Ui.dp(act, 54)));
    }

    private View header(Curriculum.Unit u, Curriculum.Subject s) {
        LinearLayout bar = Ui.row(getContext());
        TextView back = Ui.text(getContext(), "← 学习地图", 13, Ui.INK3, false);
        back.setOnClickListener(new OnClickListener() {
            @Override public void onClick(View v) { a.showSubject(); }
        });
        bar.addView(back);

        String title;
        if (a.roundMode == MainActivity.ROUND_REVIEW) title = "复核结果";
        else if (a.roundMode == MainActivity.ROUND_EXAM) title = "综合测试结果";
        else if (a.roundMode == MainActivity.ROUND_WRONG) title = "错题重练";
        else title = "单元练习结果";
        TextView t = Ui.text(getContext(), title, 18, Ui.INK, true);
        LinearLayout.LayoutParams tlp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.WRAP_CONTENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        tlp.leftMargin = Ui.dp(getContext(), 16);
        bar.addView(t, tlp);

        if (s != null) {
            bar.addView(new View(getContext()), new LinearLayout.LayoutParams(0, 1, 1f));
            bar.addView(Ui.chip(getContext(), s.grade.name + " · " + s.name + " · "
                    + (a.edition() == null ? "" : a.edition().name), Ui.FILL, Ui.INK2, 11));
        } else {
            bar.addView(new View(getContext()), new LinearLayout.LayoutParams(0, 1, 1f));
        }

        TextView pill = Ui.text(getContext(), "剩余 00:00", 13.5f, Ui.INK, true);
        pill.setGravity(Gravity.CENTER);
        int px = Ui.dp(getContext(), 14), py = Ui.dp(getContext(), 7);
        pill.setPadding(px, py, px, py);
        pill.setBackground(Ui.round(0xFFFFFFFF, Ui.dp(getContext(), 99),
                Math.max(1, Ui.dp(getContext(), 0.5f)), Ui.LINE));
        bar.addView(pill);
        a.bindPill(pill);
        return bar;
    }

    private View summary(Curriculum.Unit u) {
        LinearLayout card = Ui.card(getContext(), 24);

        boolean good = a.roundPct() >= 90;
        String head;
        int headColor;
        if (a.roundMode == MainActivity.ROUND_REVIEW) {
            head = a.roundPromoted > 0 ? "有 " + a.roundPromoted + " 个知识点转为已掌握"
                    : (a.roundPct() >= 90 ? "本轮全部正确，但没有待复核的知识点" : "复核未达标，继续加油");
            headColor = a.roundPromoted > 0 ? Ui.JADE : (a.roundPct() >= 90 ? Ui.JADE : Ui.ORANGE);
        } else if (a.roundMode == MainActivity.ROUND_EXAM) {
            head = a.roundPass ? "综合测试通过" : "综合测试未通过（需要 90%）";
            headColor = a.roundPass ? Ui.JADE : Ui.RED;
        } else {
            head = good ? "这一轮答得很稳" : "正确率还可以再高一点";
            headColor = good ? Ui.JADE : Ui.ORANGE;
        }

        TextView title = Ui.text(getContext(), head, 23, Ui.INK, true);
        title.setLineSpacing(Ui.dp(getContext(), 4), 1f);
        card.addView(title);

        if (u != null && a.roundMode != MainActivity.ROUND_EXAM) {
            TextView sub = Ui.text(getContext(), u.name, 12, Ui.INK3, false);
            sub.setPadding(0, Ui.dp(getContext(), 6), 0, 0);
            card.addView(sub);
        }

        LinearLayout stats = Ui.row(getContext());
        // 卡片本身是 wrap_content，这里必须给确定高度：0 高 + weight 在 wrap_content 父容器里会塌成 0
        LinearLayout.LayoutParams slp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, Ui.minH(getContext(), 86));
        slp.topMargin = Ui.dp(getContext(), 16);
        card.addView(stats, slp);

        stats.addView(statBox("本轮正确率", a.roundPct() + "%", headColor),
                new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.MATCH_PARENT, 1f));

        LinearLayout.LayoutParams l2 = new LinearLayout.LayoutParams(0,
                LinearLayout.LayoutParams.MATCH_PARENT, 1f);
        l2.leftMargin = Ui.dp(getContext(), 12);
        stats.addView(statBox("有效作答", a.roundA + " 题", Ui.INK), l2);

        LinearLayout.LayoutParams l3 = new LinearLayout.LayoutParams(0,
                LinearLayout.LayoutParams.MATCH_PARENT, 1f);
        l3.leftMargin = Ui.dp(getContext(), 12);
        stats.addView(statBox("快速作答", a.roundFast + " 题",
                a.roundFast > 0 ? Ui.ORANGE : Ui.INK3), l3);

        if (a.roundFast > 0) {
            TextView warn = Ui.text(getContext(),
                    "少于 3.5 秒的答案只记「做过」，不计入掌握度：掌握度要的是读懂，不是手快。",
                    11, 0xFF8A5A00, false);
            warn.setLineSpacing(Ui.dp(getContext(), 4), 1f);
            warn.setPadding(0, Ui.dp(getContext(), 10), 0, 0);
            card.addView(warn);
        }
        return card;
    }

    private View statBox(String k, String v, int color) {
        LinearLayout box = Ui.col(getContext());
        box.setBackground(Ui.round(Ui.FILL, Ui.dp(getContext(), 14), 0, 0));
        box.setPadding(Ui.dp(getContext(), 14), Ui.dp(getContext(), 12),
                Ui.dp(getContext(), 14), Ui.dp(getContext(), 12));
        box.addView(Ui.text(getContext(), k, 10.5f, Ui.INK3, false));
        TextView tv = Ui.text(getContext(), v, 21, color, true);
        tv.setPadding(0, Ui.dp(getContext(), 4), 0, 0);
        box.addView(tv);
        return box;
    }

    private View detail(Curriculum.Unit u, Curriculum.Subject s) {
        LinearLayout card = Ui.card(getContext(), 20);

        if (a.roundMode == MainActivity.ROUND_EXAM) {
            card.addView(Ui.text(getContext(), "学科掌握度", 12.5f, Ui.INK, true));
            if (s != null) {
                int[] st = a.prog.subjectStats(s, a.cur);
                card.addView(progress("知识点已掌握", st[0], st[2], Ui.JADE));
                card.addView(progress("知识点初通", st[1], st[2], Ui.BRAND));
            }
            TextView tip = Ui.text(getContext(), a.roundPass
                            ? "全部达标，学科已通关。"
                            : "综合测试要 90% 才通过，可以再测一次。",
                    11.5f, a.roundPass ? 0xFF0B7A58 : Ui.INK2, false);
            tip.setLineSpacing(Ui.dp(getContext(), 4), 1f);
            tip.setPadding(0, Ui.dp(getContext(), 12), 0, 0);
            card.addView(tip);
            return card;
        }

        if (u == null) return card;

        int st = a.prog.unitState(u);
        card.addView(Ui.text(getContext(), "本单元进度", 12.5f, Ui.INK, true));

        card.addView(progress("题目覆盖", a.prog.unitDone(u), a.prog.unitTotal(u), Ui.BRAND));
        int firstN = 0;
        for (String kp : u.kp) if (a.prog.state(kp) >= 1) firstN++;
        int masterN = 0;
        for (String kp : u.kp) if (a.prog.state(kp) == 2) masterN++;
        card.addView(progress("知识点初通", firstN, u.kp.length, Ui.ORANGE));
        card.addView(progress("知识点已掌握", masterN, u.kp.length, Ui.JADE));

        TextView stChip = Ui.chip(getContext(), stateText(st), stateBg(st), stateFg(st), 11);
        LinearLayout.LayoutParams clp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.WRAP_CONTENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        clp.topMargin = Ui.dp(getContext(), 12);
        card.addView(stChip, clp);

        String[] gaps = a.prog.gaps(u);
        if (st != Progress.UNIT_MASTER && gaps.length > 0) {
            for (String g : gaps) {
                TextView t = Ui.text(getContext(), "· " + g, 11, Ui.INK2, false);
                t.setPadding(0, Ui.dp(getContext(), 6), 0, 0);
                card.addView(t);
            }
        } else if (st == Progress.UNIT_FIRST) {
            TextView t = Ui.text(getContext(), "· 初通达成。下一轮复核正确率 ≥ 90%，知识点即转为已掌握。",
                    11, 0xFF2E4191, false);
            t.setLineSpacing(Ui.dp(getContext(), 4), 1f);
            t.setPadding(0, Ui.dp(getContext(), 6), 0, 0);
            card.addView(t);
        } else if (st == Progress.UNIT_MASTER) {
            TextView t = Ui.text(getContext(), "· 本单元全部知识点已掌握。", 11, 0xFF0B7A58, false);
            t.setPadding(0, Ui.dp(getContext(), 6), 0, 0);
            card.addView(t);
        }
        return card;
    }

    private View progress(String label, int done, int total, int color) {
        LinearLayout box = Ui.col(getContext());
        LinearLayout.LayoutParams blp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        blp.topMargin = Ui.dp(getContext(), 10);
        box.setLayoutParams(blp);

        LinearLayout head = Ui.row(getContext());
        head.addView(Ui.text(getContext(), label, 10.5f, Ui.INK3, false));
        head.addView(new View(getContext()), new LinearLayout.LayoutParams(0, 1, 1f));
        head.addView(Ui.text(getContext(), done + "/" + total, 10.5f, Ui.INK2, true));
        box.addView(head);

        BarView bar = new BarView(getContext());
        bar.setColors(color, 0xFFEFF1F7);
        bar.setProgress(total == 0 ? 0f : (float) done / total);
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, Ui.dp(getContext(), 6));
        lp.topMargin = Ui.dp(getContext(), 5);
        box.addView(bar, lp);
        return box;
    }

    private View actions(Curriculum.Unit u) {
        LinearLayout bar = Ui.row(getContext());
        LinearLayout.LayoutParams blp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, Ui.dp(getContext(), 54));
        blp.topMargin = Ui.dp(getContext(), 16);
        bar.setLayoutParams(blp);

        TextView ghost = Ui.ghostButton(getContext(), "学习地图");
        ghost.setOnClickListener(new OnClickListener() {
            @Override public void onClick(View v) { a.showSubject(); }
        });
        bar.addView(ghost, new LinearLayout.LayoutParams(Ui.dp(getContext(), 130),
                LinearLayout.LayoutParams.MATCH_PARENT));

        bar.addView(new View(getContext()), new LinearLayout.LayoutParams(0, 1, 1f));

        if (a.roundMode == MainActivity.ROUND_EXAM) {
            TextView retry = Ui.ghostButton(getContext(), "再测一次");
            LinearLayout.LayoutParams rlp = new LinearLayout.LayoutParams(
                    Ui.dp(getContext(), 150), LinearLayout.LayoutParams.MATCH_PARENT);
            rlp.rightMargin = Ui.dp(getContext(), 12);
            bar.addView(retry, rlp);
            retry.setOnClickListener(new OnClickListener() {
                @Override public void onClick(View v) { a.startExam(); }
            });

            TextView go = Ui.primaryButton(getContext(), a.roundPass ? "查看通关 →" : "回今日任务 →");
            go.setOnClickListener(new OnClickListener() {
                @Override public void onClick(View v) {
                    if (a.roundPass) a.showPass();
                    else a.showHome();
                }
            });
            bar.addView(go, new LinearLayout.LayoutParams(Ui.dp(getContext(), 240),
                    LinearLayout.LayoutParams.MATCH_PARENT));
            return bar;
        }

        int st = u == null ? Progress.UNIT_NEW : a.prog.unitState(u);
        TextView review = Ui.ghostButton(getContext(), "复核一轮");
        LinearLayout.LayoutParams vlp = new LinearLayout.LayoutParams(
                Ui.dp(getContext(), 140), LinearLayout.LayoutParams.MATCH_PARENT);
        vlp.rightMargin = Ui.dp(getContext(), 12);
        bar.addView(review, vlp);
        review.setOnClickListener(new OnClickListener() {
            @Override public void onClick(View v) {
                if (a.prog.unitState(a.currentUnit()) != Progress.UNIT_FIRST) {
                    a.toast("先把当前单元做到「初通」，才能复核");
                    return;
                }
                a.startReview(a.currentUnit());
            }
        });

        boolean completed = a.ledger.isCompleted(a.prefs);
        String label = completed ? "今日达标 · 去桌面 →"
                : (a.canExam() ? "综合测试 →" : "继续练习 →");
        TextView go = Ui.primaryButton(getContext(), label);
        go.setOnClickListener(new OnClickListener() {
            @Override public void onClick(View v) {
                if (a.ledger.isCompleted(a.prefs)) { a.showHome(); return; }
                if (a.canExam()) a.startExam();
                else a.startRound(MainActivity.ROUND_PRACTICE);
            }
        });
        bar.addView(go, new LinearLayout.LayoutParams(Ui.dp(getContext(), 240),
                LinearLayout.LayoutParams.MATCH_PARENT));
        return bar;
    }

    private String stateText(int st) {
        if (st == Progress.UNIT_MASTER) return "单元已掌握";
        if (st == Progress.UNIT_FIRST) return "单元初通 · 待复核";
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
}
