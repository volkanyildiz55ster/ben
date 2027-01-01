package com.volkanyildiz.asistan;

import android.content.Context;
import android.graphics.*;
import android.view.View;
import android.widget.LinearLayout;

/** Ana ekran menüsü: solda dikey menü (yan yana simge ve yazı), altta gezinme çubuğu (üst üste). */
final class SideMenu extends LinearLayout {
    interface Pick { void pick(int kind); }

    private final Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Path path = new Path();
    private final float d;
    private final boolean bar;

    SideMenu(Context c, boolean bar) {
        super(c);
        this.bar = bar;
        d = c.getResources().getDisplayMetrics().density;
        setOrientation(bar ? HORIZONTAL : VERTICAL);
        setWillNotDraw(false);
        setClipChildren(false);
        if (bar) setPadding((int) (12 * d), 0, (int) (12 * d), 0);
    }

    View add(final int kind, String name, boolean current, final Pick pick) {
        Item item = new Item(getContext(), kind, name, current, bar);
        item.setOnClickListener(new OnClickListener() {
            public void onClick(View v) { FxTouch.tick(v); pick.pick(kind); }
        });
        addView(item, bar ? new LayoutParams(0, -1, 1) : new LayoutParams(-1, 0, 1));
        return item;
    }

    /** Çubuğun ortasındaki mikrofon. */
    void center(View v) { addView(v, new LayoutParams(0, -1, 1.25f)); }

    @Override protected void onDraw(Canvas c) {
        float w = getWidth(), h = getHeight(), cut = 10 * d, in = d;
        path.rewind();
        if (bar) {
            // Ortası mikrofonun çevresinde yükselen çerçeve
            float top = 9 * d, m = w / 2, half = Math.min(w * .13f, 58 * d), l = 8 * d, r = w - l, b = h - 3 * d;
            path.moveTo(l + cut, top);
            path.lineTo(m - half - 10 * d, top);
            path.quadTo(m - half * .7f, top, m - half * .5f, top * .4f);
            path.quadTo(m, -2 * d, m + half * .5f, top * .4f);
            path.quadTo(m + half * .7f, top, m + half + 10 * d, top);
            path.lineTo(r - cut, top);
            path.lineTo(r, top + cut);
            path.lineTo(r, b - cut);
            path.lineTo(r - cut, b);
            path.lineTo(l + cut, b);
            path.lineTo(l, b - cut);
            path.lineTo(l, top + cut);
        } else {
            path.moveTo(in, in);
            path.lineTo(w - cut, in);
            path.lineTo(w - in, cut);
            path.lineTo(w - in, h - cut);
            path.lineTo(w - cut, h - in);
            path.lineTo(cut, h - in);
            path.lineTo(in, h - cut);
        }
        path.close();
        p.setStyle(Paint.Style.FILL);
        p.setColor(FxSkin.bar);
        c.drawPath(path, p);
        p.setStyle(Paint.Style.STROKE);
        if (FxLevel.softGlow()) {
            p.setStrokeWidth(4 * d);
            p.setColor(0x30000000 | FxDraw.BLUE);
            c.drawPath(path, p);
        }
        p.setStrokeWidth(1.2f * d);
        p.setColor(0xD0000000 | FxDraw.BLUE);
        c.drawPath(path, p);
    }

    private static final class Item extends View {
        private final Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final Path path = new Path();
        private final LineIcons icons = new LineIcons();
        private final float d;
        private final int kind;
        private final String name;
        private final boolean bar;
        private LinearGradient shade;

        Item(Context c, int kind, String name, boolean current, boolean bar) {
            super(c);
            this.kind = kind;
            this.name = name;
            this.bar = bar;
            d = c.getResources().getDisplayMetrics().density;
            setSelected(current);
            setClickable(true);
            setFocusable(true);
            setContentDescription(name);
        }

        @Override protected void drawableStateChanged() {
            super.drawableStateChanged();
            invalidate();
        }

        @Override protected void onSizeChanged(int w, int h, int oldW, int oldH) {
            shade = new LinearGradient(0, 0, w, 0, 0xFF0B3CCB, 0xE01E7BFF, Shader.TileMode.CLAMP);
        }

        @Override protected void onDraw(Canvas c) {
            float w = getWidth(), h = getHeight();
            boolean current = isSelected(), lit = current || isPressed() || isFocused();
            if (!bar && lit) {
                float cut = h * .28f, i = 1.5f * d;
                path.rewind();
                path.moveTo(i, i);
                path.lineTo(w - cut, i);
                path.lineTo(w - i, cut);
                path.lineTo(w - i, h - cut);
                path.lineTo(w - cut, h - i);
                path.lineTo(i, h - i);
                path.close();
                p.setStyle(Paint.Style.FILL);
                p.setColor(0xFFFFFFFF);
                p.setShader(shade);
                p.setAlpha(current ? 255 : 130);
                c.drawPath(path, p);
                p.setShader(null);
                p.setStyle(Paint.Style.STROKE);
                p.setStrokeWidth(1.2f * d);
                p.setColor(0xFF000000 | FxDraw.TEAL);
                c.drawPath(path, p);
            }
            int tone = lit ? (bar ? 0xFF000000 | FxDraw.TEAL : 0xFFFFFFFF) : 0xFFE4EFFF;
            float size = (bar ? 11.5f : 12) * d * Access.text, room = bar ? w - 4 * d : w - 37 * d;
            p.setTypeface(current ? FxDraw.SANS_BOLD : Typeface.DEFAULT);
            p.setTextSize(size);
            float wide = p.measureText(name);
            if (wide > room) p.setTextSize(size * room / wide);
            p.setStyle(Paint.Style.FILL);
            p.setColor(tone);
            if (bar) {
                p.setTextAlign(Paint.Align.CENTER);
                c.drawText(name, w / 2, h - 13 * d, p);
                icons.draw(c, p, kind, w / 2, 9 * d + (h - 9 * d) * .34f, 9.5f * d, tone);
            } else {
                p.setTextAlign(Paint.Align.LEFT);
                c.drawText(name, 33 * d, h / 2 + p.getTextSize() * .35f, p);
                icons.draw(c, p, kind, 18 * d, h / 2, Math.min(8 * d, h * .26f), tone);
            }
        }
    }
}
