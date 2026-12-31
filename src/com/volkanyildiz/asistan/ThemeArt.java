package com.volkanyildiz.asistan;

import android.graphics.Canvas;
import android.graphics.LinearGradient;
import android.graphics.Paint;
import android.graphics.RadialGradient;
import android.graphics.RectF;
import android.graphics.Shader;

/** Tema kartının hareketli 3 boyutlu sahnesi: derinlikli zemin, küre ve yörünge halkaları. */
final class ThemeArt {
    private final Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final RectF box = new RectF();

    void draw(Canvas c, Theme theme, float w, float h, float t) {
        int rgb = theme.accent & 0x00FFFFFF;
        float corner = w * .1f, cx = w / 2, cy = h * .34f, r = w * .19f, horizon = h * .56f;
        box.set(0, 0, w, h);
        p.setStyle(Paint.Style.FILL);
        p.setShader(new LinearGradient(0, 0, 0, h, new int[]{theme.background, theme.card, theme.background},
                null, Shader.TileMode.CLAMP));
        c.drawRoundRect(box, corner, corner, p);
        p.setShader(null);

        // Sana doğru akan perspektif zemin
        p.setStrokeWidth(w * .006f);
        for (int i = 0; i < 7; i++) {
            float k = (t * .25f + i / 7f) % 1, y = horizon + (h * .88f - horizon) * k * k;
            p.setColor(((int) (30 + 150 * k) << 24) | rgb);
            c.drawLine(w * .06f, y, w * .94f, y, p);
        }
        p.setColor(0x55000000 | rgb);
        for (int i = -4; i <= 4; i++) c.drawLine(cx + i * w * .045f, horizon, cx + i * w * .105f, h * .88f, p);

        float bob = (float) Math.sin(t * 1.7f) * r * .14f, y = cy + bob;
        glow(c, cx, horizon + r * .45f, r * (1.5f - .1f * (bob / r)), .22f, 0x88000000 | rgb);
        glow(c, cx, y, r * 2.2f, 1, 0x66000000 | rgb);

        // Arka halka yarıları, küre, sonra ön yarılar
        rings(c, cx, y, r, t, rgb, false);
        p.setStyle(Paint.Style.FILL);
        p.setShader(new RadialGradient(cx - r * .35f, y - r * .4f, r * 1.55f,
                new int[]{0xFFFFFFFF, theme.accent, mix(theme.accent, 0xFF000000, .78f)},
                new float[]{0, .38f, 1}, Shader.TileMode.CLAMP));
        c.drawCircle(cx, y, r, p);
        p.setShader(null);
        glow(c, cx - r * .38f, y - r * .42f, r * .34f, .75f, 0xEEFFFFFF);
        rings(c, cx, y, r, t, rgb, true);

        // Yükselen ışık tanecikleri
        for (int i = 0; i < 14; i++) {
            float k = (t * (.08f + (i % 4) * .025f) + i * .173f) % 1;
            p.setColor(((int) (220 * Math.sin(k * Math.PI)) << 24) | rgb);
            c.drawCircle(w * (.1f + .8f * ((i * .618f) % 1)), h * .72f - k * h * .65f, w * (.006f + (i % 3) * .003f), p);
        }

        p.setStyle(Paint.Style.STROKE);
        p.setStrokeWidth(w * .012f);
        p.setShader(new LinearGradient(0, 0, w, h, new int[]{theme.accent, rgb, theme.accent}, null, Shader.TileMode.CLAMP));
        box.set(w * .006f, w * .006f, w - w * .006f, h - w * .006f);
        c.drawRoundRect(box, corner, corner, p);
        p.setShader(null);
        p.setStyle(Paint.Style.FILL);
    }

    private void rings(Canvas c, float cx, float cy, float r, float t, int rgb, boolean front) {
        for (int i = 0; i < 2; i++) {
            float tilt = (i == 0 ? -22 : 32) + (float) Math.sin(t * .7f + i * 2) * 14;
            float rx = r * (1.55f + i * .25f), ry = rx * .3f;
            c.save();
            c.rotate(tilt, cx, cy);
            p.setStyle(Paint.Style.STROKE);
            p.setStrokeWidth(r * (front ? .09f : .05f));
            p.setColor(((front ? 235 : 90) << 24) | rgb);
            box.set(cx - rx, cy - ry, cx + rx, cy + ry);
            c.drawArc(box, front ? 0 : 180, 180, false, p);
            double a = t * (1.5f + i * .6f) + i * 3;
            if (Math.sin(a) > 0 == front) {
                float x = cx + (float) Math.cos(a) * rx, y = cy + (float) Math.sin(a) * ry;
                glow(c, x, y, r * .3f, 1, 0xCC000000 | rgb);
                p.setStyle(Paint.Style.FILL);
                p.setColor(0xFFFFFFFF);
                c.drawCircle(x, y, r * .09f, p);
            }
            c.restore();
        }
    }

    private void glow(Canvas c, float x, float y, float r, float flat, int color) {
        c.save();
        c.translate(x, y);
        c.scale(1, flat);
        p.setStyle(Paint.Style.FILL);
        p.setShader(new RadialGradient(0, 0, r, color, color & 0x00FFFFFF, Shader.TileMode.CLAMP));
        c.drawCircle(0, 0, r, p);
        p.setShader(null);
        c.restore();
    }

    private static int mix(int a, int b, float k) {
        int out = 0xFF000000;
        for (int s = 0; s <= 16; s += 8) out |= (int) (((a >> s) & 255) * (1 - k) + ((b >> s) & 255) * k) << s;
        return out;
    }
}
