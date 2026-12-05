package com.k6.desk.ui;

import android.content.Context;
import android.content.res.ColorStateList;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.Drawable;
import android.graphics.drawable.GradientDrawable;
import android.graphics.drawable.RippleDrawable;
import android.util.TypedValue;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.LinearLayout;
import android.widget.TextView;

/** 设计令牌与常用控件工厂。取值与 UI 稿一致。 */
public final class Ui {

    public static final int BG = 0xFFF4F6FB;
    public static final int CARD = 0xFFFFFFFF;
    public static final int INK = 0xFF1A1E29;
    public static final int INK2 = 0xFF454D5F;   // 自动亮度下仍清晰
    public static final int INK3 = 0xFF6C7488;   // 原 98A0B3 偏浅，自动亮度下几乎看不见
    public static final int LINE = 0xFFE7EAF2;
    public static final int BRAND = 0xFF3B5BFF;
    public static final int BRAND_SOFT = 0xFFEAEEFF;
    public static final int ORANGE = 0xFFFF7A45;
    public static final int ORANGE_SOFT = 0xFFFFF0E8;
    public static final int JADE = 0xFF12A87A;
    public static final int JADE_SOFT = 0xFFE4F6EF;
    public static final int AMBER = 0xFFF0A020;
    public static final int AMBER_SOFT = 0xFFFFF6E3;
    public static final int RED = 0xFFE5484D;
    public static final int RED_SOFT = 0xFFFDECEC;
    public static final int DARK = 0xFF12141B;
    public static final int DARK_CARD = 0xFF1B1F2A;
    public static final int FILL = 0xFFF1F3F9;

    private Ui() {}

    /** 学科主题色：课程数据里用 brand / orange / jade / amber 标记 */
    public static int tint(String color) {
        if ("orange".equals(color)) return ORANGE;
        if ("jade".equals(color)) return JADE;
        if ("amber".equals(color)) return AMBER;
        return BRAND;
    }

    public static int soft(String color) {
        if ("orange".equals(color)) return ORANGE_SOFT;
        if ("jade".equals(color)) return JADE_SOFT;
        if ("amber".equals(color)) return AMBER_SOFT;
        return BRAND_SOFT;
    }

    /** 学科色的深色文字版（用于浅底上的文字） */
    public static int deep(String color) {
        if ("orange".equals(color)) return 0xFF8A4A00;
        if ("jade".equals(color)) return 0xFF0B7A58;
        if ("amber".equals(color)) return 0xFF8A5A00;
        return 0xFF2E4191;
    }

    /**
     * 全局字号档位。四档，默认「标准」。
     * <p>只缩放文字，不缩放间距——间距跟着放大会把平板版面撑散，
     * 而真正需要放大的只是"字看不清"这件事。</p>
     */
    public static final float[] SCALES = {1f, 1.15f, 1.3f, 1.45f};
    public static final String[] SCALE_NAMES = {"标准", "大", "特大", "超大"};

    private static float FONT_SCALE = 1f;

    public static void setFontScale(float s) {
        FONT_SCALE = (s <= 0f) ? 1f : s;
    }

    public static float fontScale() {
        return FONT_SCALE;
    }

    /** 把设计稿里的 sp 换算成当前档位下的实际 sp */
    public static float sp(float base) {
        return base * FONT_SCALE;
    }

    public static int dp(Context c, float v) {
        return (int) (v * c.getResources().getDisplayMetrics().density + 0.5f);
    }

    public static GradientDrawable round(int color, int radiusDp, int strokeDp, int strokeColor) {
        GradientDrawable d = new GradientDrawable();
        d.setColor(color);
        d.setCornerRadius(radiusDp);
        if (strokeDp > 0) d.setStroke(strokeDp, strokeColor);
        return d;
    }

    public static Drawable ripple(int color, int radiusDp, int rippleColor) {
        return new RippleDrawable(ColorStateList.valueOf(rippleColor),
                round(color, radiusDp, 0, 0), null);
    }

    public static TextView text(Context c, String s, float sp, int color, boolean bold) {
        TextView t = new TextView(c);
        t.setText(s);
        t.setTextSize(TypedValue.COMPLEX_UNIT_SP, sp(sp));
        t.setTextColor(color);
        if (bold) t.setTypeface(Typeface.DEFAULT_BOLD);
        t.setIncludeFontPadding(false);
        return t;
    }

    /** 按当前字号档位算出的最小高度，供固定高度的容器兜底 */
    public static int minH(Context c, float baseDp) {
        float extra = (FONT_SCALE - 1f);
        return dp(c, baseDp * (1f + Math.max(0f, extra) * 0.85f));
    }

    public static LinearLayout row(Context c) {
        LinearLayout l = new LinearLayout(c);
        l.setOrientation(LinearLayout.HORIZONTAL);
        l.setGravity(Gravity.CENTER_VERTICAL);
        return l;
    }

    public static LinearLayout col(Context c) {
        LinearLayout l = new LinearLayout(c);
        l.setOrientation(LinearLayout.VERTICAL);
        return l;
    }

    public static LinearLayout card(Context c, int padDp) {
        LinearLayout l = col(c);
        l.setBackground(round(CARD, dp(c, 20), Math.max(1, dp(c, 0.5f)), LINE));
        int p = dp(c, padDp);
        l.setPadding(p, p, p, p);
        l.setElevation(dp(c, 1));
        return l;
    }

    public static TextView primaryButton(Context c, String label) {
        TextView t = text(c, label, 16, Color.WHITE, true);
        t.setGravity(Gravity.CENTER);
        t.setBackground(ripple(BRAND, dp(c, 16), 0x553B5BFF));
        t.setClickable(true);
        t.setFocusable(true);
        return t;
    }

    public static TextView ghostButton(Context c, String label) {
        TextView t = text(c, label, 14, INK2, false);
        t.setGravity(Gravity.CENTER);
        t.setBackground(ripple(0xFFFFFFFF, dp(c, 12), 0x223B5BFF));
        GradientDrawable d = round(0xFFFFFFFF, dp(c, 12), Math.max(1, dp(c, 0.5f)), LINE);
        t.setBackground(new RippleDrawable(ColorStateList.valueOf(0x223B5BFF), d, null));
        t.setClickable(true);
        return t;
    }

    public static View gap(Context c, int hDp) {
        View v = new View(c);
        v.setLayoutParams(new LinearLayout.LayoutParams(1, dp(c, hDp)));
        return v;
    }

    public static View hgap(Context c, int wDp) {
        View v = new View(c);
        v.setLayoutParams(new LinearLayout.LayoutParams(dp(c, wDp), 1));
        return v;
    }

    /** 时间胶囊：小圆点 + 文本 */
    public static LinearLayout pill(Context c, int dotColor, String label, int bg, int fg) {
        LinearLayout p = row(c);
        p.setBackground(round(bg, dp(c, 99), Math.max(1, dp(c, 0.5f)), LINE));
        int px = dp(c, 13), py = dp(c, 7);
        p.setPadding(px, py, px, py);
        View dot = new View(c);
        dot.setBackground(round(dotColor, dp(c, 99), 0, 0));
        LinearLayout.LayoutParams dlp = new LinearLayout.LayoutParams(dp(c, 7), dp(c, 7));
        dlp.rightMargin = dp(c, 7);
        p.addView(dot, dlp);
        TextView t = text(c, label, 13.5f, fg, true);
        p.addView(t);
        p.setTag(t);
        return p;
    }

    public static TextView chip(Context c, String s, int bg, int fg, float sp) {
        TextView t = text(c, s, sp, fg, true);
        t.setBackground(round(bg, dp(c, 99), 0, 0));
        int px = dp(c, 9), py = dp(c, 4);
        t.setPadding(px, py, px, py);
        return t;
    }

    public static View divider(Context c) {
        View v = new View(c);
        v.setBackgroundColor(LINE);
        v.setLayoutParams(new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, Math.max(1, dp(c, 0.5f))));
        return v;
    }

    public static TextView squareIcon(Context c, String glyph, int bg, int fg, int sizeDp) {
        TextView t = text(c, glyph, 19, fg, true);
        t.setGravity(Gravity.CENTER);
        t.setBackground(round(bg, dp(c, 13), 0, 0));
        t.setLayoutParams(new LinearLayout.LayoutParams(dp(c, sizeDp), dp(c, sizeDp)));
        return t;
    }
}
