package com.k6.desk.ui;

import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.graphics.Typeface;
import android.text.InputType;
import android.view.Gravity;
import android.view.View;
import android.view.inputmethod.EditorInfo;
import android.widget.EditText;
import android.widget.FrameLayout;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;

import com.k6.desk.MainActivity;
import com.k6.desk.core.Bank;
import com.k6.desk.core.Progress;

import java.io.InputStream;
import java.util.ArrayList;
import java.util.List;

/** 答题页：单选 + 填空（数理用数字键盘，语文英语用文字输入） */
public class QuizScreen extends LinearLayout {

    private final MainActivity a;
    private final Bank.Q q;
    private final int total;
    private final int index;
    private final int round;
    private final long startAt = android.os.SystemClock.elapsedRealtime();

    private int selected = -1;
    private StringBuilder typed = new StringBuilder();
    private EditText textInput;
    private boolean submitted = false;
    private boolean correct = false;

    private final List<TextView> optionViews = new ArrayList<>();
    private TextView answerBox;
    private TextView feedback;
    private TextView submit;

    /**
     * 选项展示顺序。每次进入题目都重新打乱，
     * 所以同一道题重复出现时正确答案的位置也会变，避免孩子记住「选 B」。
     */
    private String[] shown = new String[0];
    private int shownAnswer = -1;

    public QuizScreen(MainActivity act) {
        this(act, act.quizList, act.roundMode);
    }

    public QuizScreen(MainActivity act, List<Bank.Q> list, int roundMode) {
        super(act);
        a = act;
        round = roundMode;
        total = list == null ? 0 : list.size();
        // 错题重练用的是 reviewIndex；其余轮次用 qIndex。
        // 之前重练一直读 qIndex，导致同一道错题反复出现。
        int pos = roundMode == MainActivity.ROUND_WRONG ? act.reviewIndex : act.qIndex;
        index = total == 0 ? 0 : Math.min(pos, total - 1);
        q = total == 0 ? null : list.get(index);

        setOrientation(VERTICAL);
        setBackgroundColor(Ui.BG);
        setPadding(Ui.dp(act, 26), Ui.dp(act, 14), Ui.dp(act, 26), Ui.dp(act, 16));

        if (q == null) {
            addView(Ui.text(act, "题目加载失败，请检查安装包", 16, Ui.INK, true));
            return;
        }
        prepareOptions();
        addView(topBar());
        addView(questionCard(), new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, 0, 1f));
        addView(bottomBar());
    }

    private boolean numericSubject() {
        return "math".equals(q.s) || "physics".equals(q.s) || "chemistry".equals(q.s);
    }

    /** 打乱选项顺序，并记录正确答案的新位置 */
    private void prepareOptions() {
        if (q == null || q.options == null || q.options.length == 0) return;
        int n = q.options.length;
        Integer[] order = new Integer[n];
        for (int i = 0; i < n; i++) order[i] = i;
        long seed = System.nanoTime() ^ ((long) (q.id == null ? 0 : q.id.hashCode()) * 2654435761L);
        java.util.Random rnd = new java.util.Random(seed);
        java.util.Collections.shuffle(java.util.Arrays.asList(order), rnd);

        shown = new String[n];
        shownAnswer = 0;
        for (int i = 0; i < n; i++) {
            shown[i] = q.options[order[i]];
            if (order[i] == q.answer) shownAnswer = i;
        }

        // 同一道题再次出现时，强制把正确选项换到别的位置，
        // 避免孩子记住「上次选 C」而不是真正会做。
        Integer prev = a.lastAnswerPos.get(q.id);
        if (prev != null && n > 1 && shownAnswer == prev) {
            int target = (shownAnswer + 1 + rnd.nextInt(n - 1)) % n;
            String tmp = shown[target];
            shown[target] = shown[shownAnswer];
            shown[shownAnswer] = tmp;
            shownAnswer = target;
        }
        a.lastAnswerPos.put(q.id, shownAnswer);
    }

    /** 正确答案文本（按当前展示顺序） */
    private String rightText() {
        if ("choice".equals(q.type) && shown.length > 0 && shownAnswer >= 0) {
            return shown[shownAnswer];
        }
        return q.answerText == null ? "" : q.answerText;
    }

    private String roundTitle() {
        if (round == MainActivity.ROUND_REVIEW) return "复核";
        if (round == MainActivity.ROUND_EXAM) return "综合测试";
        if (round == MainActivity.ROUND_WRONG) return "错题重练";
        return "练习";
    }

    private View topBar() {
        LinearLayout bar = Ui.row(getContext());
        bar.setLayoutParams(new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, Ui.dp(getContext(), 44)));

        bar.addView(Ui.chip(getContext(), roundTitle(),
                round == MainActivity.ROUND_EXAM ? Ui.ORANGE_SOFT : Ui.BRAND_SOFT,
                round == MainActivity.ROUND_EXAM ? 0xFF8A4A00 : 0xFF2E4191, 11));

        TextView idx = Ui.text(getContext(), "第 " + (index + 1) + " ", 14, Ui.INK, true);
        LinearLayout.LayoutParams ilp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.WRAP_CONTENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        ilp.leftMargin = Ui.dp(getContext(), 10);
        bar.addView(idx, ilp);
        bar.addView(Ui.text(getContext(), "/ " + total + " 题", 14, Ui.INK3, false));

        LinearLayout segs = Ui.row(getContext());
        LinearLayout.LayoutParams slp = new LinearLayout.LayoutParams(0,
                Ui.dp(getContext(), 5), 1f);
        slp.leftMargin = Ui.dp(getContext(), 16);
        slp.rightMargin = Ui.dp(getContext(), 16);
        bar.addView(segs, slp);
        int done = a.qIndex;
        for (int i = 0; i < total; i++) {
            View s = new View(getContext());
            Boolean ok = a.roundResults.get(a.quizList.get(i).id);
            int color;
            if (ok != null) {
                // 已作答：答对仍是蓝色，答错改成红色，一眼能看出哪几道错了
                color = ok ? Ui.BRAND : Ui.RED;
            } else if (i < done) {
                color = Ui.BRAND;
            } else if (i == done) {
                color = Ui.ORANGE;
            } else {
                color = 0xFFE9ECF4;
            }
            s.setBackground(Ui.round(color, Ui.dp(getContext(), 3), 0, 0));
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(0,
                    Ui.dp(getContext(), 5), 1f);
            lp.rightMargin = Ui.dp(getContext(), 3);
            segs.addView(s, lp);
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

    private View questionCard() {
        LinearLayout card = Ui.card(getContext(), 22);
        LinearLayout.LayoutParams clp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, 0, 1f);
        clp.topMargin = Ui.dp(getContext(), 10);
        card.setLayoutParams(clp);
        card.setOrientation(VERTICAL);

        // 教材出处 + 知识点：让孩子知道这道题对应课本哪一单元
        LinearLayout refs = Ui.row(getContext());
        String ref = a.textbookRef(q.kp);
        if (ref != null && !ref.isEmpty()) {
            TextView unitChip = Ui.chip(getContext(), "课本 " + ref, Ui.BRAND_SOFT, 0xFF2E4191, 10.5f);
            unitChip.setSingleLine(true);
            refs.addView(unitChip);
        }
        TextView kpChip = Ui.chip(getContext(), q.kp,
                ref == null || ref.isEmpty() ? Ui.BRAND_SOFT : Ui.FILL,
                ref == null || ref.isEmpty() ? 0xFF2E4191 : Ui.INK3, 10.5f);
        kpChip.setSingleLine(true);
        kpChip.setEllipsize(android.text.TextUtils.TruncateAt.END);
        LinearLayout.LayoutParams klp = new LinearLayout.LayoutParams(0,
                LinearLayout.LayoutParams.WRAP_CONTENT, 1f);
        if (ref != null && !ref.isEmpty()) klp.leftMargin = Ui.dp(getContext(), 6);
        refs.addView(kpChip, klp);
        card.addView(refs);

        // 阅读理解材料：一段短文，孩子读完再回答下方的问题
        if (q.passage != null && !q.passage.isEmpty()) {
            LinearLayout.LayoutParams plp = new LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.MATCH_PARENT, Ui.dp(getContext(), 150));
            plp.topMargin = Ui.dp(getContext(), 12);
            card.addView(passageCard(), plp);
        }

        TextView stem = Ui.text(getContext(), q.stem, 19, Ui.INK, false);
        stem.setLineSpacing(Ui.dp(getContext(), 5), 1f);
        LinearLayout.LayoutParams stlp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        stlp.topMargin = Ui.dp(getContext(), 12);
        card.addView(stem, stlp);

        // 看图题图片
        if (q.image != null && !q.image.isEmpty()) {
            LinearLayout.LayoutParams ilp = new LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.MATCH_PARENT, Ui.dp(getContext(), 160));
            ilp.topMargin = Ui.dp(getContext(), 10);
            card.addView(imageView(), ilp);
        }

        if ("fill".equals(q.type)) {
            card.addView(fillArea(), new LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.MATCH_PARENT, 0, 1f));
        } else {
            card.addView(choiceArea(), new LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.MATCH_PARENT, 0, 1f));
        }

        feedback = Ui.text(getContext(), "", 12.5f, Ui.INK2, false);
        feedback.setLineSpacing(Ui.dp(getContext(), 4), 1f);
        feedback.setPadding(0, Ui.dp(getContext(), 8), 0, 0);
        card.addView(feedback);

        return card;
    }

    /** 阅读理解材料：浅色底、可滚动的短文 */
    private View passageCard() {
        ScrollView sv = new ScrollView(getContext());
        TextView t = Ui.text(getContext(), q.passage, 14, Ui.INK2, false);
        t.setLineSpacing(Ui.dp(getContext(), 5), 1f);
        int p = Ui.dp(getContext(), 16);
        t.setPadding(p, Ui.dp(getContext(), 12), p, Ui.dp(getContext(), 12));
        sv.addView(t, new ScrollView.LayoutParams(
                ScrollView.LayoutParams.MATCH_PARENT, ScrollView.LayoutParams.WRAP_CONTENT));
        sv.setBackground(Ui.round(0xFFF7F8FC, Ui.dp(getContext(), 14),
                Math.max(1, Ui.dp(getContext(), 0.5f)), Ui.LINE));
        return sv;
    }

    /** 看图题图片：从 assets 加载 */
    private View imageView() {
        try {
            InputStream in = getContext().getAssets().open(q.image);
            Bitmap bmp = BitmapFactory.decodeStream(in);
            in.close();
            if (bmp == null) throw new Exception("decode null");
            ImageView iv = new ImageView(getContext());
            iv.setImageBitmap(bmp);
            iv.setScaleType(ImageView.ScaleType.FIT_CENTER);
            return iv;
        } catch (Exception e) {
            TextView t = Ui.text(getContext(), "图片加载失败：" + q.image, 12, Ui.RED, false);
            t.setGravity(Gravity.CENTER);
            return t;
        }
    }

    private View choiceArea() {
        LinearLayout wrap = Ui.col(getContext());
        LinearLayout.LayoutParams wlp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        wlp.topMargin = Ui.dp(getContext(), 12);
        wrap.setLayoutParams(wlp);

        if (shown.length == 0) return wrap;
        int perRow = 2;
        for (int r = 0; r * perRow < shown.length; r++) {
            LinearLayout row = Ui.row(getContext());
            LinearLayout.LayoutParams rlp = new LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.MATCH_PARENT, Ui.minH(getContext(), 66));
            if (r > 0) rlp.topMargin = Ui.dp(getContext(), 8);
            wrap.addView(row, rlp);

            for (int c = 0; c < perRow; c++) {
                int i = r * perRow + c;
                LinearLayout.LayoutParams olp = new LinearLayout.LayoutParams(0,
                        LinearLayout.LayoutParams.MATCH_PARENT, 1f);
                if (c > 0) olp.leftMargin = Ui.dp(getContext(), 8);

                if (i >= shown.length) {
                    row.addView(new View(getContext()), olp);
                    continue;
                }
                final int idx = i;
                TextView opt = Ui.text(getContext(),
                        (char) ('A' + i) + ".  " + shown[i], 15, Ui.INK, false);
                opt.setGravity(Gravity.CENTER_VERTICAL);
                opt.setPadding(Ui.dp(getContext(), 16), 0, Ui.dp(getContext(), 16), 0);
                opt.setBackground(Ui.round(0xFFFFFFFF, Ui.dp(getContext(), 14),
                        Math.max(1, Ui.dp(getContext(), 0.6f)), Ui.LINE));
                opt.setOnClickListener(new OnClickListener() {
                    @Override public void onClick(View v) {
                        if (submitted) return;
                        selected = idx;
                        paintOptions();
                    }
                });
                optionViews.add(opt);
                row.addView(opt, olp);
            }
        }
        wrap.addView(new View(getContext()), new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, 0, 1f));
        return wrap;
    }

    private View fillArea() {
        LinearLayout wrap = Ui.col(getContext());
        wrap.setGravity(Gravity.CENTER_VERTICAL);
        LinearLayout.LayoutParams wlp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, 0, 1f);
        wlp.topMargin = Ui.dp(getContext(), 12);
        wrap.setLayoutParams(wlp);

        if (numericSubject()) {
            wrap.addView(numericPad(), new LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT));
            return wrap;
        }

        LinearLayout row = Ui.row(getContext());
        wrap.addView(row, new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT));

        textInput = new EditText(getContext());
        textInput.setSingleLine(true);
        textInput.setInputType(InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_FLAG_NO_SUGGESTIONS);
        textInput.setImeOptions(EditorInfo.IME_ACTION_DONE);
        textInput.setHint("在这里作答");
        textInput.setTextSize(20);
        textInput.setGravity(Gravity.CENTER_VERTICAL);
        textInput.setPadding(Ui.dp(getContext(), 18), 0, Ui.dp(getContext(), 18), 0);
        textInput.setBackground(Ui.round(0xFFFFFFFF, Ui.dp(getContext(), 14),
                Ui.dp(getContext(), 2), Ui.BRAND));
        row.addView(textInput, new LinearLayout.LayoutParams(0, Ui.dp(getContext(), 66), 1f));
        textInput.requestFocus();

        TextView note = Ui.text(getContext(), "输入答案后点右下角「提交」。中文、英文都可以填。",
                11, Ui.INK3, false);
        note.setPadding(0, Ui.dp(getContext(), 10), 0, 0);
        wrap.addView(note);
        return wrap;
    }

    private View numericPad() {
        LinearLayout col = Ui.col(getContext());

        LinearLayout row = Ui.row(getContext());
        row.setGravity(Gravity.CENTER_VERTICAL);
        col.addView(row, new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT));

        answerBox = Ui.text(getContext(), "?", 26, Ui.INK3, true);
        answerBox.setGravity(Gravity.CENTER_VERTICAL);
        answerBox.setPadding(Ui.dp(getContext(), 18), 0, Ui.dp(getContext(), 18), 0);
        answerBox.setBackground(Ui.round(0xFFFFFFFF, Ui.dp(getContext(), 14),
                Ui.dp(getContext(), 2), Ui.BRAND));
        row.addView(answerBox, new LinearLayout.LayoutParams(0, Ui.dp(getContext(), 74), 1f));

        LinearLayout pad = Ui.col(getContext());
        LinearLayout.LayoutParams plp = new LinearLayout.LayoutParams(
                Ui.dp(getContext(), 290), LinearLayout.LayoutParams.WRAP_CONTENT);
        plp.leftMargin = Ui.dp(getContext(), 14);
        row.addView(pad, plp);

        // 数字键盘补上「/」（分数）与「:」（比数），数学/物理/化学填空都要用；C 一键清空
        String[] keys = {"1", "2", "3", "4", "5", "6", "7", "8", "9",
                ".", "0", "\u232B", "/", ":", "C"};
        for (int r = 0; r < 5; r++) {
            LinearLayout kr = Ui.row(getContext());
            LinearLayout.LayoutParams krlp = new LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.MATCH_PARENT, Ui.dp(getContext(), 44));
            if (r > 0) krlp.topMargin = Ui.dp(getContext(), 6);
            pad.addView(kr, krlp);
            for (int c = 0; c < 3; c++) {
                final String k = keys[r * 3 + c];
                TextView key = Ui.text(getContext(), k, 17, Ui.INK, true);
                key.setGravity(Gravity.CENTER);
                key.setBackground(Ui.ripple(0xFFF4F6FB, Ui.dp(getContext(), 12), 0x223B5BFF));
                key.setOnClickListener(new OnClickListener() {
                    @Override public void onClick(View v) { typeKey(k); }
                });
                LinearLayout.LayoutParams klp = new LinearLayout.LayoutParams(0,
                        LinearLayout.LayoutParams.MATCH_PARENT, 1f);
                if (c > 0) klp.leftMargin = Ui.dp(getContext(), 6);
                kr.addView(key, klp);
            }
        }
        return col;
    }

    private void typeKey(String k) {
        if (submitted) return;
        if ("\u232B".equals(k)) {
            if (typed.length() > 0) typed.deleteCharAt(typed.length() - 1);
        } else if ("C".equals(k)) {
            typed.setLength(0);
        } else if (".".equals(k)) {
            if (typed.length() > 0 && typed.indexOf(".") < 0) typed.append('.');
        } else if ("/".equals(k)) {
            // 分数：一个数里只允许出现一个 /，且不能和比数的 : 混用
            if (typed.length() > 0 && typed.indexOf("/") < 0 && typed.indexOf(":") < 0) {
                typed.append('/');
            }
        } else if (":".equals(k)) {
            // 比数：一个数里只允许出现一个 :，且不能和分数的 / 混用
            if (typed.length() > 0 && typed.indexOf(":") < 0 && typed.indexOf("/") < 0) {
                typed.append(':');
            }
        } else {
            if (typed.length() < 10) typed.append(k);
        }
        answerBox.setText(typed.length() == 0 ? "?" : typed.toString());
        answerBox.setTextColor(typed.length() == 0 ? Ui.INK3 : Ui.INK);
    }

    private void paintOptions() {
        for (int i = 0; i < optionViews.size(); i++) {
            TextView v = optionViews.get(i);
            if (submitted) {
                if (i == shownAnswer) {
                    v.setBackground(Ui.round(Ui.JADE_SOFT, Ui.dp(getContext(), 14),
                            Ui.dp(getContext(), 2), Ui.JADE));
                    v.setTextColor(0xFF0B7A58);
                } else if (i == selected) {
                    v.setBackground(Ui.round(Ui.RED_SOFT, Ui.dp(getContext(), 14),
                            Ui.dp(getContext(), 2), Ui.RED));
                    v.setTextColor(0xFFA6252A);
                } else {
                    v.setBackground(Ui.round(0xFFFFFFFF, Ui.dp(getContext(), 14),
                            Math.max(1, Ui.dp(getContext(), 0.6f)), Ui.LINE));
                    v.setTextColor(Ui.INK3);
                }
            } else if (i == selected) {
                v.setBackground(Ui.round(Ui.BRAND_SOFT, Ui.dp(getContext(), 14),
                        Ui.dp(getContext(), 2), Ui.BRAND));
                v.setTextColor(0xFF2E4191);
                v.setTypeface(Typeface.DEFAULT_BOLD);
            } else {
                v.setBackground(Ui.round(0xFFFFFFFF, Ui.dp(getContext(), 14),
                        Math.max(1, Ui.dp(getContext(), 0.6f)), Ui.LINE));
                v.setTextColor(Ui.INK);
                v.setTypeface(Typeface.DEFAULT);
            }
        }
    }

    private View bottomBar() {
        LinearLayout bar = Ui.row(getContext());
        LinearLayout.LayoutParams blp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, Ui.dp(getContext(), 52));
        blp.topMargin = Ui.dp(getContext(), 12);
        bar.setLayoutParams(blp);

        TextView hint = Ui.ghostButton(getContext(), "提示");
        bar.addView(hint, new LinearLayout.LayoutParams(Ui.dp(getContext(), 110),
                LinearLayout.LayoutParams.MATCH_PARENT));
        hint.setOnClickListener(new OnClickListener() {
            @Override public void onClick(View v) {
                feedback.setTextColor(Ui.INK2);
                feedback.setText("提示：先想清楚这道题在考「" + shortKp()
                        + "」，再回到题目里找条件。实在不会可以跳过，做完后看解析。");
            }
        });

        TextView skip = Ui.ghostButton(getContext(), "跳过");
        LinearLayout.LayoutParams slp = new LinearLayout.LayoutParams(
                Ui.dp(getContext(), 110), LinearLayout.LayoutParams.MATCH_PARENT);
        slp.leftMargin = Ui.dp(getContext(), 10);
        bar.addView(skip, slp);
        skip.setOnClickListener(new OnClickListener() {
            @Override public void onClick(View v) {
                if (submitted) return;
                a.onSkip(q);
            }
        });

        submit = Ui.primaryButton(getContext(), "提交答案");
        LinearLayout.LayoutParams plp = new LinearLayout.LayoutParams(0,
                LinearLayout.LayoutParams.MATCH_PARENT, 1f);
        plp.leftMargin = Ui.dp(getContext(), 10);
        bar.addView(submit, plp);
        submit.setOnClickListener(new OnClickListener() {
            @Override public void onClick(View v) {
                if (!submitted) doSubmit();
                else next();
            }
        });

        return bar;
    }

    private String shortKp() {
        int i = q.kp.lastIndexOf('/');
        return i >= 0 ? q.kp.substring(i + 1) : q.kp;
    }

    private void doSubmit() {
        long used = android.os.SystemClock.elapsedRealtime() - startAt;
        if ("fill".equals(q.type)) {
            String v;
            if (numericSubject()) {
                if (typed.length() == 0) { a.toast("先填一个答案"); return; }
                v = typed.toString().trim();
            } else {
                if (textInput == null || textInput.getText().toString().trim().isEmpty()) {
                    a.toast("先填一个答案");
                    return;
                }
                v = textInput.getText().toString().trim();
            }
            correct = norm(v).equals(norm(q.answerText));
        } else {
            if (selected < 0) { a.toast("先选一个答案"); return; }
            correct = selected == shownAnswer;
        }
        submitted = true;

        boolean fast = correct && used < Progress.FAST_MS;
        if (!correct) a.prefs.addWrong(q.id);

        if (round == MainActivity.ROUND_WRONG) {
            a.onReviewAnswer(index, correct);
        } else {
            a.onAnswer(q, correct, fast);
        }
        revealAnswer(fast);
        submit.setText(index + 1 >= total ? "完成本轮 →" : "下一题 →");
    }

    private String norm(String s) {
        if (s == null) return "";
        String t = s.trim().toLowerCase();
        // 比数的冒号是有效内容，不能当标点删掉；全角冒号先归一成半角
        t = t.replace("：", ":").replace("∶", ":");
        t = t.replaceAll("\\s+", "")
                .replaceAll("[，。、；！？“”‘’（）《》〈〉…—·,.!?;'\"()\\[\\]{}]", "");
        if (numericSubject()) {
            t = t.replace("平方厘米", "").replace("立方厘米", "").replace("厘米", "")
                    .replace("分米", "").replace("米", "").replace("千克", "").replace("克", "")
                    .replace("元", "").replace("个", "").replace("分钟", "").replace("小时", "");
        }
        return t;
    }

    private void revealAnswer(boolean fast) {
        if ("choice".equals(q.type)) paintOptions();
        String right = rightText();
        if (answerBox != null) {
            answerBox.setText(right);
            answerBox.setTextColor(correct ? 0xFF0B7A58 : 0xFFA6252A);
            // 答错时边框由品牌蓝改为红色，避免和没做的题一样还是蓝线
            answerBox.setBackground(Ui.round(correct ? Ui.JADE_SOFT : Ui.RED_SOFT,
                    Ui.dp(getContext(), 14), Ui.dp(getContext(), 2),
                    correct ? Ui.JADE : Ui.RED));
        }
        if (!numericSubject() && textInput != null) {
            textInput.setText(right);
            textInput.setTextColor(correct ? 0xFF0B7A58 : 0xFFA6252A);
            textInput.setBackground(Ui.round(correct ? Ui.JADE_SOFT : Ui.RED_SOFT,
                    Ui.dp(getContext(), 14), Ui.dp(getContext(), 2),
                    correct ? Ui.JADE : Ui.RED));
            textInput.clearFocus();
        }
        String head = correct ? "答对了。" : "正确答案：" + right;
        if (fast) head = "答对了，但只用了 "
                + ((android.os.SystemClock.elapsedRealtime() - startAt) / 1000)
                + " 秒——这一题不算掌握度，读题认真一点。";
        feedback.setTextColor(fast ? 0xFF8A5A00 : (correct ? 0xFF0B7A58 : 0xFFA6252A));
        feedback.setText(head + (q.explain.isEmpty() ? "" : "　" + q.explain));
    }

    private void next() {
        if (round == MainActivity.ROUND_WRONG) {
            a.reviewIndex++;
            if (a.reviewIndex >= a.reviewList.size()) a.showWrongBook();
            else a.reRender();
            return;
        }
        if (a.qIndex >= a.quizList.size()) a.afterRound();
        else a.reRender();
    }
}
