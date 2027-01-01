package com.volkanyildiz.asistan;

import android.content.Context;
import android.graphics.*;
import android.view.View;

/** HUD düğmesi: halka içinde simgesi olan hızlı işlem veya alt menü öğesi. */
final class HudButton extends View {
    static final int QUICK = 0, NAV = 1;
    private final Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final RectF box = new RectF();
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
        p.setTypeface(style == NAV ? FxDraw.SANS_BOLD : Typeface.SANS_SERIF);
        if (style == QUICK) {
            float r = Math.min(w * .36f, h * .31f), y = h * .37f;
            p.setShader(null);
            p.setStyle(Paint.Style.FILL);
            p.setColor(on ? 0x59000000 | FxDraw.TEAL : FxSkin.panel);
            c.drawCircle(w / 2, y, r, p);
            p.setStyle(Paint.Style.STROKE);
            p.setStrokeCap(Paint.Cap.BUTT);
            p.setStrokeWidth(d);
            p.setColor(0x59000000 | FxDraw.TEAL);
            c.drawCircle(w / 2, y, r, p);
            box.set(w / 2 - r, y - r, w / 2 + r, y + r);
            p.setStrokeWidth(2.2f * d);
            p.setColor(main);
            c.drawArc(box, -150, 60, false, p);
            c.drawArc(box, 30, 60, false, p);
            Hud.icon(c, p, icon, w / 2, y, r * .46f, 0xFF000000 | FxDraw.ICE);
            p.setColor(Hud.TEXT);
            fit(c, w / 2, h * .9f, 11.5f * t, w - 4 * d);
        } else {
            int color = on ? main : FxSkin.dim;
            Hud.icon(c, p, icon, w / 2, h * .36f, 10 * d, color);
            p.setColor(color);
            fit(c, w / 2, h * .8f, 11 * t, w - 6 * d);
        }
    }
}
