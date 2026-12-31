package com.volkanyildiz.asistan;

import android.content.Context;
import android.graphics.drawable.GradientDrawable;
import android.view.Gravity;
import android.widget.FrameLayout;
import android.widget.TextView;

/** Haber ve döviz geldiğinde yandan süzülen, kendiliğinden kaybolan küçük kart. Düşükte animasyonsuz. */
final class FxBubble {
    static void show(final FrameLayout frame, String text) {
        if (!Fx.on(Fx.BUBBLE)) return;
        Context c = frame.getContext();
        float d = c.getResources().getDisplayMetrics().density;
        final TextView card = new TextView(c);
        card.setText(text);
        card.setTextColor(0xFFF2FAFF);
        card.setTextSize(13);
        card.setPadding((int) (14 * d), (int) (10 * d), (int) (14 * d), (int) (10 * d));
        GradientDrawable shape = new GradientDrawable();
        shape.setColor(0xF0101A34);
        shape.setCornerRadius(14 * d);
        shape.setStroke((int) d, 0xFF000000 | FxDraw.TEAL);
        card.setBackground(shape);
        FrameLayout.LayoutParams lp = new FrameLayout.LayoutParams(-2, -2, Gravity.TOP | Gravity.RIGHT);
        lp.setMargins(0, (int) (96 * d), (int) (10 * d), 0);
        frame.addView(card, lp);
        if (FxLevel.level > 0 && !Access.still) {
            card.setTranslationX(260 * d);
            card.animate().translationX(0).setDuration(350);
        }
        card.announceForAccessibility(text);
        card.postDelayed(new Runnable() { public void run() { frame.removeView(card); } }, 3500);
    }
}
