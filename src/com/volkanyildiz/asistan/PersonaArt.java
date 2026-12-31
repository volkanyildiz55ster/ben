package com.volkanyildiz.asistan;

import android.graphics.*;

/** Atlas, Bekçi ve Titan'ın özgün hareketli görünümleri. Hem ark çekirdeği hem tanıtım animasyonu kullanır. */
final class PersonaArt {
    private final Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Path hex = new Path();
    private final RectF box = new RectF();

    /** 0: model özel görünümü yok. */
    static int style(int persona) { return persona >= Persona.ATLAS && persona <= Persona.TITAN ? persona - Persona.ATLAS + 1 : 0; }

    /** @param ms geçen süre; @param grow açılış için 0..1 */
    void draw(Canvas c, int style, int color, float cx, float cy, float r, long ms, float grow) {
        if (grow <= 0) return;
        float t = ms / 1000f;
        c.save();
        c.scale(grow, grow, cx, cy);
        p.setStyle(Paint.Style.STROKE);
        p.setColor(color);
        if (style == 1) atlas(c, cx, cy, r, t);
        else if (style == 2) guard(c, cx, cy, r, t);
        else titan(c, cx, cy, r, t);
        p.setStyle(Paint.Style.FILL);
        p.setColor(color);
        p.setAlpha(230);
        c.drawCircle(cx, cy, r * (.26f + .02f * (float) Math.sin(t * 3)), p);
        p.setColor(0xFF07080F);
        p.setTextAlign(Paint.Align.CENTER);
        p.setTypeface(Typeface.DEFAULT_BOLD);
        p.setTextSize(r * .28f);
        c.drawText(style == 1 ? "A" : style == 2 ? "B" : "T", cx, cy + r * .1f, p);
        c.restore();
    }

    /** Atlas: ince eş merkezli daireler ve yörüngedeki noktalar. */
    private void atlas(Canvas c, float cx, float cy, float r, float t) {
        for (int i = 0; i < 3; i++) {
            float rr = r * (.48f + i * .22f);
            p.setStyle(Paint.Style.STROKE);
            p.setStrokeWidth(r * .012f);
            p.setAlpha(130);
            c.drawCircle(cx, cy, rr, p);
            p.setStyle(Paint.Style.FILL);
            p.setAlpha(255);
            for (int k = 0; k <= i; k++) {
                double a = t * (1.1 - i * .3) + k * Math.PI * 2 / (i + 1);
                c.drawCircle(cx + rr * (float) Math.cos(a), cy + rr * (float) Math.sin(a), r * .045f, p);
            }
        }
    }

    /** Bekçi: iç içe altıgenler ve tarama ışını. */
    private void guard(Canvas c, float cx, float cy, float r, float t) {
        for (int i = 0; i < 3; i++) {
            float rr = r * (.96f - i * .22f);
            hex.reset();
            for (int k = 0; k < 6; k++) {
                double a = k * Math.PI / 3 + (i == 1 ? -t * .5 : t * .25);
                float x = cx + rr * (float) Math.cos(a), y = cy + rr * (float) Math.sin(a);
                if (k == 0) hex.moveTo(x, y); else hex.lineTo(x, y);
            }
            hex.close();
            p.setStrokeWidth(r * (.05f - i * .012f));
            p.setAlpha(220 - i * 40);
            c.drawPath(hex, p);
        }
        p.setStyle(Paint.Style.FILL);
        box.set(cx - r * .9f, cy - r * .9f, cx + r * .9f, cy + r * .9f);
        for (int i = 0; i < 6; i++) {
            p.setAlpha(70 - i * 11);
            c.drawArc(box, (t * 110) % 360 - i * 8, 8, true, p);
        }
    }

    /** Titan: üç eğik yörünge, parçacıklar ve dış çentikler. */
    private void titan(Canvas c, float cx, float cy, float r, float t) {
        for (int i = 0; i < 3; i++) {
            c.save();
            c.rotate(i * 60 + t * 25, cx, cy);
            box.set(cx - r * .95f, cy - r * .36f, cx + r * .95f, cy + r * .36f);
            p.setStyle(Paint.Style.STROKE);
            p.setStrokeWidth(r * .022f);
            p.setAlpha(190);
            c.drawOval(box, p);
            double a = t * (2.2 + i * .5) + i * 2;
            p.setStyle(Paint.Style.FILL);
            p.setAlpha(255);
            c.drawCircle(cx + r * .95f * (float) Math.cos(a), cy + r * .36f * (float) Math.sin(a), r * .06f, p);
            c.restore();
        }
        p.setStyle(Paint.Style.STROKE);
        p.setStrokeWidth(r * .016f);
        for (int i = 0; i < 36; i++) {
            c.save();
            c.rotate(i * 10 - t * 14, cx, cy);
            p.setAlpha(i % 3 == 0 ? 220 : 90);
            c.drawLine(cx, cy - r, cx, cy - r * (i % 3 == 0 ? .86f : .93f), p);
            c.restore();
        }
    }
}
