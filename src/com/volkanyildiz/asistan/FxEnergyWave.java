package com.volkanyildiz.asistan;

import android.graphics.*;

/** Komut gönderilince merkezden ekran kenarlarına yayılan enerji halkası. */
final class FxEnergyWave {
    private static final float LIFE = .9f;
    private float born = -9;

    void start(float now) { born = now; }

    void clear() { born = -9; }

    boolean draw(Canvas c, Paint add, float w, float h, float now, float d) {
        float k = (now - born) / LIFE;
        if (k < 0 || k >= 1) return false;
        float cx = w / 2, cy = h * .4f, far = (float) Math.hypot(cx, h - cy);
        float r = far * (1 - (1 - k) * (1 - k));
        add.setStyle(Paint.Style.STROKE);
        if (FxLevel.level > 0) {
            add.setStrokeWidth(26 * d * (1 - k));
            add.setColor(FxDraw.argb(45 * (1 - k), FxDraw.VIOLET));
            c.drawCircle(cx, cy, r, add);
        }
        add.setStrokeWidth(2.5f * d);
        add.setColor(FxDraw.argb(190 * (1 - k), FxDraw.TEAL));
        c.drawCircle(cx, cy, r, add);
        return true;
    }
}
