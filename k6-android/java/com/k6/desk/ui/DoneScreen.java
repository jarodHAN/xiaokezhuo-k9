package com.k6.desk.ui;

import android.view.Gravity;
import android.view.View;
import android.widget.LinearLayout;
import android.widget.TextView;

import com.k6.desk.MainActivity;
import com.k6.desk.kiosk.Kiosk;

/** 今日达标 / 自由时间 */
public class DoneScreen extends LinearLayout {

    public DoneScreen(final MainActivity a) {
        super(a);
        setOrientation(VERTICAL);
        setBackgroundColor(0xFFF3F6FF);
        setPadding(Ui.dp(a, 40), Ui.dp(a, 30), Ui.dp(a, 40), Ui.dp(a, 26));

        addView(topBar(a));

        LinearLayout head = Ui.row(a);
        LinearLayout.LayoutParams hlp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        hlp.topMargin = Ui.dp(a, 10);
        addView(head, hlp);

        TextView badge = Ui.text(a, "✓", 30, 0xFFFFFFFF, true);
        badge.setGravity(Gravity.CENTER);
        badge.setBackground(Ui.round(Ui.JADE, Ui.dp(a, 22), 0, 0));
        head.addView(badge, new LinearLayout.LayoutParams(Ui.dp(a, 64), Ui.dp(a, 64)));

        LinearLayout titles = Ui.col(a);
        LinearLayout.LayoutParams tlp = new LinearLayout.LayoutParams(0,
                LinearLayout.LayoutParams.WRAP_CONTENT, 1f);
        tlp.leftMargin = Ui.dp(a, 18);
        head.addView(titles, tlp);

        TextView h1 = Ui.text(a, "今日达标", 31, Ui.INK, true);
        titles.addView(h1);
        int used = a.ledger.consumedSec;
        TextView h2 = Ui.text(a, "三项任务全部完成 · 学习用时 " + (used / 60) + " 分 " + (used % 60)
                + " 秒 · 正确率 " + a.ledger.accuracyPct() + "%", 13, Ui.INK2, false);
        h2.setPadding(0, Ui.dp(a, 4), 0, 0);
        titles.addView(h2);

        addView(stats(a));

        addView(unlockCard(a), new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, Ui.dp(a, 196)));
        addView(new View(a), new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, 0, 1f));

        addView(footer(a));
    }

    private View topBar(MainActivity a) {
        LinearLayout bar = Ui.row(a);
        bar.setLayoutParams(new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, Ui.dp(a, 40)));

        TextView left = Ui.text(a, "小课桌", 15, Ui.INK, true);
        bar.addView(left);
        bar.addView(new View(a), new LinearLayout.LayoutParams(0, 1, 1f));

        TextView pill = Ui.text(a, "自由时间 00:00", 13.5f, 0xFF0B7A58, true);
        pill.setGravity(Gravity.CENTER);
        int px = Ui.dp(a, 14), py = Ui.dp(a, 7);
        pill.setPadding(px, py, px, py);
        pill.setBackground(Ui.round(Ui.JADE_SOFT, Ui.dp(a, 99),
                Math.max(1, Ui.dp(a, 0.5f)), 0xFFBEE8D8));
        pill.setOnLongClickListener(new OnLongClickListener() {
            @Override public boolean onLongClick(View v) {
                a.askPin(new Runnable() {
                    @Override public void run() { a.showParent(); }
                });
                return true;
            }
        });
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

    private View stats(MainActivity a) {
        LinearLayout row = Ui.row(a);
        LinearLayout.LayoutParams rlp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        rlp.topMargin = Ui.dp(a, 24);
        row.setLayoutParams(rlp);

        String[][] data = {
                {"完成题量", a.ledger.answered + " 题"},
                {"首次正确率", a.ledger.accuracyPct() + "%"},
                {"掌握知识点", Math.max(1, a.ledger.correct / 5) + " 个"}
        };
        for (int i = 0; i < data.length; i++) {
            LinearLayout card = Ui.card(a, 18);
            TextView k = Ui.text(a, data[i][0], 11.5f, Ui.INK3, false);
            TextView v = Ui.text(a, data[i][1], 26, Ui.INK, true);
            v.setPadding(0, Ui.dp(a, 4), 0, 0);
            card.addView(k);
            card.addView(v);

            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(0,
                    LinearLayout.LayoutParams.WRAP_CONTENT, 1f);
            if (i > 0) lp.leftMargin = Ui.dp(a, 14);
            row.addView(card, lp);
        }
        return row;
    }

    private View unlockCard(final MainActivity a) {
        LinearLayout card = Ui.col(a);
        card.setBackground(Ui.round(Ui.BRAND, Ui.dp(a, 20), 0, 0));
        card.setPadding(Ui.dp(a, 26), Ui.dp(a, 22), Ui.dp(a, 26), Ui.dp(a, 22));
        LinearLayout.LayoutParams clp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, Ui.dp(a, 196));
        clp.topMargin = Ui.dp(a, 18);
        card.setLayoutParams(clp);
        card.setGravity(Gravity.CENTER_VERTICAL);

        LinearLayout row = Ui.row(a);
        card.addView(row, new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, 0, 1f));

        LinearLayout left = Ui.col(a);
        row.addView(left, new LinearLayout.LayoutParams(0,
                LinearLayout.LayoutParams.WRAP_CONTENT, 1f));

        TextView k = Ui.text(a, "FREE TIME UNLOCKED", 11.5f, 0xCCFFFFFF, true);
        left.addView(k);

        TextView v = Ui.text(a, com.k6.desk.core.TimeLedger.fmtFree(a.ledger.remainFree()),
                34, 0xFFFFFFFF, true);
        v.setPadding(0, Ui.dp(a, 2), 0, 0);
        left.addView(v);

        TextView s = Ui.text(a, "免答题时间 · 用完后设备会再次锁定", 12, 0xCCFFFFFF, false);
        s.setPadding(0, Ui.dp(a, 4), 0, 0);
        left.addView(s);

        TextView btn = Ui.text(a, "开始使用 →", 15, 0xFF3B3BE0, true);
        btn.setGravity(Gravity.CENTER);
        btn.setBackground(Ui.round(0xFFFFFFFF, Ui.dp(a, 12), 0, 0));
        btn.setOnClickListener(new OnClickListener() {
            @Override public void onClick(View vx) {
                // 先退出锁定，再把默认桌面还给系统并拉起原桌面，
                // 这样点「开始使用」看到的是平板原来的桌面图标，而不是空白页
                Kiosk.unlock(a);
                Kiosk.backToDesktop(a);
                a.toast("自由时间已开始，已回到平板桌面");
            }
        });
        LinearLayout.LayoutParams blp = new LinearLayout.LayoutParams(
                Ui.dp(a, 168), Ui.dp(a, 48));
        row.addView(btn, blp);

        return card;
    }

    private View footer(final MainActivity a) {
        LinearLayout row = Ui.row(a);
        LinearLayout.LayoutParams rlp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, Ui.dp(a, 62));
        rlp.topMargin = Ui.dp(a, 16);
        row.setLayoutParams(rlp);

        View card = smallCard(a, "明天推荐", "比的应用题（基于今天错题）");
        row.addView(card, new LinearLayout.LayoutParams(0,
                LinearLayout.LayoutParams.MATCH_PARENT, 1f));

        View card2 = smallCard(a, "明天额度", (a.prefs.quotaMin() + 5) + " 分钟（连续达标奖励）");
        LinearLayout.LayoutParams l2 = new LinearLayout.LayoutParams(0,
                LinearLayout.LayoutParams.MATCH_PARENT, 1f);
        l2.leftMargin = Ui.dp(a, 12);
        row.addView(card2, l2);

        return row;
    }

    private View smallCard(MainActivity a, String k, String v) {
        LinearLayout c = Ui.row(a);
        c.setBackground(Ui.round(0xFFFFFFFF, Ui.dp(a, 14),
                Math.max(1, Ui.dp(a, 0.5f)), Ui.LINE));
        c.setPadding(Ui.dp(a, 16), 0, Ui.dp(a, 16), 0);

        View dot = new View(a);
        dot.setBackground(Ui.round(Ui.ORANGE, Ui.dp(a, 99), 0, 0));
        LinearLayout.LayoutParams dlp = new LinearLayout.LayoutParams(Ui.dp(a, 8), Ui.dp(a, 8));
        dlp.rightMargin = Ui.dp(a, 10);
        c.addView(dot, dlp);

        TextView t = Ui.text(a, k + "：", 12.5f, Ui.INK2, false);
        c.addView(t);
        c.addView(Ui.text(a, v, 12.5f, Ui.INK, true));
        return c;
    }
}
