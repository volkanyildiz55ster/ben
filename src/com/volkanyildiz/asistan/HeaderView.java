package com.volkanyildiz.asistan;

import android.animation.ValueAnimator;
import android.content.Context;
import android.graphics.*;
import android.view.View;

/** Üst başlık: NEBULA X, kurucu, saat, bağlantı ve sistem durumu. */
final class HeaderView extends View {
    private final Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint add = FxDraw.additive();
    private final float d;
    private LinearGradient shade;
    private String link = "", linkLabel = "";

    private int target = Integer.MIN_VALUE;
    private String temperature = "";
    private String shownClock = "", oldClock = "";
    private float clockAt = -9;
    private boolean rising;
    private float flash;
    private ValueAnimator counter;

    /** Sıcaklık hızla sayılır; yükseldiyse yeşil, düştüyse kırmızı parlar. */
    private void count() {
        boolean first = target == Integer.MIN_VALUE;
        final int from = first ? FxState.tempBefore : target;
        target = FxState.tempValue;
        rising = target > from;
        if (counter != null) counter.cancel();
        if (!getContext().getSharedPreferences("ayarlar", Context.MODE_PRIVATE).getBoolean("fx", true) || !Fx.on(Fx.COUNTER)) {
            temperature = target + "°";
            flash = 0;
            return;
        }
        final int to = target;
        counter = ValueAnimator.ofFloat(0, 2.5f);
        counter.setDuration(2000);
        counter.addUpdateListener(new ValueAnimator.AnimatorUpdateListener() {
            public void onAnimationUpdate(ValueAnimator a) {
                float k = (Float) a.getAnimatedValue();
                temperature = Math.round(from + (to - from) * Math.min(1, k)) + "°";
                flash = from == to || k < 1 ? 0 : 1 - (k - 1) / 1.5f;
                invalidate();
            }
        });
        counter.start();
    }

    void stop() {
        if (counter != null) counter.cancel();
        counter = null;
        flash = 0;
        if (target != Integer.MIN_VALUE) temperature = target + "°";
    }

    private int taps;
    private long lastTap;
    Runnable secret;

    /** "NEBULA X" yazısına art arda 5 dokunuş. */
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
        if (FxSkin.skin == FxSkin.ARMOR) shape = new Path();
        setContentDescription("NEBULA X, Kurucu: Volkan Yıldız");
    }

    @Override protected void onSizeChanged(int w, int h, int oldW, int oldH) {
        shade = new LinearGradient(0, 0, w * .55f, 0, new int[]{0xFF000000 | FxDraw.ICE, 0xFF000000 | FxDraw.TEAL,
                0xFF000000 | FxDraw.BLUE}, null, Shader.TileMode.CLAMP);
    }

    private Path shape;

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

    /** Robot teması: solda arma ve ad, sağda saat, bağlantı ve hava; ayarlar düğmesi en sağda. */
    private void armor(Canvas c) {
        float w = getWidth(), h = getHeight(), k = d * Access.text, mid = w * .59f, l = 8 * d, r = w - l;
        frame(c, l, mid, h - 5 * d);
        frame(c, mid + 6 * d, r, h - 5 * d);
        float size = Math.min(19 * d, h * .27f), x = l + 12 * d + size * 2;
        ArmorPanels.emblem(c, p, shape, l + 8 * d + size * .9f, h * .48f, size);
        p.setTextAlign(Paint.Align.LEFT);
        p.setStyle(Paint.Style.FILL);
        p.setTypeface(FxDraw.SANS_BOLD);
        p.setTextSize(23 * k);
        float room = mid - x - 8 * d, wide = p.measureText("NEBULA X");
        if (wide > room) p.setTextSize(23 * k * room / wide);
        p.setColor(0xFFF4FAFF);
        c.drawText("NEBULA ", x, h * .43f, p);
        float at = x + p.measureText("NEBULA ");
        p.setColor(0xFF000000 | FxDraw.TEAL);
        c.drawText("X", at, h * .43f, p);
        p.setTypeface(Typeface.DEFAULT);
        line(c, "SESLİ ASİSTAN", x, h * .62f, 11 * k, room, 0xFFDCEBFF);
        line(c, FxState.founder, x, h * .8f, 9.5f * k, room, FxSkin.dim);
        x = mid + 18 * d;
        room = r - 46 * d - x;
        p.setTypeface(FxDraw.SANS_BOLD);
        line(c, FxState.clock, x, h * .41f, 19 * k, room, 0xFFF4FAFF);
        if (FxState.wx >= 0 && FxState.tempValue != target) count();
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

    @Override protected void onDraw(Canvas c) {
        if (shape != null) { armor(c); return; }
        float w = getWidth(), x = 16 * d, right = w - 48 * d;
        float k = d * Access.text; // sistem yazı boyutu
        p.setTextAlign(Paint.Align.LEFT);
        p.setTypeface(FxDraw.SANS_BOLD);
        p.setLetterSpacing(.14f);
        p.setTextSize(Math.min(27 * k, w * .07f));
        p.setColor(0xFFFFFFFF);
        p.setShader(shade);
        if (FxSkin.skin == FxSkin.RETRO) {
            float pixel = Math.min(3.4f * d, w * .5f / 47);
            FxRetro.text(c, p, "NEBULA X", x, 32 * k, pixel);
        } else c.drawText("NEBULA X", x, 32 * k, p);
        p.setShader(null);
        p.setTypeface(Typeface.MONOSPACE);
        p.setLetterSpacing(.06f);
        p.setTextSize(Math.min(9.5f * k, w * .025f));
        p.setColor(0xFF000000 | FxDraw.TEAL);
        c.drawText("ARTIFICIAL INTELLIGENCE SYSTEM", x, 47 * k, p);
        p.setColor(FxSkin.dim);
        c.drawText(FxState.founder, x, 61 * k, p);
        p.setLetterSpacing(0);
        p.setTextAlign(Paint.Align.RIGHT);
        p.setTypeface(FxDraw.MONO_BOLD);
        p.setTextSize(Math.min(15 * d, w * .04f) * Access.text);
        p.setColor(0xFF000000 | FxDraw.ICE);
        if (!FxState.clock.equals(shownClock)) {
            oldClock = shownClock;
            shownClock = FxState.clock;
            clockAt = FxState.t;
        }
        float slide = (FxState.t - clockAt) / .35f;
        if (slide >= 0 && slide < 1 && oldClock.length() > 0 && Fx.on(Fx.CLOCK) && FxLevel.level > 0 && !Access.still) {
            c.save();
            c.clipRect(0, 4 * k, getWidth(), 28 * k);
            c.drawText(oldClock, right, 24 * k - 22 * k * slide, p);
            c.drawText(shownClock, right, 24 * k + 22 * k * (1 - slide), p);
            c.restore();
        } else c.drawText(shownClock, right, 24 * k, p);
        p.setTextSize(Math.min(8.5f * d, w * .022f) * Access.text);
        p.setColor(FxState.online ? 0xFF4DFFA6 : 0xFFFF5C7A);
        if (!link.equals(FxState.link)) {
            link = FxState.link;
            linkLabel = link + " ●";
        }
        c.drawText(linkLabel, right, 39 * k, p);
        p.setColor(0xFF000000 | FxState.color());
        c.drawText(FxState.NAMES[FxState.state], right, 52 * k, p);
        if (FxState.wx >= 0) {
            p.setStyle(Paint.Style.FILL);
            p.setColor(0xFF000000 | FxDraw.ICE);
            p.setTextSize(Math.min(10.5f * d, w * .028f) * Access.text);
            if (FxState.tempValue != target) count();
            if (flash > 0) p.setColor(FxDraw.mix(FxDraw.ICE, rising ? 0x3DFF8A : 0xFF4D6D, flash) | 0xFF000000);
            c.drawText(temperature, right, 66 * k, p);
            WeatherChip.draw(c, p, FxState.wx, FxState.day, right - p.measureText(temperature) - 11 * d, 62 * k, 7 * d);
        }
        float y = 71 * k;
        FxDraw.line(c, add, x, y, w - x, y, d, FxDraw.argb(90, FxDraw.BLUE));
        FxDraw.light(c, add, 0, x + FxDraw.frac(FxState.t * .16f) * (w - 2 * x), y, 22 * d, 3 * d, 230);
    }
}
