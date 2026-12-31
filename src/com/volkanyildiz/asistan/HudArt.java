package com.volkanyildiz.asistan;

import android.graphics.Canvas;
import android.graphics.LinearGradient;
import android.graphics.Paint;
import android.graphics.RectF;
import android.graphics.Shader;
import android.graphics.Typeface;

/** Bilim kurgu tarzı gösterge katmanı: nişangâh halkaları, radar, köşe çerçevesi, veri yazıları, ses dalgası. */
final class HudArt {
    private final Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final RectF box = new RectF();

    private void stroke(float width, int rgb, int alpha) {
        p.setStyle(Paint.Style.STROKE);
        p.setStrokeWidth(width);
        p.setColor((alpha << 24) | rgb);
    }

    private void fill(int rgb, int alpha) {
        p.setStyle(Paint.Style.FILL);
        p.setColor((alpha << 24) | rgb);
    }

    private void arc(Canvas c, float cx, float cy, float r, float start, float sweep) {
        box.set(cx - r, cy - r, cx + r, cy + r);
        c.drawArc(box, start, sweep, false, p);
    }

    private void text(Canvas c, String label, String value, float x, float y, float size, int rgb, boolean right) {
        p.setTypeface(Typeface.MONOSPACE);
        p.setTextAlign(right ? Paint.Align.RIGHT : Paint.Align.LEFT);
        fill(rgb, 150);
        p.setTextSize(size * .72f);
        c.drawText(label, x, y, p);
        fill(rgb, 255);
        p.setTextSize(size);
        c.drawText(value, x, y + size * 1.15f, p);
    }

    /** labels: saat, pil, durum, yer. t: saniye, loud: 0..1. */
    void draw(Canvas c, float w, float h, float t, int rgb, float loud, String[] labels) {
        float cx = w / 2, cy = h * .38f, r = w * .40f, u = w / 400;
        float left = w * .035f, right = w - left, top = h * .165f, bottom = h * .535f;

        // Tarama bandı
        float y = (t * .11f % 1) * h;
        p.setStyle(Paint.Style.FILL);
        p.setShader(new LinearGradient(0, y - h * .06f, 0, y, rgb, 0x30000000 | rgb, Shader.TileMode.CLAMP));
        c.drawRect(new RectF(0, y - h * .06f, w, y), p);
        p.setShader(null);

        // Köşe çerçevesi
        stroke(2 * u, rgb, 190);
        float arm = w * .09f;
        for (int i = 0; i < 4; i++) {
            float x = i % 2 == 0 ? left : right, yy = i < 2 ? top : bottom;
            float dx = i % 2 == 0 ? arm : -arm, dy = i < 2 ? arm : -arm;
            c.drawLine(x, yy, x + dx, yy, p);
            c.drawLine(x, yy, x, yy + dy, p);
        }

        // Radar süpürmesi: kuyruğu sönen yay
        for (int i = 0; i < 14; i++) {
            stroke(w * .035f, rgb, 70 - i * 5);
            arc(c, cx, cy, r * .93f, (t * 70 - i * 6) % 360, 6);
        }

        // Derece çizgileri
        for (int i = 0; i < 90; i++) {
            double a = Math.toRadians(i * 4 + t * 5);
            float cos = (float) Math.cos(a), sin = (float) Math.sin(a), inner = r * (i % 5 == 0 ? .97f : 1.0f);
            stroke(1.2f * u, rgb, i % 5 == 0 ? 210 : 90);
            c.drawLine(cx + cos * inner, cy + sin * inner, cx + cos * r * 1.03f, cy + sin * r * 1.03f, p);
        }

        // Ters yönlere dönen parçalı halkalar
        stroke(3 * u, rgb, 220);
        for (int i = 0; i < 3; i++) arc(c, cx, cy, r * 1.09f, i * 120 - t * 24, 38);
        stroke(1 * u, rgb, 120);
        for (int i = 0; i < 24; i++) arc(c, cx, cy, r * .86f, i * 15 + t * 14, 7);

        // Nişangâh
        stroke(1.5f * u, rgb, 220);
        for (int i = 0; i < 4; i++) {
            double a = i * Math.PI / 2;
            float cos = (float) Math.cos(a), sin = (float) Math.sin(a);
            c.drawLine(cx + cos * r * .74f, cy + sin * r * .74f, cx + cos * r * .84f, cy + sin * r * .84f, p);
        }

        // Halkalar üzerinde gezen hedef noktaları
        fill(rgb, 255);
        for (int i = 0; i < 2; i++) {
            double a = t * (i == 0 ? .7 : -.45) + i * 2.4;
            float x = cx + (float) Math.cos(a) * r * 1.09f, yy = cy + (float) Math.sin(a) * r * 1.09f;
            c.drawCircle(x, yy, 3.5f * u, p);
            stroke(1 * u, rgb, 150);
            c.drawCircle(x, yy, (6 + 5 * ((t + i * .5f) % 1)) * u, p);
            fill(rgb, 255);
        }

        float size = w * .034f, pad = w * .028f;
        text(c, "SAAT", labels[0], left + pad, top + size * 1.4f, size, rgb, false);
        text(c, "ENERJİ", labels[1], right - pad, top + size * 1.4f, size, rgb, true);
        text(c, "DURUM", labels[2], left + pad, bottom - size * 2.1f, size, rgb, false);
        text(c, "KONUM", labels[3], right - pad, bottom - size * 2.1f, size, rgb, true);

        // Ses dalgası
        fill(rgb, 210);
        float wave = bottom - w * .04f;
        for (int i = 0; i < 25; i++) {
            float shape = 1 - Math.abs(i - 12) / 14f;
            float half = w * (.004f + (.008f + .04f * loud) * shape * Math.abs((float) (Math.sin(t * 7 + i * .9) * Math.cos(t * 2.3 + i * .4))));
            float x = cx + (i - 12) * w * .014f;
            c.drawRect(new RectF(x - w * .0045f, wave - half, x + w * .0045f, wave + half), p);
        }
    }
}
