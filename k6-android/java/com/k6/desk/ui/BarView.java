package com.k6.desk.ui;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.RectF;
import android.view.View;

/** 细进度条 */
public class BarView extends View {

    private final Paint bg = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint fg = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final RectF r = new RectF();
    private float progress = 0f;
    private float heightDp = 6f;

    public BarView(Context c) {
        super(c);
        bg.setColor(0xFFEFF1F7);
        fg.setColor(Ui.BRAND);
    }

    public void setProgress(float p) {
        progress = Math.max(0f, Math.min(1f, p));
        invalidate();
    }

    public void setColors(int fill, int back) {
        fg.setColor(fill);
        bg.setColor(back);
        invalidate();
    }

    @Override
    protected void onMeasure(int w, int h) {
        int hh = Ui.dp(getContext(), heightDp);
        super.onMeasure(w, MeasureSpec.makeMeasureSpec(hh, MeasureSpec.EXACTLY));
    }

    @Override
    protected void onDraw(Canvas canvas) {
        float rad = getHeight() / 2f;
        r.set(0, 0, getWidth(), getHeight());
        canvas.drawRoundRect(r, rad, rad, bg);
        if (progress > 0.001f) {
            float w = Math.max(getHeight(), getWidth() * progress);
            r.set(0, 0, w, getHeight());
            canvas.drawRoundRect(r, rad, rad, fg);
        }
    }
}
