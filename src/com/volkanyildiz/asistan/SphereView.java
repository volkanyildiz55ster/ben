package com.volkanyildiz.asistan;

import android.animation.ValueAnimator;
import android.content.Context;
import android.graphics.*;
import android.view.View;

/**
 * Ana ekranın ortasındaki ses küresi: parçacıklar sesle dalgalanır, düşünürken hızla döner.
 * Sürükleyince döner, dokununca mikrofon açılır.
 */
final class SphereView extends View {
    private static final int HUES = 6, DEPTHS = 4;
    private final Paint add = FxDraw.additive();
    private final Paint plain = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final RectF around = new RectF();
    private final FxRings rings = new FxRings();
    private final float d;
    /** Birim küre üzerindeki noktalar ve çizimde kullanılan renk/derinlik kümeleri. */
    private float[] ball = {};
    private final float[][] bucket = new float[HUES * DEPTHS][];
    private final int[] filled = new int[HUES * DEPTHS];
    private float cx, cy, r, spinX, spinY, born = -9, amber;
    private ValueAnimator glide;
    /** Asistan durumu değişince çağrılır. */
    Runnable changed;

    SphereView(Context c) {
        super(c);
        d = c.getResources().getDisplayMetrics().density;
    }

    /** Kürenin sahnedeki yeri ve yarıçapı (piksel); ilk yerleşimden sonra yeni yerine süzülür. */
    void place(final float x, final float y, final float radius) {
        if (glide != null) glide.cancel();
        if (r == 0) {
            cx = x;
            cy = y;
            r = radius;
            invalidate();
            return;
        }
        final float x0 = cx, y0 = cy, r0 = r;
        glide = ValueAnimator.ofFloat(0, 1);
        glide.setDuration(320);
        glide.addUpdateListener(new ValueAnimator.AnimatorUpdateListener() {
            public void onAnimationUpdate(ValueAnimator a) {
                float k = (Float) a.getAnimatedValue();
                cx = x0 + (x - x0) * k;
                cy = y0 + (y - y0) * k;
                r = r0 + (radius - r0) * k;
                invalidate();
            }
        });
        glide.start();
    }

    void setState(int s) {
        boolean differs = FxState.state != s;
        if (s == FxState.SPEAKING && differs) rings.pulse();
        FxState.state = s;
        FxSound.sync();
        invalidate();
        if (differs && changed != null) changed.run();
    }

    /** Yanıt geldiğinde (ses kapalı olsa da) halka yayar. */
    void answered() { rings.pulse(); }

    /** Açılışta parçacıklar dışarıdan toplanarak küreyi kurar. */
    void arrive() { born = FxState.t; }

    void drag(float dx, float dy, boolean down) {
        spinX += dx;
        spinY = Math.max(-1, Math.min(1, spinY + dy));
        invalidate();
    }

    void burst(float x, float y) {
        rings.burst(x, y);
        invalidate();
    }

    private void fill(int n) {
        ball = new float[n * 3];
        for (int i = 0; i < n; i++) {
            double y = 1 - 2 * (i + .5) / n, ring = Math.sqrt(1 - y * y), a = i * 2.399963;
            ball[i * 3] = (float) (ring * Math.cos(a));
            ball[i * 3 + 1] = (float) y;
            ball[i * 3 + 2] = (float) (ring * Math.sin(a));
        }
        for (int i = 0; i < bucket.length; i++) bucket[i] = new float[n * 2];
    }

    /** Odak sayacı: çevrede dolan halka, ortada kalan süre. */
    private void focus(Canvas c) {
        float out = Math.min(r * 1.24f, Math.min(Math.min(cx, getWidth() - cx), Math.min(cy, getHeight() - cy)) - 5 * d);
        float part = (System.currentTimeMillis() - Focus.start) / (float) Math.max(1, Focus.end - Focus.start);
        int rgb = Focus.rest ? FxDraw.TEAL : FxDraw.FUCHSIA;
        plain.setStyle(Paint.Style.STROKE);
        plain.setStrokeCap(Paint.Cap.ROUND);
        plain.setStrokeWidth(5 * d);
        plain.setColor(FxDraw.argb(45, FxDraw.ICE));
        c.drawCircle(cx, cy, out, plain);
        plain.setColor(0xFF000000 | rgb);
        around.set(cx - out, cy - out, cx + out, cy + out);
        c.drawArc(around, -90, 360 * Math.max(0, Math.min(1, part)), false, plain);
        plain.setStyle(Paint.Style.FILL);
        plain.setTextAlign(Paint.Align.CENTER);
        plain.setTypeface(FxDraw.SANS_BOLD);
        plain.setTextSize(r * .42f);
        plain.setColor(0xFFFFFFFF);
        plain.setShadowLayer(r * .16f, 0, 0, 0xFF05030F);
        c.drawText(Focus.left(), cx, cy + r * .1f, plain);
        plain.setTypeface(FxDraw.SANS);
        plain.setTextSize(r * .15f);
        c.drawText(Focus.rest ? "Mola" : "Odak", cx, cy + r * .34f, plain);
        plain.clearShadowLayer();
    }

    @Override protected void onDraw(Canvas c) {
        if (r <= 0) return;
        int n = FxLevel.level == 0 ? 700 : FxLevel.level == 1 ? 1700 : 2600;
        if (ball.length != n * 3) fill(n);
        float loud = FxState.loud, phase = FxState.phase, age = (FxState.t - born) / 1.2f;
        float far = age < 0 || age >= 1 ? 0 : (1 - age) * (1 - age) * (1 - age);
        boolean seeking = FxState.state == FxState.THINKING || FxState.state == FxState.LOCATING;
        amber += ((seeking ? .55f : 0) - amber) * .08f;

        float glow = r * 1.65f;
        FxDraw.light(c, add, 2, cx, cy, glow, glow, 62 + 60 * loud);
        FxDraw.light(c, add, 1, cx, cy, r * 1.1f, r * 1.1f, 38 + 40 * loud);
        rings.draw(c, add, cx, cy, r, d);

        float leanX = Access.still ? 0 : Math.max(-1, Math.min(1, FxState.tiltX)) * .25f;
        float leanY = Access.still ? 0 : Math.max(-1, Math.min(1, FxState.tiltY)) * .2f;
        float yaw = phase * .16f + spinX + leanX, pitch = .5f + spinY + leanY;
        float ys = FxDraw.sin(yaw), yc = FxDraw.cos(yaw), ps = FxDraw.sin(pitch), pc = FxDraw.cos(pitch);
        float amp = .06f + .075f * loud, size = r * (1 + .06f * loud + 1.2f * far);
        float a1 = phase * .9f, a2 = phase * .7f, a3 = phase * 1.3f;
        java.util.Arrays.fill(filled, 0);
        for (int i = 0; i < n; i++) {
            float x = ball[i * 3], y = ball[i * 3 + 1], z = ball[i * 3 + 2];
            float wave = FxDraw.sin(5 * x + 2.2f * y + a1) + .77f * FxDraw.sin(7 * y - 3 * z + a2) + .45f * FxDraw.sin(11 * z + 6 * x - a3);
            float k = 1 + amp * wave;
            float rx = x * yc + z * ys, rz = z * yc - x * ys;
            float ry = y * pc - rz * ps, depth = y * ps + rz * pc;
            float scale = size * k / (1 - .22f * depth * k);
            // Soldan sağa turkuaz, mor, pembe; kabaran yerler pembeye kayar
            int hue = (int) ((.5f + .42f * rx + .07f * wave) * HUES), near = (int) ((depth + 1) * .5f * DEPTHS);
            int b = Math.max(0, Math.min(HUES - 1, hue)) * DEPTHS + Math.max(0, Math.min(DEPTHS - 1, near));
            float[] out = bucket[b];
            int at = filled[b];
            out[at] = cx + rx * scale;
            out[at + 1] = cy + ry * scale;
            filled[b] = at + 2;
        }
        float dot = r / 132 * (float) Math.sqrt(2600f / n);
        add.setStyle(Paint.Style.STROKE);
        add.setStrokeCap(FxSkin.skin == FxSkin.RETRO ? Paint.Cap.SQUARE : Paint.Cap.ROUND);
        for (int h = 0; h < HUES; h++) {
            float k = h / (HUES - 1f) * 2;
            int rgb = k < 1 ? FxDraw.mix(FxDraw.TEAL, FxDraw.VIOLET, k) : FxDraw.mix(FxDraw.VIOLET, FxDraw.FUCHSIA, k - 1);
            if (amber > .01f) rgb = FxDraw.mix(rgb, 0xFFC857, amber);
            for (int z = 0; z < DEPTHS; z++) {
                float f = (z + .5f) / DEPTHS;
                add.setStrokeWidth(dot * (1.1f + 2.5f * f * f));
                add.setColor(FxDraw.argb((40 + 215 * f * f) * (1 - far), rgb));
                c.drawPoints(bucket[h * DEPTHS + z], 0, filled[h * DEPTHS + z], add);
            }
        }
        if (Focus.running()) focus(c);
        // Çevrede ağır ağır dönen toz
        add.setStrokeWidth(1.5f * d);
        for (int i = 0, dust = FxLevel.dust() * 2; i < dust; i++) {
            float a = i * 2.4f + phase * .05f, out = r * (1.25f + .45f * FxDraw.frac(i * .618f));
            add.setColor(FxDraw.argb(50 + 110 * FxDraw.frac(i * .37f), FxDraw.ICE));
            c.drawPoint(cx + FxDraw.cos(a) * out, cy + FxDraw.sin(a) * out, add);
        }
        add.setStrokeCap(Paint.Cap.BUTT);
    }
}
