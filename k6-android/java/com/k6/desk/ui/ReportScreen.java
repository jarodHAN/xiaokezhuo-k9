package com.k6.desk.ui;

import android.view.Gravity;
import android.view.View;
import android.widget.LinearLayout;
import android.widget.TextView;

import com.k6.desk.MainActivity;
import com.k6.desk.core.Bank;

import org.json.JSONArray;
import org.json.JSONObject;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/** 学习报告：今日概览 + 近 7 天趋势 + 薄弱知识点 */
public class ReportScreen extends LinearLayout {

    private final MainActivity a;

    public ReportScreen(MainActivity act) {
        super(act);
        a = act;
        setOrientation(VERTICAL);
        setBackgroundColor(Ui.BG);
        setPadding(Ui.dp(act, 40), Ui.dp(act, 26), Ui.dp(act, 40), Ui.dp(act, 26));

        addView(header());
        addView(todayCard(), lp(14));
        addView(trendCard(), lp(14));
        addView(weakCard(), lp(14));
        addView(note(), lp(12));
    }

    private LinearLayout.LayoutParams lp(int top) {
        LinearLayout.LayoutParams p = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        p.topMargin = Ui.dp(getContext(), top);
        return p;
    }

    private View header() {
        LinearLayout bar = Ui.row(getContext());
        bar.setLayoutParams(new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, Ui.dp(getContext(), 44)));

        TextView back = Ui.text(getContext(), "← 返回", 13, Ui.INK3, false);
        back.setOnClickListener(new OnClickListener() {
            @Override public void onClick(View v) { a.showHome(); }
        });
        bar.addView(back);

        TextView title = Ui.text(getContext(), "学习报告", 20, Ui.INK, true);
        LinearLayout.LayoutParams tlp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.WRAP_CONTENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        tlp.leftMargin = Ui.dp(getContext(), 18);
        bar.addView(title, tlp);

        bar.addView(new View(getContext()), new LinearLayout.LayoutParams(0, 1, 1f));

        bar.addView(Ui.chip(getContext(), "数据仅存本机", 0xFFF1F3F9, Ui.INK3, 10.5f));
        return bar;
    }

    private View todayCard() {
        LinearLayout card = Ui.card(getContext(), 20);
        card.setOrientation(VERTICAL);

        card.addView(Ui.text(getContext(), "今天", 11.5f, Ui.INK3, false));

        LinearLayout row = Ui.row(getContext());
        LinearLayout.LayoutParams rlp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        rlp.topMargin = Ui.dp(getContext(), 8);
        card.addView(row, rlp);

        int minutes = a.ledger.consumedSec / 60;
        boolean done = a.ledger.isCompleted(a.prefs);
        String[][] cells = {
                {"学习时长", minutes + " 分"},
                {"完成题量", a.ledger.answered + " 题"},
                {"正确率", a.ledger.accuracyPct() + "%"},
                {"状态", done ? "已达标" : (a.ledger.tampered ? "待校验" : "进行中")}
        };
        for (int i = 0; i < cells.length; i++) {
            LinearLayout cell = Ui.col(getContext());
            cell.addView(Ui.text(getContext(), cells[i][0], 10.5f, Ui.INK3, false));
            TextView v = Ui.text(getContext(), cells[i][1], 21, i == 3 && done ? 0xFF0B7A58 : Ui.INK, true);
            v.setPadding(0, Ui.dp(getContext(), 3), 0, 0);
            cell.addView(v);

            LinearLayout.LayoutParams clp = new LinearLayout.LayoutParams(0,
                    LinearLayout.LayoutParams.WRAP_CONTENT, 1f);
            if (i > 0) clp.leftMargin = Ui.dp(getContext(), 10);
            row.addView(cell, clp);
        }
        return card;
    }

    private View trendCard() {
        LinearLayout card = Ui.card(getContext(), 20);
        card.setOrientation(VERTICAL);
        card.addView(Ui.text(getContext(), "近 7 天学习时长", 11.5f, Ui.INK3, false));

        List<String[]> days = lastDays(7);
        int max = 15;
        for (String[] d : days) max = Math.max(max, Integer.parseInt(d[1]));

        for (int i = 0; i < days.size(); i++) {
            String label = days.get(i)[0];
            int min = Integer.parseInt(days.get(i)[1]);
            boolean ok = "1".equals(days.get(i)[2]);

            LinearLayout row = Ui.row(getContext());
            row.setGravity(Gravity.CENTER_VERTICAL);
            LinearLayout.LayoutParams rlp = new LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.MATCH_PARENT, Ui.dp(getContext(), 30));
            if (i > 0) rlp.topMargin = Ui.dp(getContext(), 6);
            card.addView(row, rlp);

            TextView t = Ui.text(getContext(), label, 11, Ui.INK3, false);
            t.setGravity(Gravity.CENTER_VERTICAL);
            row.addView(t, new LinearLayout.LayoutParams(Ui.dp(getContext(), 54),
                    LinearLayout.LayoutParams.MATCH_PARENT));

            BarView bar = new BarView(getContext());
            bar.setColors(ok ? Ui.JADE : Ui.BRAND, 0xFFEFF1F7);
            bar.setProgress(min / (float) max);
            LinearLayout.LayoutParams blp = new LinearLayout.LayoutParams(0,
                    Ui.dp(getContext(), 8), 1f);
            blp.rightMargin = Ui.dp(getContext(), 12);
            row.addView(bar, blp);

            TextView v = Ui.text(getContext(), min == 0 ? "—" : min + " 分", 11.5f,
                    min == 0 ? Ui.INK3 : Ui.INK, min > 0);
            v.setGravity(Gravity.END | Gravity.CENTER_VERTICAL);
            row.addView(v, new LinearLayout.LayoutParams(Ui.dp(getContext(), 56),
                    LinearLayout.LayoutParams.MATCH_PARENT));
        }
        return card;
    }

    /** 返回 [标签, 分钟, 是否达标]，最后一天是今天 */
    private List<String[]> lastDays(int n) {
        List<String[]> out = new ArrayList<>();
        Map<String, String[]> byDay = new HashMap<>();
        JSONArray hist = a.prefs.history();
        for (int i = 0; i < hist.length(); i++) {
            JSONObject o = hist.optJSONObject(i);
            if (o == null) continue;
            byDay.put(o.optString("d"), new String[]{
                    String.valueOf(o.optInt("m")), String.valueOf(o.optInt("ok"))});
        }

        java.util.Calendar c = java.util.Calendar.getInstance();
        c.add(java.util.Calendar.DAY_OF_YEAR, -(n - 1));
        for (int i = 0; i < n; i++) {
            String key = String.format(java.util.Locale.US, "%04d%02d%02d",
                    c.get(java.util.Calendar.YEAR), c.get(java.util.Calendar.MONTH) + 1,
                    c.get(java.util.Calendar.DAY_OF_MONTH));
            String label = String.format(java.util.Locale.US, "%d/%d",
                    c.get(java.util.Calendar.MONTH) + 1, c.get(java.util.Calendar.DAY_OF_MONTH));
            String[] rec = byDay.get(key);
            String min = rec == null ? "0" : rec[0];
            String ok = rec == null ? "0" : rec[1];
            if (i == n - 1) {   // 今天以账本为准，避免历史未落盘
                min = String.valueOf(a.ledger.consumedSec / 60);
                ok = a.ledger.isCompleted(a.prefs) ? "1" : "0";
            }
            out.add(new String[]{label, min, ok});
            c.add(java.util.Calendar.DAY_OF_YEAR, 1);
        }
        return out;
    }

    private View weakCard() {
        LinearLayout card = Ui.card(getContext(), 20);
        card.setOrientation(VERTICAL);
        card.addView(Ui.text(getContext(), "需要关注的知识点", 11.5f, Ui.INK3, false));

        Map<String, Integer> counter = new HashMap<>();
        for (String id : a.prefs.wrongIds()) {
            Bank.Q q = a.bank.byId(id);
            if (q == null) continue;
            Integer v = counter.get(q.kp);
            counter.put(q.kp, v == null ? 1 : v + 1);
        }

        if (counter.isEmpty()) {
            TextView t = Ui.text(getContext(), "今天还没有错题，保持住。", 13, Ui.INK2, false);
            t.setPadding(0, Ui.dp(getContext(), 10), 0, Ui.dp(getContext(), 4));
            card.addView(t);
            return card;
        }

        List<Map.Entry<String, Integer>> list = new ArrayList<>(counter.entrySet());
        java.util.Collections.sort(list, new java.util.Comparator<Map.Entry<String, Integer>>() {
            @Override public int compare(Map.Entry<String, Integer> x, Map.Entry<String, Integer> y) {
                return y.getValue() - x.getValue();
            }
        });

        for (int i = 0; i < Math.min(3, list.size()); i++) {
            Map.Entry<String, Integer> e = list.get(i);
            LinearLayout row = Ui.row(getContext());
            row.setGravity(Gravity.CENTER_VERTICAL);
            LinearLayout.LayoutParams rlp = new LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
            rlp.topMargin = Ui.dp(getContext(), 10);
            card.addView(row, rlp);

            TextView t = Ui.text(getContext(), e.getKey(), 12, Ui.INK, false);
            row.addView(t, new LinearLayout.LayoutParams(0,
                    LinearLayout.LayoutParams.WRAP_CONTENT, 1f));

            row.addView(Ui.chip(getContext(), "错 " + e.getValue() + " 题",
                    Ui.RED_SOFT, 0xFFA6252A, 10.5f));
        }
        return card;
    }

    private View note() {
        TextView t = Ui.text(getContext(),
                "报告基于本机账本与错题记录生成，不联网、不上传。",
                10.5f, Ui.INK3, false);
        t.setGravity(Gravity.CENTER);
        return t;
    }
}
