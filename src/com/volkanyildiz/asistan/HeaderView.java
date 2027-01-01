package com.volkanyildiz.asistan;

import android.content.Context;
import android.graphics.*;
import android.view.View;

/** Üst başlık: YILDIZ, kurucu, saat, bağlantı ve sistem durumu. */
final class HeaderView extends View {
    private final Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final float d;

    void stop() { }

    private int taps;
    private long lastTap;
    Runnable secret;

    /** "YILDIZ" yazısına art arda 5 dokunuş. */
    @Override public boolean onTouchEvent(android.view.MotionEvent e) {
        if (e.getActionMasked() != android.view.MotionEvent.ACTION_DOWN) return true;
        if (e.getX() > getWidth() * .6f || e.getY() > 42 * d * Access.text) return false;
        long now = android.os.SystemClock.uptimeMillis();
        taps = now - lastTap < 600 ? taps + 1 : 1;
        lastTap = now;
        if (taps >= 5 && secret != null) {
            taps = 0;
            secret.run();
        }
        return true;
    }

    HeaderView(Context c) {
        super(c);
        d = c.getResources().getDisplayMetrics().density;
        setContentDescription("Yıldız Asistan, Kurucu: Volkan Yıldız");
    }

    @Override protected void onDraw(Canvas c) {
        float w = getWidth(), h = getHeight(), k = d * Access.text, split = w * .62f;
        Hud.frame(c, p, 6 * d, 6 * d, split - 4 * d, h - 6 * d, 12 * d, Hud.EDGE, d, false);
        Hud.frame(c, p, split + 2 * d, 6 * d, w - 6 * d, h - 6 * d, 12 * d, Hud.EDGE, d, false);
        // yıldız armalı kalkan
        float x = 30 * d, y = h / 2, r = 15 * d;
        Path shield = new Path();
        shield.moveTo(x - r, y - r);
        shield.lineTo(x, y - r * 1.25f);
        shield.lineTo(x + r, y - r);
        shield.quadTo(x + r, y + r * .6f, x, y + r * 1.25f);
        shield.quadTo(x - r, y + r * .6f, x - r, y - r);
        p.setColor(0xFF0F52C8);
        c.drawPath(shield, p);
        Path star = new Path();
        star.moveTo(x, y - r * .75f);
        star.quadTo(x, y, x + r * .6f, y);
        star.quadTo(x, y, x, y + r * .75f);
        star.quadTo(x, y, x - r * .6f, y);
        star.quadTo(x, y, x, y - r * .75f);
        p.setColor(0xFFFFFFFF);
        c.drawPath(star, p);

        float left = 52 * d, room = split - left - 10 * d;
        p.setTextAlign(Paint.Align.LEFT);
        p.setTypeface(FxDraw.SANS_BOLD);
        line(c, "YILDIZ", left, h * .46f, 22 * k, room, 0xFFFFFFFF);
        line(c, "SESLİ ASİSTAN", left, h * .64f, 10 * k, room, 0xFF000000 | Hud.CYAN);
        p.setTypeface(Typeface.SANS_SERIF);
        line(c, FxState.founder, left, h * .8f, 9 * k, room, Hud.SOFT);

        float at = split + 12 * d, width = w - at - 46 * d;
        line(c, "Hoş geldin", at, h * .36f, 10 * k, width, Hud.SOFT);
        p.setTypeface(FxDraw.SANS_BOLD);
        line(c, "Volkan", at, h * .58f, 13 * k, width, Hud.TEXT);
        p.setTypeface(Typeface.SANS_SERIF);
        line(c, FxState.online ? "● Çevrimiçi" : "● Çevrimdışı", at, h * .78f, 9.5f * k, width, FxState.online ? 0xFF2FE6A0 : 0xFFFF5C7A);
    }

    private void line(Canvas c, String s, float x, float y, float size, float max, int color) {
        p.setTextSize(size);
        float w = p.measureText(s);
        if (w > max) p.setTextSize(size * max / w);
        p.setColor(color);
        c.drawText(s, x, y, p);
    }
}
