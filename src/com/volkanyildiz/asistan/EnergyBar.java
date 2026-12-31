package com.volkanyildiz.asistan;

import android.animation.ValueAnimator;
import android.content.Context;
import android.graphics.*;
import android.view.View;

/** Core Energy: gerçek pil yüzdesi; değer değişince dolum animasyonu oynar. */
final class EnergyBar extends View {
    private final Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint add = FxDraw.additive();
    private final Path path = new Path();
    private LinearGradient shade;
    private ValueAnimator fill;
    private float shown;
    private int target = -1, written = -1;
    private String label = "";

    EnergyBar(Context c) {
        super(c);
        setContentDescription("Core Energy, pil");
    }

    @Override protected void onSizeChanged(int w, int h, int oldW, int oldH) {
        shade = new LinearGradient(0, 0, w, 0, 0xFF000000 | FxDraw.TEAL, 0xFF000000 | FxDraw.FUCHSIA, Shader.TileMode.CLAMP);
    }

    /** level: pil yüzdesi. animate false ise doğrudan gösterilir. */
    void level(int level, boolean animate) {
        if (level == target) return;
        target = level;
        stop();
        if (!animate) { shown = level; invalidate(); return; }
        fill = ValueAnimator.ofFloat(shown, level);
        fill.setDuration(1100);
        fill.addUpdateListener(new ValueAnimator.AnimatorUpdateListener() {
            public void onAnimationUpdate(ValueAnimator a) {
                shown = (Float) a.getAnimatedValue();
                invalidate();
            }
        });
        fill.start();
    }

    void stop() {
        if (fill != null) fill.cancel();
        fill = null;
    }

    /** Uygulamaya dönünce yarım kalan dolum tamamlanır. */
    void settle() {
        if (target >= 0) shown = target;
        invalidate();
    }

    @Override protected void onDraw(Canvas c) {
        float w = getWidth(), h = getHeight(), cut = h * .4f;
        if (w <= 0 || h <= 0) return;
        path.rewind();
        path.moveTo(cut, 1);
        path.lineTo(w - cut, 1);
        path.lineTo(w - 1, h / 2);
        path.lineTo(w - cut, h - 1);
        path.lineTo(cut, h - 1);
        path.lineTo(1, h / 2);
        path.close();
        p.setStyle(Paint.Style.FILL);
        p.setColor(FxSkin.panel);
        c.drawPath(path, p);
        add.setStyle(Paint.Style.STROKE);
        add.setStrokeWidth(h * .035f);
        add.setColor(FxDraw.argb(200, FxDraw.TEAL));
        c.drawPath(path, add);
        p.setTextAlign(Paint.Align.CENTER);
        p.setTypeface(FxDraw.MONO_BOLD);
        p.setTextSize(h * .32f);
        p.setColor(0xFF000000 | FxDraw.ICE);
        if (Math.round(shown) != written) {
            written = Math.round(shown);
            label = "CORE ENERGY  %" + written;
        }
        if (FxSkin.skin == FxSkin.RETRO) {
            float pixel = Math.min(h * .04f, w * .8f / (label.length() * 6));
            FxRetro.text(c, p, label, (w - FxRetro.width(label, pixel)) / 2, h * .45f, pixel);
        } else c.drawText(label, w / 2, h * .43f, p);
        float start = cut * 1.2f, step = (w - cut * 2.4f) / 16;
        add.setStyle(Paint.Style.FILL);
        add.setShader(shade);
        for (int i = 0; i < 16; i++) {
            boolean on = i < Math.round(shown * .16f);
            add.setAlpha((int) (255 * (on ? .75f + .25f * FxDraw.sin(FxState.t * 3 - i * .45f) : .16f)));
            float x = start + i * step;
            c.drawRect(x, h * .58f, x + step * .7f, h * .82f, add);
        }
        add.setShader(null);
    }
}
