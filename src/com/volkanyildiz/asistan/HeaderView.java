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
        setContentDescription("NEBULA X, Kurucu: Volkan Yıldız");
    }

    @Override protected void onSizeChanged(int w, int h, int oldW, int oldH) {
        shade = new LinearGradient(0, 0, w * .55f, 0, new int[]{0xFF000000 | FxDraw.ICE, 0xFF000000 | FxDraw.TEAL,
                0xFF000000 | FxDraw.BLUE}, null, Shader.TileMode.CLAMP);
    }

    @Override protected void onDraw(Canvas c) {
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
