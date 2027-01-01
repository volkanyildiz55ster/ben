package com.volkanyildiz.asistan;

import android.content.Context;
import android.graphics.*;
import android.view.View;

/** Üst başlık: solda YILDIZ ve kurucu, sağda karşılama ve bağlantı durumu. */
final class HeaderView extends View {
    private final Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Path rule = new Path();
    private final float d;
    private int taps;
    private long lastTap;
    Runnable secret;

    HeaderView(Context c) {
        super(c);
        d = c.getResources().getDisplayMetrics().density;
        setContentDescription("Yıldız Asistan, Kurucu: Volkan Yıldız");
    }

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

    private static String hello() {
        int h = java.util.Calendar.getInstance().get(java.util.Calendar.HOUR_OF_DAY);
        return h < 5 ? "İyi geceler, Volkan" : h < 12 ? "Günaydın, Volkan" : h < 18 ? "İyi günler, Volkan" : "İyi akşamlar, Volkan";
    }

    @Override protected void onSizeChanged(int w, int h, int oldW, int oldH) {
        // Alt çizgi ortada bir basamak iner
        float y = h - 9 * d, m = w * .5f;
        rule.rewind();
        rule.moveTo(14 * d, y);
        rule.lineTo(m - 34 * d, y);
        rule.lineTo(m - 27 * d, y + 6 * d);
        rule.lineTo(m + 27 * d, y + 6 * d);
        rule.lineTo(m + 34 * d, y);
        rule.lineTo(w - 14 * d, y);
    }

    @Override protected void onDraw(Canvas c) {
        float w = getWidth(), h = getHeight(), k = d * Access.text, split = w * .5f;
        p.setStyle(Paint.Style.STROKE);
        p.setStrokeWidth(1.2f * d);
        p.setColor(0x99000000 | FxDraw.TEAL);
        c.drawPath(rule, p);
        p.setStyle(Paint.Style.FILL);
        p.setTextAlign(Paint.Align.LEFT);
        p.setTypeface(FxDraw.SANS_BOLD);
        p.setLetterSpacing(.14f);
        line(c, "YILDIZ", 16 * d, h * .44f, 22 * k, split - 20 * d, 0xFF000000 | FxDraw.ICE);
        p.setLetterSpacing(0);
        p.setTypeface(Typeface.SANS_SERIF);
        line(c, FxState.founder, 16 * d, h * .68f, 11 * k, split - 20 * d, FxSkin.dim);

        float right = w - 54 * d, room = right - split - 6 * d;
        p.setTextAlign(Paint.Align.RIGHT);
        line(c, hello(), right, h * .42f, 13 * k, room, Hud.TEXT);
        line(c, FxState.online ? "Çevrimiçi" : "Çevrimdışı", right, h * .68f, 11 * k, room, FxState.online ? 0xFF000000 | FxDraw.TEAL : 0xFFFF7A6B);
    }

    private void line(Canvas c, String s, float x, float y, float size, float max, int color) {
        p.setTextSize(size);
        float w = p.measureText(s);
        if (w > max) p.setTextSize(size * max / w);
        p.setColor(color);
        c.drawText(s, x, y, p);
    }
}
