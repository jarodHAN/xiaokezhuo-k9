package com.k6.desk.ui;

import android.view.Gravity;
import android.view.View;
import android.widget.LinearLayout;
import android.widget.TextView;

import com.k6.desk.MainActivity;
import com.k6.desk.core.Bank;

import java.util.ArrayList;
import java.util.List;
import java.util.Set;

/** 错题本：当日错题列表 + 解析 + 一键重练 */
public class WrongBookScreen extends LinearLayout {

    private final MainActivity a;
    private final List<Bank.Q> wrong = new ArrayList<>();
    private final List<Bank.Q> practice = new ArrayList<>();
    private final List<String> origins = new ArrayList<>();

    public WrongBookScreen(MainActivity act) {
        super(act);
        a = act;

        Set<String> ids = act.prefs.wrongIds();
        for (Bank.Q q : act.today) {
            if (ids.contains(q.id)) wrong.add(q);
        }
        // 今日列表里没有的（跨天残留）也尽量还原
        for (String id : ids) {
            boolean has = false;
            for (Bank.Q q : wrong) if (q.id.equals(id)) { has = true; break; }
            if (!has) {
                Bank.Q q = act.bank.byId(id);
                if (q != null) wrong.add(q);
            }
        }

        // 重练优先出同知识点的另一道题；没有同知识点题时回退到原题
        for (Bank.Q q : wrong) {
            List<Bank.Q> v = act.bank.variantsOf(q, 1);
            practice.add(v.isEmpty() ? q : v.get(0));
            origins.add(q.id);
        }

        setOrientation(VERTICAL);
        setBackgroundColor(Ui.BG);
        setPadding(Ui.dp(act, 40), Ui.dp(act, 26), Ui.dp(act, 40), Ui.dp(act, 26));

        addView(header());
        if (wrong.isEmpty()) addView(emptyState());
        else {
            for (int i = 0; i < wrong.size(); i++) {
                addView(card(wrong.get(i), practice.get(i)));
            }
            addView(footer());
        }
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

        TextView title = Ui.text(getContext(), "错题本", 20, Ui.INK, true);
        LinearLayout.LayoutParams tlp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.WRAP_CONTENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        tlp.leftMargin = Ui.dp(getContext(), 18);
        bar.addView(title, tlp);

        bar.addView(new View(getContext()), new LinearLayout.LayoutParams(0, 1, 1f));

        TextView chip = Ui.chip(getContext(), wrong.size() + " 道待复盘",
                wrong.isEmpty() ? Ui.JADE_SOFT : Ui.ORANGE_SOFT,
                wrong.isEmpty() ? 0xFF0B7A58 : 0xFF9A4A16, 11);
        bar.addView(chip);
        return bar;
    }

    private View emptyState() {
        LinearLayout card = Ui.card(getContext(), 28);
        card.setGravity(Gravity.CENTER);
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, 0, 1f);
        lp.topMargin = Ui.dp(getContext(), 18);
        card.setLayoutParams(lp);

        TextView icon = Ui.text(getContext(), "✓", 26, 0xFF0B7A58, true);
        icon.setGravity(Gravity.CENTER);
        icon.setBackground(Ui.round(Ui.JADE_SOFT, Ui.dp(getContext(), 18), 0, 0));
        card.addView(icon, new LinearLayout.LayoutParams(Ui.dp(getContext(), 56), Ui.dp(getContext(), 56)));

        TextView t = Ui.text(getContext(), "今天还没有错题", 17, Ui.INK, true);
        t.setGravity(Gravity.CENTER);
        t.setPadding(0, Ui.dp(getContext(), 14), 0, 0);
        card.addView(t, new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT));

        TextView s = Ui.text(getContext(), "做完练习后，答错的题会自动收进这里。", 12.5f, Ui.INK3, false);
        s.setGravity(Gravity.CENTER);
        s.setPadding(0, Ui.dp(getContext(), 6), 0, 0);
        card.addView(s, new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT));

        TextView btn = Ui.primaryButton(getContext(), "去练习");
        LinearLayout.LayoutParams blp = new LinearLayout.LayoutParams(
                Ui.dp(getContext(), 220), Ui.dp(getContext(), 48));
        blp.topMargin = Ui.dp(getContext(), 18);
        card.addView(btn, blp);
        btn.setOnClickListener(new OnClickListener() {
            @Override public void onClick(View v) { a.showQuiz(); }
        });
        return card;
    }

    private View card(Bank.Q q, Bank.Q shown) {
        LinearLayout card = Ui.card(getContext(), 18);
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        lp.topMargin = Ui.dp(getContext(), 12);
        card.setLayoutParams(lp);

        LinearLayout tags = Ui.row(getContext());
        tags.addView(Ui.chip(getContext(), q.kp, Ui.BRAND_SOFT, 0xFF2E4191, 10.5f));
        if (shown != null && !shown.id.equals(q.id)) {
            LinearLayout.LayoutParams vlp = new LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.WRAP_CONTENT, LinearLayout.LayoutParams.WRAP_CONTENT);
            vlp.leftMargin = Ui.dp(getContext(), 8);
            tags.addView(Ui.chip(getContext(), "变式", Ui.ORANGE_SOFT, 0xFF9A4A16, 10.5f), vlp);
        }
        card.addView(tags);

        TextView stem = Ui.text(getContext(), q.stem, 15.5f, Ui.INK, false);
        stem.setLineSpacing(Ui.dp(getContext(), 4), 1f);
        stem.setPadding(0, Ui.dp(getContext(), 10), 0, 0);
        card.addView(stem);

        Bank.Q ref = q;
        String ans = "choice".equals(ref.type) && ref.options != null && ref.answer < ref.options.length
                ? ref.options[ref.answer] : ref.answerText;
        TextView answer = Ui.text(getContext(), "正确答案：" + ans, 13, 0xFF0B7A58, true);
        answer.setPadding(0, Ui.dp(getContext(), 8), 0, 0);
        card.addView(answer);

        if (shown != null && !shown.id.equals(q.id)) {
            TextView hint = Ui.text(getContext(), "重练时会换一道同知识点的变式题：" + shown.stem, 11.5f,
                    0xFF9A4A16, false);
            hint.setLineSpacing(Ui.dp(getContext(), 3), 1f);
            hint.setPadding(0, Ui.dp(getContext(), 8), 0, 0);
            card.addView(hint);
        }

        TextView ex = Ui.text(getContext(), ref.explain, 12, Ui.INK3, false);
        ex.setLineSpacing(Ui.dp(getContext(), 3), 1f);
        ex.setPadding(0, Ui.dp(getContext(), 5), 0, 0);
        card.addView(ex);

        return card;
    }

    private View footer() {
        TextView btn = Ui.primaryButton(getContext(), "变式重练 " + wrong.size() + " 题 →");
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, Ui.dp(getContext(), 54));
        lp.topMargin = Ui.dp(getContext(), 18);
        btn.setLayoutParams(lp);
        btn.setOnClickListener(new OnClickListener() {
            @Override public void onClick(View v) {
                a.showReview(new ArrayList<>(practice), new ArrayList<>(origins));
            }
        });
        return btn;
    }
}
