package com.volkanyildiz.asistan;

import android.graphics.*;
import android.graphics.drawable.Drawable;

/** Alt ekranların zemini: temanın renginde koyu gökyüzü, iki yumuşak ışık ve seyrek yıldızlar. Hareketsizdir. */
final class NexusBackdrop extends Drawable {
    private final Theme theme;
    private final Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);

    NexusBackdrop(Theme theme) { this.theme = theme; }

    @Override public void draw(Canvas c) {
        Rect b = getBounds();
        float w = b.width(), h = b.height(), u = Math.max(w, h);
        c.drawColor(theme.background);
        if (theme.light || w <= 0) return;
        glow(c, w * .05f, h * .06f, u * .5f, theme.glow, 52);
        glow(c, w, h * .42f, u * .42f, theme.accent, 34);
        for (int i = 1; i < 46; i++) {
            p.setColor(FxDraw.argb(26 + i * 37 % 60, 0xFFFFFF));
            c.drawCircle(FxDraw.frac(i * .7548777f) * w, FxDraw.frac(i * .5698403f) * h, Nexus.dp(1) * (.4f + i % 3 * .25f), p);
        }
    }

    private void glow(Canvas c, float x, float y, float r, int color, int alpha) {
        p.setShader(new RadialGradient(x, y, r, FxDraw.argb(alpha, color & 0xFFFFFF), color & 0xFFFFFF, Shader.TileMode.CLAMP));
        c.drawCircle(x, y, r, p);
        p.setShader(null);
    }

    @Override public void setAlpha(int a) { }
    @Override public void setColorFilter(ColorFilter f) { }
    @Override public int getOpacity() { return PixelFormat.OPAQUE; }
}
