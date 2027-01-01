package com.volkanyildiz.asistan;

import android.content.Context;
import android.graphics.*;
import android.view.View;

/** HUD düğmesi: sol menü satırı, hızlı işlem kartı veya alt menü öğesi. */
final class HudButton extends View {
    static final int RAIL = 0, CARD = 1, NAV = 2;
    private final Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final int style, icon, accent;
    private final String label, sub;

    HudButton(Context c, int style, int icon, String label, String sub, int accent, View.OnClickListener action) {
        super(c);
        this.style = style;
        this.icon = icon;
        this.label = label;
        this.sub = sub;
        this.accent = accent;
        setContentDescription(label);
        setFocusable(true);
        setOnClickListener(action);
    }

    @Override protected void drawableStateChanged() { super.drawableStateChanged(); invalidate(); }

    private void fit(Canvas c, String s, float x, float y, float size, float max) {
        p.setTextSize(size);
        float w = p.measureText(s);
        if (w > max) p.setTextSize(size * max / w);
        c.drawText(s, x, y, p);
    }

    @Override protected void onDraw(Canvas c) {
        float w = getWidth(), h = getHeight(), d = getResources().getDisplayMetrics().density, t = d * Access.text;
        boolean on = isPressed() || isSelected();
        p.setTypeface(FxDraw.SANS_BOLD);
        if (style == RAIL) {
            if (on) Hud.frame(c, p, 2 * d, 2 * d, w - 2 * d, h - 2 * d, 9 * d, Hud.CYAN, d, true);
            Hud.icon(c, p, icon, 18 * d, h / 2, Math.min(8 * d, h * .27f), 0xFF000000 | (on ? 0xFFFFFF : Hud.CYAN));
            p.setColor(Hud.TEXT);
            p.setTextAlign(Paint.Align.LEFT);
            fit(c, label, 32 * d, h / 2 + 4 * t, 12 * t, w - 35 * d);
        } else if (style == CARD) {
            Hud.frame(c, p, 2 * d, 2 * d, w - 2 * d, h - 2 * d, 11 * d, accent, d, on);
            Hud.icon(c, p, icon, w / 2, h * .34f, Math.min(w, h) * .18f, 0xFF000000 | accent);
            p.setTextAlign(Paint.Align.CENTER);
            p.setColor(Hud.TEXT);
            fit(c, label, w / 2, h * .68f, 11 * t, w - 8 * d);
            p.setTypeface(Typeface.SANS_SERIF);
            p.setColor(Hud.SOFT);
            fit(c, sub, w / 2, h * .86f, 8.5f * t, w - 8 * d);
        } else {
            int color = on ? 0xFF000000 | Hud.CYAN : Hud.SOFT;
            Hud.icon(c, p, icon, w / 2, h * .36f, 10 * d, color);
            p.setTextAlign(Paint.Align.CENTER);
            p.setColor(color);
            fit(c, label, w / 2, h * .8f, 11 * t, w - 6 * d);
        }
    }
}
