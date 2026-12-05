package com.k6.desk.ui;

import android.annotation.SuppressLint;
import android.view.Gravity;
import android.view.View;
import android.webkit.WebChromeClient;
import android.webkit.WebSettings;
import android.webkit.WebView;
import android.webkit.WebViewClient;
import android.widget.FrameLayout;
import android.widget.LinearLayout;
import android.widget.TextView;

import com.k6.desk.MainActivity;

/**
 * 内嵌浏览器：观看国家中小学智慧教育平台的教学视频课程。
 * 平台（basic.smartedu.cn）的课程视频为 H5 播放，WebView 内嵌可正常播放，
 * 同时不脱离小课桌的管控（仍在 LockTask 白名单应用内）。
 */
public class VideoScreen extends FrameLayout {

    /** 国家中小学智慧教育平台（基础教育） */
    public static final String VIDEO_URL = "https://basic.smartedu.cn/";

    private final MainActivity a;
    private WebView web;

    @SuppressLint("SetJavaScriptEnabled")
    public VideoScreen(MainActivity act) {
        super(act);
        a = act;
        setBackgroundColor(Ui.BG);

        LinearLayout col = new LinearLayout(act);
        col.setOrientation(LinearLayout.VERTICAL);
        addView(col, new FrameLayout.LayoutParams(
                FrameLayout.LayoutParams.MATCH_PARENT, FrameLayout.LayoutParams.MATCH_PARENT));

        col.addView(header(), new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, Ui.dp(act, 44)));

        web = new WebView(act);
        WebSettings s = web.getSettings();
        s.setJavaScriptEnabled(true);
        s.setDomStorageEnabled(true);
        s.setMediaPlaybackRequiresUserGesture(false);
        s.setUseWideViewPort(true);
        s.setLoadWithOverviewMode(true);
        s.setBuiltInZoomControls(true);
        s.setDisplayZoomControls(false);
        web.setWebViewClient(new WebViewClient());
        web.setWebChromeClient(new WebChromeClient());
        col.addView(web, new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, 0, 1f));
        web.loadUrl(VIDEO_URL);
    }

    private View header() {
        LinearLayout bar = Ui.row(getContext());
        bar.setPadding(Ui.dp(getContext(), 16), 0, Ui.dp(getContext(), 16), 0);

        TextView back = Ui.text(getContext(), "← 微课", 13, Ui.INK3, false);
        back.setGravity(Gravity.CENTER);
        back.setPadding(Ui.dp(getContext(), 10), Ui.dp(getContext(), 6),
                Ui.dp(getContext(), 10), Ui.dp(getContext(), 6));
        back.setBackground(Ui.round(0xFFFFFFFF, Ui.dp(getContext(), 99),
                Math.max(1, Ui.dp(getContext(), 0.5f)), Ui.LINE));
        back.setOnClickListener(new OnClickListener() {
            @Override public void onClick(View v) { a.showLesson(); }
        });
        bar.addView(back);

        TextView t = Ui.text(getContext(), "教学视频 · 国家中小学智慧教育平台", 14, Ui.INK, true);
        LinearLayout.LayoutParams tlp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.WRAP_CONTENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        tlp.leftMargin = Ui.dp(getContext(), 12);
        bar.addView(t, tlp);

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
}
