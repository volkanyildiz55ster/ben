package com.volkanyildiz.asistan;

import android.animation.ValueAnimator;
import android.graphics.*;
import android.graphics.drawable.Drawable;
import android.view.View;

/** Cam yüzey: saydam geçiş, üstte ince yansıma, mavi-mor kenar. Üzerine gelince, basınca ve seçilince yumuşakça aydınlanır. */
final class NexusGlass extends Drawable {
    static final int PANEL = 0, CARD = 1, BUTTON = 2, ROW = 3, SOLID = 4, SHEET = 5, VIVID = 6;
    private final Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final RectF box = new RectF();
    private final Path clip = new Path();
    private final int kind;
    private final float radius;
    private Shader fill, edge, hot, gloss;
    private float light;
    private int alpha = 255;
    private ValueAnimator animator;

    NexusGlass(float radius, int kind) {
        this.radius = radius;
        this.kind = kind;
    }

    @Override protected void onBoundsChange(Rect b) {
        int a = FxDraw.TEAL, v = FxDraw.VIOLET, base = FxSkin.panel & 0x00FFFFFF;
        float l = b.left, t = b.top, r = b.right, e = b.bottom;
        int strong = Access.contrast ? 0xFF : FxSkin.image ? 0xE0 : kind == SHEET || dense ? 0xF5 : kind == PANEL ? 0xB0 : 0x94;
        fill = new LinearGradient(l, t, r, e, new int[]{(strong << 24) | FxDraw.mix(base, v, kind == SHEET ? .1f : .13f), (strong << 24) | base,
                (strong << 24) | FxDraw.mix(base, a, .1f)}, null, Shader.TileMode.CLAMP);
        edge = new LinearGradient(l, t, r, e, new int[]{0xB0000000 | FxDraw.mix(v, 0xFFFFFF, .25f), 0x3C000000 | a, 0x30000000 | v,
                0xA0000000 | FxDraw.mix(a, 0xFFFFFF, .2f)}, new float[]{0, .38f, .66f, 1}, Shader.TileMode.CLAMP);
        if (kind == VIVID) { // sesli asistan kartı: mor ağırlıklı, kenarı parlak
            fill = new LinearGradient(l, t, r, e, new int[]{(strong << 24) | FxDraw.mix(base, v, .34f), (strong << 24) | FxDraw.mix(base, v, .16f),
                    (strong << 24) | FxDraw.mix(base, a, .24f)}, null, Shader.TileMode.CLAMP);
            edge = new LinearGradient(l, t, r, e, new int[]{0xFF000000 | FxDraw.mix(v, 0xFFFFFF, .2f), 0xB0000000 | v, 0xFF000000 | FxDraw.mix(a, 0x35DEFF, .4f)},
                    null, Shader.TileMode.CLAMP);
        }
        hot = new LinearGradient(l, t, r, e, new int[]{0xFF000000 | FxDraw.mix(v, 0x12082E, .18f), 0xFF000000 | FxDraw.mix(FxDraw.mix(v, a, .5f), 0x12082E, .3f),
                0xFF000000 | FxDraw.mix(a, 0x060A2A, .12f)}, null, Shader.TileMode.CLAMP);
        gloss = new LinearGradient(0, t, 0, t + Math.min(e - t, Nexus.dp(46)), 0x1CFFFFFF, 0x00FFFFFF, Shader.TileMode.CLAMP);
    }

    private boolean dense;

    /** İçeriğin üstüne açılan panel, arkasındaki yazılar karışmasın diye neredeyse saydamsızdır. */
    static void dense(View v, boolean on) {
        NexusGlass g = (NexusGlass) v.getBackground();
        if (g.dense == on) return;
        g.dense = on;
        g.onBoundsChange(g.getBounds());
        g.invalidateSelf();
    }

    @Override public boolean isStateful() { return kind != PANEL && kind != SHEET; }

    @Override protected boolean onStateChange(int[] state) {
        float target = 0;
        for (int s : state) {
            if (s == android.R.attr.state_selected) target = Math.max(target, .8f);
            if (s == android.R.attr.state_hovered || s == android.R.attr.state_focused) target = Math.max(target, .5f);
            if (s == android.R.attr.state_pressed) target = 1;
        }
        if (target == light && animator == null) return false;
        if (animator != null) animator.cancel();
        if (Access.still) { light = target; invalidateSelf(); return true; }
        animator = ValueAnimator.ofFloat(light, target);
        animator.setDuration(target > light ? 120 : 280);
        animator.addUpdateListener(new ValueAnimator.AnimatorUpdateListener() {
            public void onAnimationUpdate(ValueAnimator a) {
                light = (Float) a.getAnimatedValue();
                invalidateSelf();
            }
        });
        animator.start();
        return true;
    }

    private void paint(Canvas c, Shader s, float a, float r) {
        p.setColor(0xFFFFFFFF);
        p.setShader(s);
        p.setAlpha((int) (a * alpha));
        c.drawRoundRect(box, r, r, p);
    }

    @Override public void draw(Canvas c) {
        if (fill == null) return;
        Rect b = getBounds();
        float d = Nexus.dp(1), r = Math.min(Nexus.dp(radius), Math.min(b.width(), b.height()) / 2f);
        box.set(b.left + d / 2, b.top + d / 2, b.right - d / 2, b.bottom - d / 2);
        p.setStyle(Paint.Style.FILL);
        if (kind == SOLID) paint(c, hot, .82f + .18f * light, r);
        else if (kind != ROW) paint(c, fill, 1, r);
        if (kind != SOLID && light > 0) paint(c, hot, light * (kind == ROW ? .5f : .55f), r);
        if (kind != ROW && kind != BUTTON) paint(c, gloss, 1, r);
        if (kind == ROW && light < .02f) return;
        p.setStyle(Paint.Style.STROKE);
        if (FxLevel.softGlow() && (light > 0 || kind == SOLID || kind == VIVID)) {
            p.setStrokeWidth(d * 4);
            box.inset(d * 2, d * 2);
            paint(c, edge, kind == SOLID ? .4f : kind == VIVID ? .3f + .3f * light : .5f * light, r - d * 2);
            box.inset(-d * 2, -d * 2);
        }
        p.setStrokeWidth(d * 1.1f);
        paint(c, edge, kind == ROW ? light : kind == BUTTON ? .55f + .45f * light : .8f + .2f * light, r);
        p.setShader(null);
    }

    @Override public void setAlpha(int a) { alpha = a; invalidateSelf(); }
    @Override public void setColorFilter(ColorFilter f) { p.setColorFilter(f); }
    @Override public int getOpacity() { return PixelFormat.TRANSLUCENT; }
    @Override public void getOutline(Outline o) {
        o.setRoundRect(getBounds(), Math.min(Nexus.dp(radius), Math.min(getBounds().width(), getBounds().height()) / 2f));
        o.setAlpha(0);
    }
}
