package com.k6.desk.ui;

import android.view.Gravity;
import android.view.View;
import android.widget.LinearLayout;
import android.widget.TextView;

import com.k6.desk.MainActivity;
import com.k6.desk.core.Curriculum;
import com.k6.desk.core.Progress;

/**
 * 首次进入的学习计划：年级 → 学科 → 教材版本。
 * 年级不做前置限制，可以跳级；选定后才进入学习界面。
 */
public class OnboardScreen extends LinearLayout {

    private final MainActivity a;
    private String gid, sid, eid;

    public OnboardScreen(MainActivity act) {
        super(act);
        a = act;
        setOrientation(VERTICAL);
        setBackgroundColor(Ui.BG);
        setPadding(Ui.dp(act, 30), Ui.dp(act, 20), Ui.dp(act, 30), Ui.dp(act, 20));

        gid = firstGradeId();
        sid = firstSubjectId();
        eid = firstEditionId();
        build();
    }

    private String firstGradeId() {
        for (Curriculum.Grade g : a.cur.grades) if (g.id.equals(a.prefs.gradeId())) return g.id;
        return a.cur.grades.isEmpty() ? "" : a.cur.grades.get(0).id;
    }

    private String firstSubjectId() {
        Curriculum.Grade g = a.cur.grade(gid);
        if (g == null || g.subjects.isEmpty()) return "";
        for (Curriculum.Subject s : g.subjects) if (s.id.equals(a.prefs.subjectId())) return s.id;
        return g.subjects.get(0).id;
    }

    private String firstEditionId() {
        Curriculum.Subject s = a.cur.subject(gid, sid);
        if (s == null || s.editions.isEmpty()) return "";
        for (Curriculum.Edition e : s.editions) if (e.id.equals(a.prefs.editionId())) return e.id;
        return s.editions.get(0).id;
    }

    private void build() {
        removeAllViews();
        addView(header(), new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, Ui.dp(getContext(), 46)));

        LinearLayout body = Ui.row(getContext());
        LinearLayout.LayoutParams blp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, 0, 1f);
        blp.topMargin = Ui.dp(getContext(), 12);
        addView(body, blp);

        body.addView(grades(), new LinearLayout.LayoutParams(Ui.dp(getContext(), 300),
                LinearLayout.LayoutParams.MATCH_PARENT));

        View gap = new View(getContext());
        body.addView(gap, new LinearLayout.LayoutParams(Ui.dp(getContext(), 18), 1));

        LinearLayout right = Ui.col(getContext());
        body.addView(right, new LinearLayout.LayoutParams(0,
                LinearLayout.LayoutParams.MATCH_PARENT, 1f));

        right.addView(subjects(), new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, 0, 1f));

        LinearLayout.LayoutParams elp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        elp.topMargin = Ui.dp(getContext(), 12);
        right.addView(editions(), elp);

        addView(footer());
    }

    private View header() {
        LinearLayout bar = Ui.row(getContext());
        TextView title = Ui.text(getContext(), "先定一个学习计划", 21, Ui.INK, true);
        bar.addView(title);

        TextView sub = Ui.text(getContext(), "年级可以跳着学 · 选定后按顺序逐科掌握",
                12, Ui.INK3, false);
        LinearLayout.LayoutParams slp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.WRAP_CONTENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        slp.leftMargin = Ui.dp(getContext(), 14);
        bar.addView(sub, slp);

        bar.addView(new View(getContext()), new LinearLayout.LayoutParams(0, 1, 1f));

        if (a.prefs.onboarded() && a.currentUnit() != null) {
            TextView back = Ui.ghostButton(getContext(), "返回学习");
            back.setOnClickListener(new OnClickListener() {
                @Override public void onClick(View v) { a.showHome(); }
            });
            bar.addView(back, new LinearLayout.LayoutParams(Ui.dp(getContext(), 110),
                    Ui.dp(getContext(), 38)));
        }
        return bar;
    }

    private View grades() {
        LinearLayout col = Ui.col(getContext());
        col.addView(stepLabel("① 选年级"));

        if (a.cur.grades.isEmpty()) {
            TextView err = Ui.text(getContext(),
                    "课程数据未加载：" + a.cur.lastError + "\n题库 " + a.bank.size() + " 题 · " + a.bank.report,
                    12, Ui.RED, true);
            err.setPadding(0, Ui.dp(getContext(), 6), 0, Ui.dp(getContext(), 6));
            col.addView(err);
        }

        for (final Curriculum.Grade g : a.cur.grades) {
            LinearLayout card = Ui.card(getContext(), 16);
            card.setOrientation(HORIZONTAL);
            boolean on = g.id.equals(gid);
            card.setBackground(Ui.round(on ? Ui.BRAND_SOFT : 0xFFFFFFFF,
                    Ui.dp(getContext(), 16), on ? Ui.dp(getContext(), 2) : Math.max(1, Ui.dp(getContext(), 0.5f)),
                    on ? Ui.BRAND : Ui.LINE));
            card.setOnClickListener(new OnClickListener() {
                @Override public void onClick(View v) {
                    if (g.id.equals(gid)) return;
                    gid = g.id;
                    sid = firstSubjectId();
                    eid = firstEditionId();
                    build();
                }
            });

            TextView glyph = Ui.text(getContext(), g.name.substring(0, 1), 18,
                    on ? 0xFFFFFFFF : Ui.INK2, true);
            glyph.setGravity(Gravity.CENTER);
            glyph.setBackground(Ui.round(on ? Ui.BRAND : Ui.FILL, Ui.dp(getContext(), 12), 0, 0));
            card.addView(glyph, new LinearLayout.LayoutParams(Ui.dp(getContext(), 44),
                    Ui.dp(getContext(), 44)));

            LinearLayout mid = Ui.col(getContext());
            LinearLayout.LayoutParams mlp = new LinearLayout.LayoutParams(0,
                    LinearLayout.LayoutParams.WRAP_CONTENT, 1f);
            mlp.leftMargin = Ui.dp(getContext(), 12);
            card.addView(mid, mlp);
            mid.addView(Ui.text(getContext(), g.name, 15.5f, Ui.INK, true));
            TextView d = Ui.text(getContext(), g.stage + " · " + g.subjects.size() + " 个学科",
                    11, Ui.INK3, false);
            d.setPadding(0, Ui.dp(getContext(), 2), 0, 0);
            mid.addView(d);

            if (on) {
                TextView c = Ui.chip(getContext(), "已选", Ui.BRAND, 0xFFFFFFFF, 11);
                card.addView(c);
            }

            LinearLayout.LayoutParams clp = new LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.MATCH_PARENT, Ui.minH(getContext(), 76));
            clp.topMargin = Ui.dp(getContext(), 10);
            col.addView(card, clp);
        }

        LinearLayout tip = Ui.col(getContext());
        tip.setBackground(Ui.round(Ui.AMBER_SOFT, Ui.dp(getContext(), 14), 0, 0));
        tip.setPadding(Ui.dp(getContext(), 14), Ui.dp(getContext(), 12),
                Ui.dp(getContext(), 14), Ui.dp(getContext(), 12));
        LinearLayout.LayoutParams tlp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        tlp.topMargin = Ui.dp(getContext(), 14);
        col.addView(tip, tlp);
        TextView t1 = Ui.text(getContext(), "年级不设前置条件", 12, 0xFF8A5A00, true);
        tip.addView(t1);
        TextView t2 = Ui.text(getContext(), "可以直接选九年级，按自己的进度学。", 11.5f, 0xFF8A5A00, false);
        t2.setLineSpacing(Ui.dp(getContext(), 3), 1f);
        t2.setPadding(0, Ui.dp(getContext(), 3), 0, 0);
        tip.addView(t2);

        return col;
    }

    private View subjects() {
        LinearLayout col = Ui.col(getContext());
        col.addView(stepLabel("② 选学科"));

        Curriculum.Grade g = a.cur.grade(gid);
        if (g == null) return col;

        int perRow = 3;
        for (int r = 0; r * perRow < g.subjects.size(); r++) {
            LinearLayout row = Ui.row(getContext());
            LinearLayout.LayoutParams rlp = new LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.MATCH_PARENT, 0, 1f);
            if (r > 0) rlp.topMargin = Ui.dp(getContext(), 10);
            col.addView(row, rlp);

            for (int c = 0; c < perRow; c++) {
                int i = r * perRow + c;
                LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(0,
                        LinearLayout.LayoutParams.MATCH_PARENT, 1f);
                if (c > 0) lp.leftMargin = Ui.dp(getContext(), 10);
                if (i >= g.subjects.size()) {
                    row.addView(new View(getContext()), lp);
                    continue;
                }
                row.addView(subjectCell(g.subjects.get(i)), lp);
            }
        }
        return col;
    }

    private View subjectCell(final Curriculum.Subject s) {
        boolean on = s.id.equals(sid);
        LinearLayout card = Ui.col(getContext());
        card.setBackground(Ui.round(on ? Ui.BRAND_SOFT : 0xFFFFFFFF, Ui.dp(getContext(), 16),
                on ? Ui.dp(getContext(), 2) : Math.max(1, Ui.dp(getContext(), 0.5f)),
                on ? Ui.BRAND : Ui.LINE));
        card.setPadding(Ui.dp(getContext(), 14), Ui.dp(getContext(), 12),
                Ui.dp(getContext(), 14), Ui.dp(getContext(), 12));
        card.setGravity(Gravity.CENTER_VERTICAL);
        card.setOnClickListener(new OnClickListener() {
            @Override public void onClick(View v) {
                if (s.id.equals(sid)) return;
                sid = s.id;
                eid = firstEditionId();
                build();
            }
        });

        LinearLayout top = Ui.row(getContext());
        TextView glyph = Ui.text(getContext(), s.glyph, 13, 0xFFFFFFFF, true);
        glyph.setGravity(Gravity.CENTER);
        glyph.setBackground(Ui.round(Ui.tint(s.color), Ui.dp(getContext(), 9), 0, 0));
        top.addView(glyph, new LinearLayout.LayoutParams(Ui.dp(getContext(), 28),
                Ui.dp(getContext(), 28)));

        TextView name = Ui.text(getContext(), s.name, 14.5f, Ui.INK, true);
        LinearLayout.LayoutParams nlp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.WRAP_CONTENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        nlp.leftMargin = Ui.dp(getContext(), 8);
        top.addView(name, nlp);
        card.addView(top);

        int[] st = a.prog.subjectStats(s, a.cur);
        TextView meta = Ui.text(getContext(), st[2] + " 个知识点 · 已掌握 " + st[0],
                10.5f, Ui.INK3, false);
        meta.setPadding(0, Ui.dp(getContext(), 8), 0, 0);
        card.addView(meta);

        TextView ed = Ui.text(getContext(), s.editions.size() + " 个教材版本",
                10.5f, Ui.INK3, false);
        ed.setPadding(0, Ui.dp(getContext(), 2), 0, 0);
        card.addView(ed);

        if (on) {
            TextView c = Ui.chip(getContext(), "已选", Ui.BRAND, 0xFFFFFFFF, 10);
            LinearLayout.LayoutParams clp = new LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.WRAP_CONTENT, LinearLayout.LayoutParams.WRAP_CONTENT);
            clp.topMargin = Ui.dp(getContext(), 8);
            card.addView(c, clp);
        } else if (st[0] > 0) {
            TextView c = Ui.chip(getContext(), "学习中 " + st[0] + "/" + st[2],
                    Ui.ORANGE_SOFT, 0xFF8A4A00, 10);
            LinearLayout.LayoutParams clp = new LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.WRAP_CONTENT, LinearLayout.LayoutParams.WRAP_CONTENT);
            clp.topMargin = Ui.dp(getContext(), 8);
            card.addView(c, clp);
        }
        return card;
    }

    private View editions() {
        LinearLayout col = Ui.col(getContext());
        col.addView(stepLabel("③ 选教材版本"));

        Curriculum.Subject s = a.cur.subject(gid, sid);
        LinearLayout row = Ui.row(getContext());
        LinearLayout.LayoutParams rlp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, Ui.minH(getContext(), 44));
        row.setLayoutParams(rlp);
        col.addView(row);

        if (s != null) {
            for (int i = 0; i < s.editions.size(); i++) {
                final Curriculum.Edition e = s.editions.get(i);
                boolean on = e.id.equals(eid);
                TextView seg = Ui.text(getContext(), e.name, 12.5f,
                        on ? 0xFFFFFFFF : Ui.INK2, on);
                seg.setGravity(Gravity.CENTER);
                seg.setBackground(on
                        ? Ui.round(Ui.BRAND, Ui.dp(getContext(), 12), 0, 0)
                        : Ui.ripple(0xFFFFFFFF, Ui.dp(getContext(), 12), 0x223B5BFF));
                seg.setOnClickListener(new OnClickListener() {
                    @Override public void onClick(View v) {
                        if (e.id.equals(eid)) return;
                        eid = e.id;
                        build();
                    }
                });
                LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(0,
                        LinearLayout.LayoutParams.MATCH_PARENT, 1f);
                if (i > 0) lp.leftMargin = Ui.dp(getContext(), 8);
                row.addView(seg, lp);
            }
        }

        Curriculum.Edition curE = s == null ? null : s.edition(eid);
        TextView note = Ui.text(getContext(), curE == null ? "" : curE.note,
                11, Ui.INK3, false);
        note.setPadding(0, Ui.dp(getContext(), 8), 0, 0);
        col.addView(note);
        return col;
    }

    private View footer() {
        LinearLayout bar = Ui.row(getContext());
        LinearLayout.LayoutParams blp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, Ui.dp(getContext(), 56));
        blp.topMargin = Ui.dp(getContext(), 14);
        bar.setLayoutParams(blp);

        Curriculum.Subject s = a.cur.subject(gid, sid);
        Curriculum.Edition e = s == null ? null : s.edition(eid);
        String desc = s == null ? "" : (s.grade.name + " · " + s.name + " · "
                + (e == null ? "" : e.name) + " · 共 " + (e == null ? 0 : e.units.size()) + " 个单元");
        TextView d = Ui.text(getContext(), desc, 12, Ui.INK3, false);
        bar.addView(d);

        bar.addView(new View(getContext()), new LinearLayout.LayoutParams(0, 1, 1f));

        TextView go = Ui.primaryButton(getContext(), a.prefs.onboarded() ? "保存并进入" : "开始学习 →");
        go.setOnClickListener(new OnClickListener() {
            @Override public void onClick(View v) {
                if (gid.isEmpty() || sid.isEmpty() || eid.isEmpty()) {
                    a.toast("请选择年级、学科和版本");
                    return;
                }
                a.prefs.setPlan(gid, sid, eid);
                a.prefs.setOnboarded(true);
                a.prefs.setUnit("");
                a.toast("学习计划已保存");
                a.showHome();
            }
        });
        bar.addView(go, new LinearLayout.LayoutParams(Ui.dp(getContext(), 260),
                LinearLayout.LayoutParams.MATCH_PARENT));
        return bar;
    }

    private View stepLabel(String s) {
        TextView t = Ui.text(getContext(), s, 11.5f, Ui.INK3, true);
        t.setPadding(0, 0, 0, Ui.dp(getContext(), 8));
        return t;
    }
}
