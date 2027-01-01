package com.volkanyildiz.asistan;

import android.content.Context;
import android.graphics.*;
import android.view.View;

/** Üst başlık: YILDIZ, kurucu, saat, bağlantı ve sistem durumu. */
final class HeaderView extends View {
    private final Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint add = FxDraw.additive();
    private final float d;
    private final Path shape = new Path();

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

    private void frame(Canvas c, float l, float r, float b) {
        float cut = 9 * d, t = 5 * d;
        shape.rewind();
        shape.moveTo(l + cut, t);
        shape.lineTo(r - cut, t);
        shape.lineTo(r, t + cut);
        shape.lineTo(r, b - cut);
        shape.lineTo(r - cut, b);
        shape.lineTo(l + cut, b);
        shape.lineTo(l, b - cut);
        shape.lineTo(l, t + cut);
        shape.close();
        p.setShader(null);
        p.setStyle(Paint.Style.FILL);
        p.setColor(FxSkin.bar);
        c.drawPath(shape, p);
        add.setStyle(Paint.Style.STROKE);
        if (FxLevel.softGlow()) {
            add.setStrokeWidth(4 * d);
            add.setColor(FxDraw.argb(48, FxDraw.BLUE));
            c.drawPath(shape, add);
        }
        add.setStrokeWidth(1.2f * d);
        add.setColor(FxDraw.argb(215, FxDraw.BLUE));
        c.drawPath(shape, add);
        FxDraw.light(c, add, 0, l + cut + FxDraw.frac(FxState.t * .13f) * (r - l - 2 * cut), t, 18 * d, 2 * d, 200);
    }

    /** Solda arma ve ad, sağda saat, bağlantı ve hava; ayarlar düğmesi en sağda. */
    @Override protected void onDraw(Canvas c) {
        float w = getWidth(), h = getHeight(), k = d * Access.text, mid = w * .59f, l = 8 * d, r = w - l;
        frame(c, l, mid, h - 5 * d);
        frame(c, mid + 6 * d, r, h - 5 * d);
        float size = Math.min(19 * d, h * .27f), x = l + 12 * d + size * 2;
        ArmorPanels.emblem(c, p, shape, l + 8 * d + size * .9f, h * .48f, size);
        p.setTextAlign(Paint.Align.LEFT);
        p.setStyle(Paint.Style.FILL);
        p.setTypeface(FxDraw.SANS_BOLD);
        p.setTextSize(23 * k);
        float room = mid - x - 8 * d, wide = p.measureText("YILDIZ");
        if (wide > room) p.setTextSize(23 * k * room / wide);
        p.setColor(0xFFF4FAFF);
        c.drawText("YILDIZ", x, h * .43f, p);
        p.setTypeface(Typeface.DEFAULT);
        line(c, "SESLİ ASİSTAN", x, h * .62f, 11 * k, room, 0xFF000000 | FxDraw.TEAL);
        line(c, FxState.founder, x, h * .8f, 9.5f * k, room, FxSkin.dim);
        x = mid + 18 * d;
        room = r - 46 * d - x;
        p.setTypeface(FxDraw.SANS_BOLD);
        line(c, FxState.clock, x, h * .41f, 19 * k, room, 0xFFF4FAFF);
        if (FxState.wx >= 0) {
            float from = x + p.measureText(FxState.clock) + 10 * d;
            if (from + 26 * d < r - 40 * d) {
                WeatherChip.draw(c, p, FxState.wx, FxState.day, from + 5 * d, h * .34f, 7 * d);
            }
        }
        p.setTypeface(Typeface.DEFAULT);
        line(c, FxState.link, x, h * .61f, 9.5f * k, room, 0xFFDCEBFF);
        int tone = 0xFF000000 | (FxState.state == FxState.IDLE ? FxState.online ? 0x35E39A : 0xFFC04D : FxState.color());
        p.setColor(tone);
        p.setStyle(Paint.Style.FILL);
        c.drawCircle(x + 3 * d, h * .8f - 3.2f * k, 3 * d, p);
        line(c, FxState.NAMES[FxState.state], x + 10 * d, h * .8f, 9.5f * k, room - 10 * d, tone);
    }

    private void line(Canvas c, String s, float x, float y, float size, float room, int color) {
        p.setTextSize(size);
        float wide = p.measureText(s);
        if (wide > room) p.setTextSize(size * room / wide);
        p.setColor(color);
        c.drawText(s, x, y, p);
    }
}
