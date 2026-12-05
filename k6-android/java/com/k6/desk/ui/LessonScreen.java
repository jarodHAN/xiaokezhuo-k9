package com.k6.desk.ui;

import android.view.Gravity;
import android.view.View;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;

import com.k6.desk.MainActivity;
import com.k6.desk.core.Curriculum;

/** 单元微课：按当前单元的课程内容逐页讲解，看完才进入练习 */
public class LessonScreen extends LinearLayout {

    private final MainActivity a;
    private final Curriculum.Unit unit;
    private final java.util.List<Curriculum.Page> pages;

    private int page = 0;

    private TextView step;
    private TextView title;
    private LinearLayout bodyWrap;
    private LinearLayout dots;
    private TextView prev;
    private TextView next;

    public LessonScreen(MainActivity act) {
        super(act);
        a = act;
        unit = act.currentUnit();
        pages = unit == null ? new java.util.ArrayList<Curriculum.Page>() : unit.pages;

        setOrientation(VERTICAL);
        setBackgroundColor(Ui.BG);
        setPadding(Ui.dp(act, 130), Ui.dp(act, 18), Ui.dp(act, 130), Ui.dp(act, 18));

        addView(header());

        LinearLayout card = Ui.card(act, 28);
        card.setOrientation(VERTICAL);
        LinearLayout.LayoutParams clp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, 0, 1f);
        clp.topMargin = Ui.dp(act, 12);
        addView(card, clp);

        LinearLayout top = Ui.row(act);
        step = Ui.text(act, "", 10.5f, 0xFF2E4191, true);
        step.setBackground(Ui.round(Ui.BRAND_SOFT, Ui.dp(act, 99), 0, 0));
        step.setPadding(Ui.dp(act, 10), Ui.dp(act, 4), Ui.dp(act, 10), Ui.dp(act, 4));
        top.addView(step);
        top.addView(new View(act), new LinearLayout.LayoutParams(0, 1, 1f));
        if (unit != null) {
            top.addView(Ui.chip(act, unit.subject.name + " · " + unit.name, Ui.FILL, Ui.INK2, 10));
        }
        card.addView(top);

        title = Ui.text(act, "", 22, Ui.INK, true);
        title.setPadding(0, Ui.dp(act, 12), 0, Ui.dp(act, 6));
        card.addView(title);

        if (unit != null && unit.kp.length > 0) {
            LinearLayout kps = Ui.row(act);
            for (String kp : unit.kp) {
                String name = kp.substring(kp.lastIndexOf('/') + 1);
                TextView c = Ui.chip(act, name, Ui.JADE_SOFT, 0xFF0B7A58, 9.5f);
                LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                        LinearLayout.LayoutParams.WRAP_CONTENT, LinearLayout.LayoutParams.WRAP_CONTENT);
                lp.rightMargin = Ui.dp(act, 6);
                kps.addView(c, lp);
            }
            card.addView(kps);
        }

        ScrollView sv = new ScrollView(act);
        bodyWrap = Ui.col(act);
        sv.addView(bodyWrap, new ScrollView.LayoutParams(
                ScrollView.LayoutParams.MATCH_PARENT, ScrollView.LayoutParams.WRAP_CONTENT));
        card.addView(sv, new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, 0, 1f));

        addView(bottomBar());
        renderPage();
    }

    private View header() {
        LinearLayout bar = Ui.row(getContext());
        bar.setLayoutParams(new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, Ui.dp(getContext(), 40)));

        TextView back = Ui.text(getContext(), "← 学习地图", 13, Ui.INK3, false);
        back.setOnClickListener(new OnClickListener() {
            @Override public void onClick(View v) { a.showSubject(); }
        });
        bar.addView(back);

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

    private View bottomBar() {
        LinearLayout bar = Ui.row(getContext());
        LinearLayout.LayoutParams blp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, Ui.dp(getContext(), 52));
        blp.topMargin = Ui.dp(getContext(), 12);
        bar.setLayoutParams(blp);

        dots = Ui.row(getContext());
        int n = Math.max(1, pages.size());
        for (int i = 0; i < n; i++) {
            View d = new View(getContext());
            LinearLayout.LayoutParams dlp = new LinearLayout.LayoutParams(
                    Ui.dp(getContext(), 22), Ui.dp(getContext(), 5));
            dlp.rightMargin = Ui.dp(getContext(), 6);
            dots.addView(d, dlp);
        }
        bar.addView(dots);

        bar.addView(new View(getContext()), new LinearLayout.LayoutParams(0, 1, 1f));

        TextView video = Ui.ghostButton(getContext(), "▶ 教学视频");
        bar.addView(video, new LinearLayout.LayoutParams(Ui.dp(getContext(), 140),
                LinearLayout.LayoutParams.MATCH_PARENT));
        video.setOnClickListener(new OnClickListener() {
            @Override public void onClick(View v) { a.showVideo(); }
        });

        prev = Ui.ghostButton(getContext(), "上一页");
        LinearLayout.LayoutParams plp = new LinearLayout.LayoutParams(Ui.dp(getContext(), 110),
                LinearLayout.LayoutParams.MATCH_PARENT);
        plp.leftMargin = Ui.dp(getContext(), 10);
        bar.addView(prev, plp);
        prev.setOnClickListener(new OnClickListener() {
            @Override public void onClick(View v) {
                if (page > 0) { page--; renderPage(); }
            }
        });

        next = Ui.primaryButton(getContext(), "下一页");
        LinearLayout.LayoutParams nlp = new LinearLayout.LayoutParams(
                Ui.dp(getContext(), 240), LinearLayout.LayoutParams.MATCH_PARENT);
        nlp.leftMargin = Ui.dp(getContext(), 12);
        bar.addView(next, nlp);
        next.setOnClickListener(new OnClickListener() {
            @Override public void onClick(View v) {
                if (page < pages.size() - 1) {
                    page++;
                    renderPage();
                } else {
                    a.onLessonDone();
                }
            }
        });
        return bar;
    }

    private void renderPage() {
        int n = Math.max(1, pages.size());
        step.setText("第 " + (page + 1) + " 页 · 共 " + n + " 页");

        bodyWrap.removeAllViews();
        if (pages.isEmpty()) {
            title.setText("这个单元还没有讲解页");
            TextView t = Ui.text(getContext(), "可以直接进入练习，做完题目再看解析。",
                    15, Ui.INK2, false);
            bodyWrap.addView(t);
        } else {
            Curriculum.Page p = pages.get(page);
            title.setText(p.title);
            for (String para : p.body) {
                TextView t = Ui.text(getContext(), para, 15, Ui.INK2, false);
                t.setLineSpacing(Ui.dp(getContext(), 6), 1f);
                LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                        LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
                lp.topMargin = Ui.dp(getContext(), 10);
                bodyWrap.addView(t, lp);
            }
        }

        for (int i = 0; i < dots.getChildCount(); i++) {
            dots.getChildAt(i).setBackground(Ui.round(
                    i == page ? Ui.BRAND : Ui.LINE, Ui.dp(getContext(), 3), 0, 0));
        }
        prev.setVisibility(page == 0 ? View.INVISIBLE : View.VISIBLE);
        next.setText(page >= pages.size() - 1 ? "我看懂了，去练习 →" : "下一页");
    }
}
