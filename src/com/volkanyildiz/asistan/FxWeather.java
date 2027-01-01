package com.volkanyildiz.asistan;

import android.graphics.*;

/**
 * Hava durumuna göre arka plan: yağmurda süzülen damlalar, karda taneler, güneşte ışık huzmeleri.
 * Arka plan katmanında çizilir, yazıların üstüne gelmez. Düşük yoğunlukta çizilmez (yalnızca başlıktaki ikon kalır).
 */
final class FxWeather {
    private final Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Path beam = new Path();
    private LinearGradient sun;
    private float sunHeight;

    void draw(Canvas c, float w, float h, float t, float d) {
        if (FxLevel.level == 0 || FxState.wx < 0) return;
        int kind = FxState.wx, more = FxLevel.level;
        p.setShader(null);
        p.setStrokeCap(Paint.Cap.ROUND);
        if (kind == Weather.RAIN || kind == Weather.STORM) {
            // Camdan süzülen damlalar: iz ve damla
            for (int i = 0; i < 12 * more; i++) {
                float x = FxDraw.frac(i * .618034f) * w;
                float y = FxDraw.frac(i * .754877f + t * (.07f + (i % 4) * .035f)) * (h + 80 * d) - 40 * d;
                float r = (1.8f + (i % 3)) * d;
                p.setStrokeWidth(r * .7f);
                p.setColor(0x33A8D8FF);
                c.drawLine(x, y - r * 9, x, y, p);
                p.setStyle(Paint.Style.FILL);
                p.setColor(0x88BFE6FF);
                c.drawCircle(x, y, r, p);
                p.setColor(0xCCFFFFFF);
                c.drawCircle(x - r * .3f, y - r * .3f, r * .3f, p);
            }
        } else if (kind == Weather.SNOW) {
            p.setStyle(Paint.Style.FILL);
            for (int i = 0; i < 35 * more; i++) {
                float fall = FxDraw.frac(i * .754877f + t * (.025f + (i % 5) * .008f));
                float x = FxDraw.frac(i * .618034f) * w + FxDraw.sin(t * .8f + i) * 14 * d;
                p.setColor(FxDraw.argb(110 + (i % 4) * 35, 0xFFFFFF));
                c.drawCircle(x, fall * h, (1 + (i % 4) * .7f) * d, p);
            }
        } else if (kind == Weather.CLEAR && FxState.day && FxSkin.skin != FxSkin.ORB) {
            if (sun == null || sunHeight != h) {
                sunHeight = h;
                sun = new LinearGradient(0, 0, 0, h * .7f, 0x55FFE9A8, 0x00FFE9A8, Shader.TileMode.CLAMP);
            }
            p.setStyle(Paint.Style.FILL);
            p.setColor(0xFFFFFFFF);
            p.setShader(sun);
            for (int i = 0; i < 2 + more * 2; i++) {
                float x = w * (.95f - i * .24f) + FxDraw.sin(t * .25f + i * 2) * w * .05f;
                beam.rewind();
                beam.moveTo(w * .92f, -20 * d);
                beam.lineTo(x - w * .34f, h * .7f);
                beam.lineTo(x - w * .22f, h * .7f);
                beam.close();
                c.drawPath(beam, p);
            }
            p.setShader(null);
        }
    }
}
