package com.k6.desk.ui;

import android.view.Gravity;
import android.view.View;
import android.widget.LinearLayout;
import android.widget.TextView;

import com.k6.desk.MainActivity;

/** 时间到拦截页（深色） */
public class LockScreen extends LinearLayout {

    public LockScreen(final MainActivity a) {
        super(a);
        setOrientation(VERTICAL);
        setBackgroundColor(Ui.DARK);
        setGravity(Gravity.CENTER);
        setPadding(Ui.dp(a, 40), Ui.dp(a, 30), Ui.dp(a, 40), Ui.dp(a, 30));

        LinearLayout box = Ui.col(a);
        box.setGravity(Gravity.CENTER_HORIZONTAL);
        addView(box, new LinearLayout.LayoutParams(Ui.dp(a, 600),
                LinearLayout.LayoutParams.WRAP_CONTENT));

        TextView icon = Ui.text(a, "\u25D4", 30, 0xFFE8ECF6, false);
        icon.setGravity(Gravity.CENTER);
        icon.setBackground(Ui.round(0x14FFFFFF, Ui.dp(a, 24), Math.max(1, Ui.dp(a, 0.6f)), 0x22FFFFFF));
        box.addView(icon, new LinearLayout.LayoutParams(Ui.dp(a, 76), Ui.dp(a, 76)));

        boolean tamper = a.ledger.tampered;
        String reason = a.lockReason();
        String ttl = tamper ? "需要校验时间"
                : (reason.contains("自由时间") ? "今天的自由时间用完了"
                : (reason.contains("家长") ? "设备已被家长锁定" : "今天的学习时间用完了"));
        TextView title = Ui.text(a, ttl,
                32, 0xFFF2F4F8, true);
        title.setGravity(Gravity.CENTER);
        title.setPadding(0, Ui.dp(a, 22), 0, 0);
        box.addView(title);

        int usedSec = Math.min(a.ledger.consumedSec, a.ledger.quotaSec);
        TextView sub = Ui.text(a,
                tamper ? "检测到系统时间被修改，请联系家长校准后继续"
                        : "已用 " + (usedSec / 60) + " 分 " + (usedSec % 60) + " 秒 · 进度已自动保存",
                14, 0xFFACB5C8, false);
        sub.setGravity(Gravity.CENTER);
        sub.setPadding(0, Ui.dp(a, 10), 0, 0);
        box.addView(sub);

        LinearLayout stats = Ui.row(a);
        stats.setBackground(Ui.round(0x0DFFFFFF, Ui.dp(a, 14), 0, 0));
        LinearLayout.LayoutParams slp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        slp.topMargin = Ui.dp(a, 26);
        box.addView(stats, slp);

        int target = a.prefs.targetQ();
        int left = Math.max(0, target - a.ledger.answered);
        stats.addView(statCell(a, "完成题目", a.ledger.answered + " / " + target));
        stats.addView(statCell(a, "正确率", a.ledger.accuracyPct() + "%"));
        stats.addView(statCell(a, "还差", left + " 题"));

        TextView tip = Ui.text(a,
                tamper ? "为了不打乱节奏，本次记录已冻结。请家长在「设置 - 日期与时间」中开启自动时间后重试。"
                        : "今天的任务还差 " + left + " 道题，完成后才能解锁 " + a.prefs.freeLabel()
                        + " 免答题时间。明天 04:00 会自动重置，已做的题不会丢。",
                13, 0xFFC3CCF5, false);
        tip.setLineSpacing(Ui.dp(a, 6), 1f);
        tip.setPadding(Ui.dp(a, 18), Ui.dp(a, 14), Ui.dp(a, 18), Ui.dp(a, 14));
        tip.setBackground(Ui.round(0x1F3B5BFF, Ui.dp(a, 14),
                Math.max(1, Ui.dp(a, 0.6f)), 0x473B5BFF));
        LinearLayout.LayoutParams tlp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        tlp.topMargin = Ui.dp(a, 18);
        box.addView(tip, tlp);

        TextView unlock = Ui.text(a, "请家长输入解锁码", 15, 0xFFE8ECF6, true);
        unlock.setGravity(Gravity.CENTER);
        unlock.setBackground(Ui.round(0x0DFFFFFF, Ui.dp(a, 14),
                Math.max(1, Ui.dp(a, 0.7f)), 0x2EFFFFFF));
        unlock.setOnClickListener(new OnClickListener() {
            @Override public void onClick(View v) {
                a.askPin(new Runnable() {
                    @Override public void run() { a.grantMinutes(10); }
                });
            }
        });
        LinearLayout.LayoutParams ulp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, Ui.dp(a, 54));
        ulp.topMargin = Ui.dp(a, 18);
        box.addView(unlock, ulp);

        TextView report = Ui.text(a, "本次解锁会记入学习报告 · 查看今日报告 →", 12, 0xFF9099AE, false);
        report.setGravity(Gravity.CENTER);
        report.setPadding(0, Ui.dp(a, 14), 0, 0);
        report.setOnClickListener(new OnClickListener() {
            @Override public void onClick(View v) {
                a.askPin(new Runnable() {
                    @Override public void run() { a.showParent(); }
                });
            }
        });
        box.addView(report);

        // 紧急使用：一次性口令，用后即废，不依赖家长码
        if (com.k6.desk.core.Emergency.active(a.prefs)) {
            final int emgLeft = com.k6.desk.core.Emergency.remainSec(a.prefs) / 60;
            TextView emg = Ui.text(a, "紧急使用（一次性口令 · 剩 " + emgLeft + " 分钟）", 12, 0xFF7F8BAA, false);
            emg.setGravity(Gravity.CENTER);
            emg.setPadding(0, Ui.dp(a, 10), 0, 0);
            emg.setOnClickListener(new OnClickListener() {
                @Override public void onClick(View v) { a.emergencyUnlock(); }
            });
            box.addView(emg);
        }

        if (a.ledger.remainLearn() > 0) {
            TextView back = Ui.text(a, "回到今日任务", 13, 0xFFACB5C8, false);
            back.setGravity(Gravity.CENTER);
            back.setPadding(0, Ui.dp(a, 16), 0, 0);
            back.setOnClickListener(new OnClickListener() {
                @Override public void onClick(View v) { a.showHome(); }
            });
            box.addView(back);
        }
    }

    private View statCell(MainActivity a, String k, String v) {
        LinearLayout c = Ui.col(a);
        c.setGravity(Gravity.CENTER);
        c.setPadding(0, Ui.dp(a, 14), 0, Ui.dp(a, 14));
        TextView kk = Ui.text(a, k, 10.5f, 0xFF9AA4BA, false);
        kk.setGravity(Gravity.CENTER);
        TextView vv = Ui.text(a, v, 21, 0xFFF2F4F8, true);
        vv.setGravity(Gravity.CENTER);
        vv.setPadding(0, Ui.dp(a, 4), 0, 0);
        c.addView(kk);
        c.addView(vv);
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(0,
                LinearLayout.LayoutParams.WRAP_CONTENT, 1f);
        c.setLayoutParams(lp);
        return c;
    }
}
