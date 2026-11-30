package com.example.pixelbar;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.graphics.RectF;
import android.graphics.Typeface;
import android.view.View;

public class BarView extends View {
    public volatile String time = "";
    public volatile int battery = 100;
    public volatile boolean wifi = false, bg = true, dark = false;
    private final Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final float d;

    public BarView(Context c) {
        super(c);
        d = c.getResources().getDisplayMetrics().density;
    }

    @Override
    protected void onDraw(Canvas c) {
        int w = getWidth(), h = getHeight();
        float cy = h / 2f;
        if (bg) c.drawColor(dark ? Color.WHITE : 0xFF2B2E3A);
        int fg = dark ? 0xFF1B1D24 : Color.WHITE;
        p.setStyle(Paint.Style.FILL);
        p.setColor(fg);
        p.setTextSize(14.5f * d);
        p.setTypeface(Typeface.create("sans-serif-medium", Typeface.NORMAL));
        Paint.FontMetrics fm = p.getFontMetrics();
        c.drawText(time, 18 * d, cy - (fm.ascent + fm.descent) / 2f, p);

        float x = w - 18 * d;

        // battery
        float bw = 21 * d, bh = 11 * d, r = 3.6f * d;
        x -= bw + 2 * d;
        RectF body = new RectF(x, cy - bh / 2, x + bw, cy + bh / 2);
        p.setAlpha(90);
        c.drawRoundRect(body, r, r, p);
        p.setColor(fg);
        c.drawRoundRect(new RectF(body.left, body.top, body.left + bw * battery / 100f, body.bottom), r, r, p);
        c.drawRoundRect(new RectF(x + bw + 0.6f * d, cy - 2 * d, x + bw + 2 * d, cy + 2 * d), 0.7f * d, 0.7f * d, p);
        x -= 6 * d;

        // wifi
        if (wifi) {
            float u = 0.83f * d;
            x -= 24 * u;
            float cx0 = x + 12 * u, cy0 = cy - 9 * u + 15.5f * u;
            p.setStyle(Paint.Style.STROKE);
            p.setStrokeWidth(2.2f * u);
            p.setStrokeCap(Paint.Cap.ROUND);
            for (float rad : new float[]{14f, 9.5f, 5f}) {
                c.drawArc(new RectF(cx0 - rad * u, cy0 - rad * u, cx0 + rad * u, cy0 + rad * u), 225, 90, false, p);
            }
            p.setStyle(Paint.Style.FILL);
            c.drawCircle(cx0, cy0, 1.9f * u, p);
            x -= 6 * d;
        }

        // signal
        float u = 0.9f * d;
        x -= 18 * u;
        float oy = cy - 8 * u;
        float[] xs = {0f, 4.9f, 9.8f, 14.6f};
        float[] hs = {7f, 10f, 13f, 16f};
        for (int i = 0; i < 4; i++) {
            c.drawRoundRect(new RectF(x + xs[i] * u, oy + (16 - hs[i]) * u, x + (xs[i] + 3.4f) * u, oy + 16 * u), 1.2f * u, 1.2f * u, p);
        }
    }
} 
