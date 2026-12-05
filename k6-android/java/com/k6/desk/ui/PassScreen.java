package com.k6.desk.ui;

import android.view.Gravity;
import android.view.View;
import android.widget.LinearLayout;
import android.widget.TextView;

import com.k6.desk.MainActivity;
import com.k6.desk.core.Curriculum;

/** 学科通关：解锁换学科 / 换年级（含跳级） */
public class PassScreen extends LinearLayout {

    private final MainActivity a;

    public PassScreen(MainActivity act) {
        super(act);
        a = act;
        setOrientation(VERTICAL);
        setBackgroundColor(0xFFF3F6FF);
        setPadding(Ui.dp(act, 40), Ui.dp(act, 26), Ui.dp(act, 40), Ui.dp(act, 26));

        Curriculum.Subject s = a.subject();
        Curriculum.Edition e = a.edition();

        addView(header(), new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, Ui.dp(act, 44)));

        LinearLayout head = Ui.row(act);
        LinearLayout.LayoutParams hlp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        hlp.topMargin = Ui.dp(act, 12);
        addView(head, hlp);

        TextView badge = Ui.text(act, "✓", 30, 0xFFFFFFFF, true);
        badge.setGravity(Gravity.CENTER);
        badge.setBackground(Ui.round(Ui.JADE, Ui.dp(act, 22), 0, 0));
        head.addView(badge, new LinearLayout.LayoutParams(Ui.dp(act, 64), Ui.dp(act, 64)));

        LinearLayout titles = Ui.col(act);
        LinearLayout.LayoutParams tlp = new LinearLayout.LayoutParams(0,
                LinearLayout.LayoutParams.WRAP_CONTENT, 1f);
        tlp.leftMargin = Ui.dp(act, 18);
        head.addView(titles, tlp);

        TextView h1 = Ui.text(act, "学科通关", 32, Ui.INK, true);
        titles.addView(h1);
        String who = s == null ? "" : (s.grade.name + " · " + s.name + " · "
                + (e == null ? "" : e.name));
        TextView h2 = Ui.text(act, who + " · 全部知识点已掌握并通过综合测试",
                13, Ui.INK2, false);
        h2.setPadding(0, Ui.dp(act, 5), 0, 0);
        titles.addView(h2);

        addView(stats(s), new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, Ui.dp(act, 128)));

        addView(nextCard(s), new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, 0, 1f));

        addView(footer(), new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, Ui.dp(act, 56)));
    }

    private View header() {
        LinearLayout bar = Ui.row(getContext());
        TextView t = Ui.text(getContext(), "小课桌 · 通关", 15, Ui.INK, true);
        bar.addView(t);
        bar.addView(new View(getContext()), new LinearLayout.LayoutParams(0, 1, 1f));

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

    private View stats(Curriculum.Subject s) {
        LinearLayout row = Ui.row(getContext());
        LinearLayout.LayoutParams rlp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, Ui.dp(getContext(), 128));
        rlp.topMargin = Ui.dp(getContext(), 18);
        row.setLayoutParams(rlp);

        int[] st = s == null ? new int[]{0, 0, 0} : a.prog.subjectStats(s, a.cur);
        int kps = a.cur.kpsOf(s).size();
        String[][] data = {
                {"掌握知识点", st[0] + " / " + st[2]},
                {"综合测试", "≥ " + com.k6.desk.core.Progress.EXAM_ACC + "%"},
                {"题库题量", a.bank.ofSubject(s == null ? "" : s.grade.id,
                        s == null ? "" : s.id).size() + " 题"}
        };
        for (int i = 0; i < data.length; i++) {
            LinearLayout card = Ui.card(getContext(), 18);
            card.addView(Ui.text(getContext(), data[i][0], 11.5f, Ui.INK3, false));
            TextView v = Ui.text(getContext(), data[i][1], 24, Ui.INK, true);
            v.setPadding(0, Ui.dp(getContext(), 4), 0, 0);
            card.addView(v);

            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(0,
                    LinearLayout.LayoutParams.MATCH_PARENT, 1f);
            if (i > 0) lp.leftMargin = Ui.dp(getContext(), 14);
            row.addView(card, lp);
        }
        return row;
    }

    private View nextCard(final Curriculum.Subject s) {
        LinearLayout card = Ui.col(getContext());
        card.setBackground(Ui.round(Ui.BRAND, Ui.dp(getContext(), 20), 0, 0));
        card.setPadding(Ui.dp(getContext(), 28), Ui.dp(getContext(), 22),
                Ui.dp(getContext(), 28), Ui.dp(getContext(), 22));
        LinearLayout.LayoutParams clp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.MATCH_PARENT);
        clp.topMargin = Ui.dp(getContext(), 16);
        card.setLayoutParams(clp);

        card.addView(Ui.text(getContext(), "NEXT STEP", 11.5f, 0xCCFFFFFF, true));
        TextView t = Ui.text(getContext(), "接下来学什么？", 26, 0xFFFFFFFF, true);
        t.setPadding(0, Ui.dp(getContext(), 4), 0, 0);
        card.addView(t);
        TextView d = Ui.text(getContext(),
                "你可以换一个学科，也可以换年级——年级可以跳级，不必按顺序。\n"
                        + "已掌握的知识点会一直保留，换教材版本也不会清零。",
                12, 0xCCFFFFFF, false);
        d.setLineSpacing(Ui.dp(getContext(), 5), 1f);
        d.setPadding(0, Ui.dp(getContext(), 8), 0, 0);
        card.addView(d);

        card.addView(new View(getContext()), new LinearLayout.LayoutParams(0, 1, 1f));

        LinearLayout btns = Ui.row(getContext());
        LinearLayout.LayoutParams blp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, Ui.dp(getContext(), 52));
        btns.setLayoutParams(blp);
        card.addView(btns);

        TextView b1 = Ui.text(getContext(), "换学科 →", 15, 0xFF3B3BE0, true);
        b1.setGravity(Gravity.CENTER);
        b1.setBackground(Ui.round(0xFFFFFFFF, Ui.dp(getContext(), 12), 0, 0));
        b1.setOnClickListener(new OnClickListener() {
            @Override public void onClick(View v) { a.pickSubject(); }
        });
        btns.addView(b1, new LinearLayout.LayoutParams(0,
                LinearLayout.LayoutParams.MATCH_PARENT, 1f));

        TextView b2 = Ui.text(getContext(), "换年级（可跳级）→", 15, 0xFFFFFFFF, true);
        b2.setGravity(Gravity.CENTER);
        b2.setBackground(Ui.round(0x33FFFFFF, Ui.dp(getContext(), 12),
                Math.max(1, Ui.dp(getContext(), 1)), 0x88FFFFFF));
        b2.setOnClickListener(new OnClickListener() {
            @Override public void onClick(View v) { a.pickGrade(); }
        });
        LinearLayout.LayoutParams l2 = new LinearLayout.LayoutParams(0,
                LinearLayout.LayoutParams.MATCH_PARENT, 1f);
        l2.leftMargin = Ui.dp(getContext(), 12);
        btns.addView(b2, l2);

        return card;
    }

    private View footer() {
        LinearLayout bar = Ui.row(getContext());
        LinearLayout.LayoutParams blp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, Ui.dp(getContext(), 56));
        blp.topMargin = Ui.dp(getContext(), 14);
        bar.setLayoutParams(blp);

        TextView ghost = Ui.ghostButton(getContext(), "回学习地图");
        ghost.setOnClickListener(new OnClickListener() {
            @Override public void onClick(View v) { a.showSubject(); }
        });
        bar.addView(ghost, new LinearLayout.LayoutParams(Ui.dp(getContext(), 150),
                LinearLayout.LayoutParams.MATCH_PARENT));

        bar.addView(new View(getContext()), new LinearLayout.LayoutParams(0, 1, 1f));

        TextView go = Ui.primaryButton(getContext(), "回今日任务 →");
        go.setOnClickListener(new OnClickListener() {
            @Override public void onClick(View v) { a.showHome(); }
        });
        bar.addView(go, new LinearLayout.LayoutParams(Ui.dp(getContext(), 220),
                LinearLayout.LayoutParams.MATCH_PARENT));
        return bar;
    }
}
