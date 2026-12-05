package com.k6.desk.ui;

import android.text.InputType;
import android.view.Gravity;
import android.view.View;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.TextView;

import com.k6.desk.MainActivity;

/**
 * 首次运行：设置家长码。
 * 产品上刻意不提供出厂默认码——「1234」这类值孩子试两次就进去了。
 */
public class SetupScreen extends LinearLayout {

    private final MainActivity a;

    public SetupScreen(MainActivity act) {
        super(act);
        a = act;
        setOrientation(VERTICAL);
        setBackgroundColor(Ui.BG);
        setGravity(Gravity.CENTER);
        setPadding(Ui.dp(act, 40), Ui.dp(act, 30), Ui.dp(act, 40), Ui.dp(act, 30));

        LinearLayout box = Ui.col(act);
        box.setGravity(Gravity.CENTER_HORIZONTAL);

        LinearLayout.LayoutParams blp = new LinearLayout.LayoutParams(Ui.dp(act, 560),
                LinearLayout.LayoutParams.WRAP_CONTENT);
        addView(box, blp);

        LinearLayout iconWrap = Ui.col(act);
        iconWrap.setGravity(Gravity.CENTER);
        iconWrap.setBackground(Ui.round(Ui.BRAND_SOFT, Ui.dp(act, 22),
                Math.max(1, Ui.dp(act, 0.6f)), 0xFFC9D4FF));
        View dot = new View(act);
        dot.setBackground(Ui.round(Ui.BRAND, Ui.dp(act, 7), 0, 0));
        iconWrap.addView(dot, new LinearLayout.LayoutParams(Ui.dp(act, 24), Ui.dp(act, 24)));
        box.addView(iconWrap, new LinearLayout.LayoutParams(Ui.dp(act, 68), Ui.dp(act, 68)));

        TextView title = Ui.text(act, "先设置家长码", 30, Ui.INK, true);
        title.setGravity(Gravity.CENTER);
        title.setPadding(0, Ui.dp(act, 20), 0, 0);
        box.addView(title);

        TextView sub = Ui.text(act,
                "这个码用于进入家长设置、临时解锁和解除管控。请由家长设置，不要让孩子看到。",
                13.5f, Ui.INK2, false);
        sub.setGravity(Gravity.CENTER);
        sub.setLineSpacing(Ui.dp(act, 5), 1f);
        sub.setPadding(0, Ui.dp(act, 10), 0, 0);
        box.addView(sub);

        LinearLayout card = Ui.card(act, 22);
        LinearLayout.LayoutParams clp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        clp.topMargin = Ui.dp(act, 24);
        box.addView(card, clp);

        card.addView(Ui.text(act, "家长码（4–6 位数字）", 12, Ui.INK3, false));
        final EditText p1 = field("设置家长码");
        LinearLayout.LayoutParams flp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, Ui.dp(act, 54));
        flp.topMargin = Ui.dp(act, 8);
        card.addView(p1, flp);

        TextView lb2 = Ui.text(act, "再输一次", 12, Ui.INK3, false);
        lb2.setPadding(0, Ui.dp(act, 16), 0, 0);
        card.addView(lb2);
        final EditText p2 = field("确认家长码");
        LinearLayout.LayoutParams f2lp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, Ui.dp(act, 54));
        f2lp.topMargin = Ui.dp(act, 8);
        card.addView(p2, f2lp);

        final TextView err = Ui.text(act, "", 12, Ui.RED, false);
        err.setPadding(0, Ui.dp(act, 10), 0, 0);
        card.addView(err);

        TextView go = Ui.primaryButton(act, "保存并开始使用");
        LinearLayout.LayoutParams glp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, Ui.dp(act, 52));
        glp.topMargin = Ui.dp(act, 16);
        card.addView(go, glp);
        go.setOnClickListener(new OnClickListener() {
            @Override public void onClick(View v) {
                String a1 = p1.getText().toString().trim();
                String a2 = p2.getText().toString().trim();
                if (a1.length() < 4) { err.setText("至少 4 位数字"); return; }
                if (a1.length() > 6) { err.setText("最多 6 位数字"); return; }
                if (!a1.equals(a2)) { err.setText("两次输入不一致"); return; }
                a.prefs.setPin(a1);
                a.prefs.setPinFails(0);
                a.toast("家长码已设置");
                a.finishSetup();
            }
        });

        TextView warn = Ui.text(act,
                "家长码只保存在本机，忘记后只能清除应用数据重新配置。",
                11, Ui.INK3, false);
        warn.setGravity(Gravity.CENTER);
        warn.setPadding(0, Ui.dp(act, 16), 0, 0);
        box.addView(warn);
    }

    private EditText field(String hint) {
        EditText e = new EditText(getContext());
        e.setInputType(InputType.TYPE_CLASS_NUMBER | InputType.TYPE_NUMBER_VARIATION_PASSWORD);
        e.setHint(hint);
        e.setTextSize(18);
        e.setGravity(Gravity.CENTER);
        e.setBackground(Ui.round(0xFFF7F9FE, Ui.dp(getContext(), 12),
                Math.max(1, Ui.dp(getContext(), 0.6f)), Ui.LINE));
        return e;
    }
}
