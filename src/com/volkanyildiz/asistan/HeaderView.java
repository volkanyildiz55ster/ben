package com.volkanyildiz.asistan;

import android.content.Context;
import android.graphics.*;
import android.view.View;

/** Üst başlık: ad ve saat. Kurucu yazısı menü açıkken, durum yalnızca söyleyecek bir şey varken görünür. */
final class HeaderView extends View {
    private final Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final float d;
    private boolean full;
    private int taps;
    private long lastTap;
    Runnable secret;

    HeaderView(Context c) {
        super(c);
        d = c.getResources().getDisplayMetrics().density;
        setContentDescription("Yıldız Asistan, Kurucu: Volkan Yıldız");
    }

    /** Menü açıkken kurucu yazısı ve ayarlar düğmesinin yeri açılır. */
    void full(boolean on) {
        full = on;
        invalidate();
    }

    /** Ada art arda 5 dokunuş. */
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

    static String hello() {
        int h = java.util.Calendar.getInstance().get(java.util.Calendar.HOUR_OF_DAY);
        return h < 5 ? "İyi geceler, Volkan" : h < 12 ? "Günaydın, Volkan" : h < 18 ? "İyi günler, Volkan" : "İyi akşamlar, Volkan";
    }

    @Override protected void onDraw(Canvas c) {
        float w = getWidth(), h = getHeight(), k = d * Access.text, split = w * .56f;
        p.setStyle(Paint.Style.FILL);
        p.setTextAlign(Paint.Align.LEFT);
        p.setTypeface(FxDraw.SANS_BOLD);
        line(c, "Yıldız", 20 * d, h * .46f, 22 * k, split - 24 * d, 0xFF000000 | FxDraw.ICE);
        p.setTypeface(FxDraw.SANS);
        if (full) line(c, FxState.founder, 20 * d, h * .74f, 12 * k, split - 24 * d, FxSkin.dim);

        float right = w - (full ? 54 : 20) * d, room = right - split - 6 * d;
        boolean idle = FxState.state == FxState.IDLE;
        p.setTextAlign(Paint.Align.RIGHT);
        line(c, FxState.clock, right, h * .46f, 18 * k, room, 0xFF000000 | FxDraw.ICE);
        if (full || !idle || !FxState.online) line(c, !FxState.online ? "Çevrimdışı" : idle ? "Çevrimiçi" : FxState.NAMES[FxState.state], right, h * .74f, 12 * k, room,
                FxState.online ? 0xFF000000 | FxState.color() : 0xFFFF7A6B);
    }

    private void line(Canvas c, String s, float x, float y, float size, float max, int color) {
        p.setTextSize(size);
        float w = p.measureText(s);
        if (w > max) p.setTextSize(size * max / w);
        p.setColor(color);
        c.drawText(s, x, y, p);
    }
}
