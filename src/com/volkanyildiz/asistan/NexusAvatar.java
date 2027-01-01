package com.volkanyildiz.asistan;

import android.graphics.*;
import android.graphics.drawable.Drawable;

/** Kullanıcının baş harfi, mavi-mor halka içinde. */
final class NexusAvatar extends Drawable {
    private final Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final String letter;

    NexusAvatar(String name) { letter = name.trim().isEmpty() ? "?" : name.trim().substring(0, 1).toUpperCase(new java.util.Locale("tr", "TR")); }

    @Override public void draw(Canvas c) {
        Rect b = getBounds();
        float r = Math.min(b.width(), b.height()) / 2f, x = b.exactCenterX(), y = b.exactCenterY();
        p.setColor(0xFFFFFFFF);
        p.setShader(new LinearGradient(b.left, b.top, b.right, b.bottom, 0xFF000000 | FxDraw.TEAL, 0xFF000000 | FxDraw.VIOLET, Shader.TileMode.CLAMP));
        c.drawCircle(x, y, r, p);
        p.setShader(null);
        p.setColor(0xFF0C1136);
        c.drawCircle(x, y, r * .88f, p);
        p.setColor(0xFFFFFFFF);
        p.setTypeface(FxDraw.SANS_BOLD);
        p.setTextAlign(Paint.Align.CENTER);
        p.setTextSize(r * .95f);
        c.drawText(letter, x, y + r * .34f, p);
    }

    @Override public int getIntrinsicWidth() { return Nexus.dp(36); }
    @Override public int getIntrinsicHeight() { return Nexus.dp(36); }
    @Override public void setAlpha(int a) { }
    @Override public void setColorFilter(ColorFilter f) { }
    @Override public int getOpacity() { return PixelFormat.TRANSLUCENT; }
}
