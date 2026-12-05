package com.k6.desk.ui;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.RectF;
import android.util.AttributeSet;
import android.view.View;

/** 任务完成度圆环 */
public class RingView extends View {

    private final Paint track = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint arc = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final RectF oval = new RectF();
    private float progress = 0f;
    private float strokeDp = 12f;

    public RingView(Context c) { this(c, null); }

    public RingView(Context c, AttributeSet attrs) {
        super(c, attrs);
        track.setStyle(Paint.Style.STROKE);
        track.setColor(0xFFEFF1F7);
        arc.setStyle(Paint.Style.STROKE);
        arc.setColor(Ui.BRAND);
        arc.setStrokeCap(Paint.Cap.ROUND);
    }

    public void setProgress(float p) {
        progress = Math.max(0f, Math.min(1f, p));
        invalidate();
    }

    public void setColors(int arcColor, int trackColor) {
        arc.setColor(arcColor);
        track.setColor(trackColor);
        invalidate();
    }

    public void setStrokeDp(float dp) {
        strokeDp = dp;
        invalidate();
    }

    @Override
    protected void onDraw(Canvas canvas) {
        float d = Ui.dp(getContext(), strokeDp);
        float inset = d / 2f + Ui.dp(getContext(), 2);
        float r = Math.min(getWidth(), getHeight()) / 2f - inset;
        oval.set(getWidth() / 2f - r, getHeight() / 2f - r,
                getWidth() / 2f + r, getHeight() / 2f + r);
        track.setStrokeWidth(d);
        arc.setStrokeWidth(d);
        canvas.drawArc(oval, 0, 360, false, track);
        if (progress > 0.001f) {
            canvas.drawArc(oval, -90, 360f * progress, false, arc);
        }
    }
}
