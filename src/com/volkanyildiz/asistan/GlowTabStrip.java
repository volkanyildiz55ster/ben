package com.volkanyildiz.asistan;

import android.content.Context;
import android.graphics.*;
import android.view.View;
import android.widget.HorizontalScrollView;
import android.widget.LinearLayout;

/** Yatay kaydırılan sekme şeridi: seçili sekme büyür, parlar ve altında akan ışık çizgisi olur. */
final class GlowTabStrip extends HorizontalScrollView {
    final LinearLayout tabs;
    private final Paint add = FxDraw.additive();
    private final float d;
    private View selected;

    GlowTabStrip(Context c) {
        super(c);
        d = c.getResources().getDisplayMetrics().density;
        setHorizontalScrollBarEnabled(false);
        tabs = new LinearLayout(c);
        tabs.setPadding((int) (6 * d), (int) (6 * d), (int) (6 * d), (int) (8 * d));
        tabs.setClipChildren(false);
        tabs.setClipToPadding(false);
        tabs.setGravity(android.view.Gravity.CENTER_HORIZONTAL);
        setFillViewport(true); // geniş tablette sekmeler ortalanır
        addView(tabs);
    }

    void select(View v) {
        if (selected != null && selected != v) {
            selected.setSelected(false);
            selected.animate().scaleX(1).scaleY(1).setStartDelay(0).setDuration(180);
        }
        selected = v;
        v.setSelected(true);
        v.animate().scaleX(1.12f).scaleY(1.12f).setStartDelay(0).setDuration(220);
        invalidate();
    }

    @Override protected void dispatchDraw(Canvas c) {
        if (selected != null) {
            float x = tabs.getLeft() + selected.getLeft() + selected.getWidth() / 2f;
            float y = tabs.getTop() + selected.getTop() + selected.getHeight() / 2f, half = selected.getWidth() / 2f;
            FxDraw.light(c, add, 0, x, y, half * 1.2f, half * 1.1f, 90 + 30 * FxDraw.sin(FxState.t * 3));
        }
        super.dispatchDraw(c);
        if (selected != null) {
            float left = tabs.getLeft() + selected.getLeft(), width = selected.getWidth(), y = getHeight() - 3 * d;
            FxDraw.line(c, add, left, y, left + width, y, 1.6f * d, FxDraw.argb(150, FxDraw.TEAL));
            FxDraw.light(c, add, 3, left + FxDraw.frac(FxState.t * .9f) * width, y, 14 * d, 3.5f * d, 255);
        }
    }
}
