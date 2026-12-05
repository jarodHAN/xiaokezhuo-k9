package com.k6.desk.ui;

import android.content.Intent;
import android.content.pm.PackageManager;
import android.content.pm.ResolveInfo;
import android.view.Gravity;
import android.view.View;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;

import com.k6.desk.MainActivity;

import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.List;

/**
 * 应急使用页。
 * <p>本应用持有默认桌面，所以解除锁任务后按 Home 还是会回到自己。
 * 因此应急模式必须自己提供应用列表，否则"能用平板"就是一句空话。</p>
 */
public class EmergencyScreen extends LinearLayout {

    private final MainActivity a;

    public EmergencyScreen(MainActivity act) {
        super(act);
        a = act;
        setOrientation(VERTICAL);
        setBackgroundColor(Ui.BG);
        setPadding(Ui.dp(act, 32), Ui.dp(act, 20), Ui.dp(act, 32), Ui.dp(act, 20));

        addView(header());
        addView(appGrid(), new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, 0, 1f));
        addView(footer());
    }

    private View header() {
        LinearLayout bar = Ui.row(getContext());
        bar.setLayoutParams(new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, Ui.dp(getContext(), 44)));

        TextView title = Ui.text(getContext(), "应急使用", 20, Ui.INK, true);
        bar.addView(title);

        TextView chipLeft = Ui.chip(getContext(),
                "剩 " + a.emergencyRemainMin() + " 分钟自动收回", Ui.AMBER_SOFT, 0xFF8A5A00, 11);
        LinearLayout.LayoutParams clp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.WRAP_CONTENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        clp.leftMargin = Ui.dp(getContext(), 12);
        bar.addView(chipLeft, clp);

        bar.addView(new View(getContext()), new LinearLayout.LayoutParams(0, 1, 1f));

        TextView back = Ui.ghostButton(getContext(), "回到小课桌");
        bar.addView(back, new LinearLayout.LayoutParams(Ui.dp(getContext(), 124),
                Ui.dp(getContext(), 38)));
        back.setOnClickListener(new OnClickListener() {
            @Override public void onClick(View v) {
                a.endEmergency();
            }
        });
        return bar;
    }

    private View appGrid() {
        android.widget.ScrollView sv = new android.widget.ScrollView(getContext());
        sv.setFillViewport(true);
        LinearLayout col = Ui.col(getContext());
        col.setPadding(0, Ui.dp(getContext(), 14), 0, 0);
        sv.addView(col);

        List<ResolveInfo> apps = launchable();
        if (apps.isEmpty()) {
            col.addView(Ui.text(getContext(), "没有可启动的应用", 13, Ui.INK3, false));
            return sv;
        }

        int perRow = 5;
        LinearLayout row = null;
        for (int i = 0; i < apps.size(); i++) {
            if (i % perRow == 0) {
                row = Ui.row(getContext());
                LinearLayout.LayoutParams rlp = new LinearLayout.LayoutParams(
                        LinearLayout.LayoutParams.MATCH_PARENT, Ui.dp(getContext(), 108));
                if (i > 0) rlp.topMargin = Ui.dp(getContext(), 4);
                col.addView(row, rlp);
            }
            row.addView(appCell(apps.get(i)));
        }
        // 补齐占位，保证每格等宽
        int rest = apps.size() % perRow;
        if (row != null && rest != 0) {
            for (int i = 0; i < perRow - rest; i++) {
                row.addView(new View(getContext()), new LinearLayout.LayoutParams(0, 1, 1f));
            }
        }
        return sv;
    }

    private View appCell(final ResolveInfo ri) {
        LinearLayout cell = Ui.col(getContext());
        cell.setGravity(Gravity.CENTER);
        cell.setPadding(Ui.dp(getContext(), 6), Ui.dp(getContext(), 8),
                Ui.dp(getContext(), 6), Ui.dp(getContext(), 8));

        ImageView icon = new ImageView(getContext());
        try {
            icon.setImageDrawable(ri.loadIcon(getContext().getPackageManager()));
        } catch (Throwable ignored) {}
        cell.addView(icon, new LinearLayout.LayoutParams(Ui.dp(getContext(), 44),
                Ui.dp(getContext(), 44)));

        TextView label = Ui.text(getContext(), String.valueOf(ri.loadLabel(
                getContext().getPackageManager())), 11.5f, Ui.INK2, false);
        label.setGravity(Gravity.CENTER);
        label.setMaxLines(2);
        label.setPadding(0, Ui.dp(getContext(), 8), 0, 0);
        cell.addView(label);

        cell.setOnClickListener(new OnClickListener() {
            @Override public void onClick(View v) {
                a.openApp(ri.activityInfo.packageName);
            }
        });
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(0,
                LinearLayout.LayoutParams.MATCH_PARENT, 1f);
        cell.setLayoutParams(lp);
        return cell;
    }

    private List<ResolveInfo> launchable() {
        PackageManager pm = getContext().getPackageManager();
        Intent main = new Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER);
        List<ResolveInfo> raw = pm.queryIntentActivities(main, 0);

        List<ResolveInfo> out = new ArrayList<>();
        for (ResolveInfo ri : raw) {
            if (ri.activityInfo == null) continue;
            if (getContext().getPackageName().equals(ri.activityInfo.packageName)) continue;
            out.add(ri);
        }
        Collections.sort(out, new Comparator<ResolveInfo>() {
            @Override public int compare(ResolveInfo x, ResolveInfo y) {
                PackageManager p = getContext().getPackageManager();
                return String.valueOf(x.loadLabel(p))
                        .compareToIgnoreCase(String.valueOf(y.loadLabel(p)));
            }
        });
        return out;
    }

    private View footer() {
        TextView tip = Ui.text(getContext(),
                "应急时间由一次性口令开启，到期后应用会自动回到学习模式并重新锁定。",
                11.5f, Ui.INK3, false);
        tip.setGravity(Gravity.CENTER);
        tip.setPadding(0, Ui.dp(getContext(), 10), 0, 0);
        return tip;
    }
}
