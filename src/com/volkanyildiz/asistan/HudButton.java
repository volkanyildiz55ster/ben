package com.volkanyildiz.asistan;

import android.content.Context;
import android.graphics.*;
import android.view.View;

/** Yuvarlak simgeli düğme: altında adı yazan hızlı işlem ya da yalnız simgeli alt düğme. */
final class HudButton extends View {
    static final int QUICK = 0, ROUND = 1;
    private final Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final int style, icon;
    private final String label;

    HudButton(Context c, int style, int icon, String label, View.OnClickListener action) {
        super(c);
        this.style = style;
        this.icon = icon;
        this.label = label;
        setContentDescription(label);
        setFocusable(true);
        setOnClickListener(action);
    }

    @Override protected void drawableStateChanged() { super.drawableStateChanged(); invalidate(); }

    private void fit(Canvas c, float x, float y, float size, float max) {
        p.setTextAlign(Paint.Align.CENTER);
        p.setTextSize(size);
        float w = p.measureText(label);
        if (w > max) p.setTextSize(size * max / w);
        c.drawText(label, x, y, p);
    }

    @Override protected void onDraw(Canvas c) {
        float w = getWidth(), h = getHeight(), d = getResources().getDisplayMetrics().density, t = d * Access.text;
        boolean on = isPressed() || isSelected() || isFocused();
        int main = 0xFF000000 | FxDraw.TEAL;
        p.setTypeface(FxDraw.SANS);
        float r = style == ROUND ? 27 * d : Math.min(w * .36f, h * .31f), y = style == ROUND ? h / 2 : h * .37f;
        p.setShader(null);
        p.setStyle(Paint.Style.FILL);
        p.setColor(on ? main : FxSkin.bar);
        c.drawCircle(w / 2, y, r, p);
        Hud.icon(c, p, icon, w / 2, y, r * .44f, on ? FxSkin.background[3] : 0xFF000000 | FxDraw.ICE);
        if (style == ROUND) return;
        p.setColor(Hud.TEXT);
        fit(c, w / 2, h * .9f, 12 * t, w - 4 * d);
    }
}
