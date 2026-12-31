package com.volkanyildiz.asistan;

import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.RectF;
import android.graphics.Typeface;

/**
 * Neon gösterge: çekirdeğin çevresinde renkli ses tayfı, 3 boyutlu yörüngelerde kuyruklu ışıklar,
 * altıgen şok dalgaları ve üstte cam bilgi kapsülü. Kare başına nesne oluşturmaz.
 */
final class HudArt {
    private static final int BARS = 72, TAIL = 16;
    private static final int VIOLET = 0x9B5CFF, PINK = 0xFF3FD0;
    private final Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final RectF box = new RectF();
    private final float[] cos = new float[BARS], sin = new float[BARS];
    private final float[] point = new float[3];

    HudArt() {
        for (int i = 0; i < BARS; i++) {
            double a = i * Math.PI * 2 / BARS;
            cos[i] = (float) Math.cos(a);
            sin[i] = (float) Math.sin(a);
        }
        p.setStrokeCap(Paint.Cap.ROUND);
        p.setTypeface(Typeface.MONOSPACE);
    }

    private static int mix(int a, int b, float k) {
        int r = (int) (((a >> 16) & 255) * (1 - k) + ((b >> 16) & 255) * k);
        int g = (int) (((a >> 8) & 255) * (1 - k) + ((b >> 8) & 255) * k);
        int bl = (int) ((a & 255) * (1 - k) + (b & 255) * k);
        return (r << 16) | (g << 8) | bl;
    }

    /** 0..1 arası konum için dönen üç renkli geçiş: durum rengi, mor, pembe. */
    private static int hue(int base, float k) {
        k = (k % 1 + 1) % 1 * 3;
        return k < 1 ? mix(base, VIOLET, k) : k < 2 ? mix(VIOLET, PINK, k - 1) : mix(PINK, base, k - 2);
    }

    private void line(Canvas c, float x1, float y1, float x2, float y2, float width, int rgb, int alpha) {
        p.setStyle(Paint.Style.STROKE);
        p.setStrokeWidth(width);
        p.setColor((alpha << 24) | rgb);
        c.drawLine(x1, y1, x2, y2, p);
    }

    private void dot(Canvas c, float x, float y, float r, int rgb, int alpha) {
        p.setStyle(Paint.Style.FILL);
        p.setColor((alpha << 24) | rgb);
        c.drawCircle(x, y, r, p);
    }

    /** Eğik bir yörünge üzerindeki noktanın ekrandaki yeri ve derinliği. */
    private void orbit(float angle, float tilt, float turn, float r, float cx, float cy) {
        float x = (float) Math.cos(angle) * r, y = (float) Math.sin(angle) * r;
        float flat = y * (float) Math.cos(tilt), z = y * (float) Math.sin(tilt);
        float ct = (float) Math.cos(turn), st = (float) Math.sin(turn);
        float near = 1 + z / (r * 3.2f);
        point[0] = cx + (x * ct - flat * st) * near;
        point[1] = cy + (x * st + flat * ct) * near;
        point[2] = near;
    }

    /** labels: saat, pil, durum, yer. t: saniye, loud: 0..1. */
    void draw(Canvas c, float w, float h, float t, int rgb, float loud, String[] labels) {
        float cx = w / 2, cy = h * .38f, r = w * .355f, u = w / 400;

        // Altıgen şok dalgaları
        for (int wave = 0; wave < 2; wave++) {
            float k = (t * .33f + wave * .5f) % 1;
            float size = r * (.95f + .5f * k), turn = t * .25f + wave;
            int color = hue(rgb, k + t * .05f);
            for (int i = 0; i < 6; i++) {
                float a = turn + i * 1.0472f, b = a + 1.0472f;
                line(c, cx + (float) Math.cos(a) * size, cy + (float) Math.sin(a) * size,
                        cx + (float) Math.cos(b) * size, cy + (float) Math.sin(b) * size,
                        1.6f * u, color, (int) (150 * (1 - k)));
            }
        }

        // Dairesel ses tayfı
        for (int i = 0; i < BARS; i++) {
            float beat = Math.abs((float) (Math.sin(t * 2.6f + i * .52f) * Math.sin(t * 1.7f - i * .21f)));
            float length = w * (.008f + beat * (.028f + .075f * loud));
            int color = hue(rgb, i / (float) BARS - t * .12f);
            float x1 = cx + cos[i] * r, y1 = cy + sin[i] * r;
            float x2 = cx + cos[i] * (r + length), y2 = cy + sin[i] * (r + length);
            line(c, x1, y1, x2, y2, 6.5f * u, color, 45);
            line(c, x1, y1, x2, y2, 2.4f * u, color, 235);
        }

        // Üç eğik yörüngede kuyruklu ışıklar
        for (int o = 0; o < 3; o++) {
            float tilt = 1.15f + .12f * o, turn = o * 1.047f + t * (o == 1 ? -.18f : .14f);
            float head = t * (1.5f + .35f * o) + o * 2.1f, radius = w * (.43f + .018f * o);
            int color = hue(rgb, o / 3f + t * .08f);
            orbit(head, tilt, turn, radius, cx, cy);
            float px = point[0], py = point[1];
            for (int i = 1; i <= TAIL; i++) {
                orbit(head - i * .11f, tilt, turn, radius, cx, cy);
                float fade = 1 - i / (float) (TAIL + 1);
                line(c, px, py, point[0], point[1], 5 * u * fade * point[2], color, (int) (230 * fade));
                px = point[0];
                py = point[1];
            }
            orbit(head, tilt, turn, radius, cx, cy);
            float size = 4.5f * u * point[2] * point[2];
            dot(c, point[0], point[1], size * 3.2f, color, 35);
            dot(c, point[0], point[1], size * 1.8f, color, 90);
            dot(c, point[0], point[1], size, 0xFFFFFF, 255);
        }

        // Cam bilgi kapsülü: durum ve altında saat, pil, konum
        float top = h * .128f, high = w * .12f, half = w * .36f;
        box.set(cx - half, top, cx + half, top + high);
        p.setStyle(Paint.Style.FILL);
        p.setColor(0x99060A18);
        c.drawRoundRect(box, high / 2, high / 2, p);
        p.setStyle(Paint.Style.STROKE);
        p.setStrokeWidth(1.6f * u);
        p.setColor(0xDD000000 | hue(rgb, t * .15f));
        c.drawRoundRect(box, high / 2, high / 2, p);

        float pulse = .5f + .5f * (float) Math.sin(t * 4);
        for (int side = -1; side <= 1; side += 2) {
            float x = cx + side * (half - high * .5f);
            dot(c, x, top + high / 2, high * (.14f + .1f * pulse), hue(rgb, t * .15f), 70);
            dot(c, x, top + high / 2, high * .1f, 0xFFFFFF, 230);
        }
        p.setStyle(Paint.Style.FILL);
        p.setTextAlign(Paint.Align.CENTER);
        p.setTextSize(w * .045f);
        p.setFakeBoldText(true);
        p.setColor(0xFFFFFFFF);
        c.drawText(labels[2], cx, top + high * .47f, p);
        p.setFakeBoldText(false);
        p.setTextSize(w * .027f);
        p.setColor(0xFF000000 | mix(rgb, 0xFFFFFF, .45f));
        c.drawText(labels[0] + "  ◆  %" + labels[1].replace("%", "") + "  ◆  " + labels[3], cx, top + high * .84f, p);
    }
}
