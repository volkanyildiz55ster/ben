package com.volkanyildiz.asistan;

import android.content.Context;
import android.graphics.*;
import android.view.View;

/** Hızlı işlem kartı: kendi renginde camdan zemin, çizgi simge, ad ve kısa açıklama. */
final class QuickCard extends View {
    private final Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final RectF box = new RectF();
    private final LineIcons icons = new LineIcons();
    private final int icon, tint;
    private final String label, sub;
    private final float d;
    private LinearGradient shade;

    QuickCard(Context c, int icon, String label, String sub, int tint, OnClickListener action) {
        super(c);
        this.icon = icon;
        this.label = label;
        this.sub = sub;
        this.tint = tint;
        d = c.getResources().getDisplayMetrics().density;
        setContentDescription(label);
        setFocusable(true);
        setOnClickListener(action);
    }

    @Override protected void drawableStateChanged() { super.drawableStateChanged(); invalidate(); }

    @Override protected void onSizeChanged(int w, int h, int oldW, int oldH) {
        shade = new LinearGradient(0, 0, 0, h, 0x70000000 | tint, 0x18000000 | tint, Shader.TileMode.CLAMP);
    }

    private void line(Canvas c, String s, float y, float size, int color) {
        float max = getWidth() - 10 * d;
        p.setTextSize(size);
        float w = p.measureText(s);
        if (w > max) p.setTextSize(size * max / w);
        p.setColor(color);
        c.drawText(s, getWidth() / 2f, y, p);
    }

    @Override protected void onDraw(Canvas c) {
        float w = getWidth(), h = getHeight(), r = 10 * d, t = d * Access.text;
        box.set(3 * d, 2 * d, w - 3 * d, h - 2 * d);
        p.setStyle(Paint.Style.FILL);
        p.setColor(0xE6030D22);
        c.drawRoundRect(box, r, r, p);
        p.setColor(0xFFFFFFFF);
        p.setShader(shade);
        p.setAlpha(isPressed() || isFocused() ? 255 : 190);
        c.drawRoundRect(box, r, r, p);
        p.setShader(null);
        p.setStyle(Paint.Style.STROKE);
        if (FxLevel.softGlow()) {
            p.setStrokeWidth(4 * d);
            p.setColor(0x38000000 | tint);
            c.drawRoundRect(box, r, r, p);
        }
        p.setStrokeWidth(1.2f * d);
        p.setColor(0xFF000000 | tint);
        c.drawRoundRect(box, r, r, p);
        icons.draw(c, p, icon, w / 2, h * .32f, Math.min(w, h) * .17f, 0xFF000000 | FxDraw.mix(tint, 0xFFFFFF, .25f));
        p.setStyle(Paint.Style.FILL);
        p.setTextAlign(Paint.Align.CENTER);
        p.setTypeface(FxDraw.SANS_BOLD);
        line(c, label, h * .68f, 11.5f * t, 0xFFF4FAFF);
        p.setTypeface(Typeface.DEFAULT);
        line(c, sub, h * .86f, 9 * t, FxSkin.dim);
    }
}
