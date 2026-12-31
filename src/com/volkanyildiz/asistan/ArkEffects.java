package com.volkanyildiz.asistan;

import android.content.Context;
import android.graphics.*;
import android.os.SystemClock;
import android.view.View;

/** Çekirdekten dokunulan simgeye çizilen ışık hattı. Dokunuşları almaz. */
final class ArkEffects extends View {
    static final int BEAM = 220;
    private final Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
    private float x1, y1, x2, y2;
    private long start;
    private int color = 0xFF2CF5E0;

    ArkEffects(Context c) {
        super(c);
        p.setStrokeCap(Paint.Cap.ROUND);
    }

    void theme(ArkTheme t) { color = t.core; }

    void beam(float fromX, float fromY, float toX, float toY) {
        x1 = fromX;
        y1 = fromY;
        x2 = toX;
        y2 = toY;
        start = SystemClock.uptimeMillis();
        invalidate();
    }

    void clear() {
        start = 0;
        invalidate();
    }

    @Override protected void onDraw(Canvas c) {
        if (start == 0) return;
        float t = (SystemClock.uptimeMillis() - start) / (float) BEAM;
        float head = Math.min(1, t * 1.6f);
        float x = x1 + (x2 - x1) * head, y = y1 + (y2 - y1) * head;
        float d = getResources().getDisplayMetrics().density;
        p.setColor(color);
        p.setAlpha(70);
        p.setStrokeWidth(10 * d);
        c.drawLine(x1, y1, x, y, p);
        p.setAlpha(220);
        p.setStrokeWidth(3 * d);
        c.drawLine(x1, y1, x, y, p);
        p.setColor(Color.WHITE);
        c.drawCircle(x, y, 4 * d, p);
        if (t < 1.5f) postInvalidateOnAnimation();
    }
}
