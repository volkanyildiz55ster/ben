package com.volkanyildiz.asistan;

import android.animation.ValueAnimator;
import android.content.Context;
import android.content.SharedPreferences;
import android.graphics.*;
import android.view.View;
import java.util.List;
import java.util.Locale;

/**
 * Döviz kartı: değerler hızla sayılarak yerine oturur. Son bakılan değere göre
 * arttıysa yeşil, azaldıysa kırmızı kısa parlama olur. Dokununca kapanır.
 */
final class RateCard extends View {
    private final Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final RectF box = new RectF();
    private final Locale tr = new Locale("tr", "TR");
    private final float d;
    private String[] names = new String[0], values = new String[0];
    private double[] amounts = new double[0];
    private int[] change = new int[0];
    private float flash;
    private ValueAnimator animator;
    private final Runnable hide = new Runnable() {
        public void run() { close(); }
    };

    RateCard(Context c) {
        super(c);
        d = c.getResources().getDisplayMetrics().density * Access.text;
        setVisibility(GONE);
        setOnClickListener(new OnClickListener() {
            public void onClick(View v) { close(); }
        });
    }

    void show(List<Info.Rate> rates, SharedPreferences memory, boolean animate) {
        if (rates.isEmpty()) return;
        stop();
        removeCallbacks(hide);
        final int n = rates.size();
        names = new String[n];
        values = new String[n];
        amounts = new double[n];
        change = new int[n];
        StringBuilder spoken = new StringBuilder("Döviz kartı. ");
        SharedPreferences.Editor edit = memory.edit();
        for (int i = 0; i < n; i++) {
            Info.Rate r = rates.get(i);
            names[i] = r.name.toUpperCase(tr);
            amounts[i] = r.total;
            String key = "rate_" + r.name;
            float old = memory.getFloat(key, 0), now = (float) r.unit;
            change[i] = old <= 0 || Math.abs(now - old) < .005f ? 0 : now > old ? 1 : -1;
            edit.putFloat(key, now);
            spoken.append(r.name).append(' ').append(format(r.total)).append(" lira")
                    .append(change[i] > 0 ? ", arttı. " : change[i] < 0 ? ", azaldı. " : ". ");
        }
        edit.apply();
        setContentDescription(spoken.toString());
        setVisibility(VISIBLE);
        postDelayed(hide, 15000);
        if (!animate) { step(1); flash = 0; return; }
        animator = ValueAnimator.ofFloat(0, 2.4f);
        animator.setDuration(2200);
        animator.addUpdateListener(new ValueAnimator.AnimatorUpdateListener() {
            public void onAnimationUpdate(ValueAnimator a) { step((Float) a.getAnimatedValue()); }
        });
        animator.start();
    }

    /** 0..1 sayma, 1..2.4 parlamanın sönmesi. */
    private void step(float k) {
        float count = Math.min(1, k);
        count = 1 - (1 - count) * (1 - count) * (1 - count);
        for (int i = 0; i < values.length; i++) values[i] = format(amounts[i] * count);
        flash = k < 1 ? 0 : Math.max(0, 1 - (k - 1) / 1.4f);
        invalidate();
    }

    private String format(double v) { return String.format(tr, v >= 100000 ? "%,.0f" : "%,.2f", v); }

    /** onPause: sayma bitmiş halde kalır. */
    void stop() {
        if (animator != null) {
            animator.cancel();
            animator = null;
            step(1);
            flash = 0;
        }
    }

    void close() {
        stop();
        removeCallbacks(hide);
        setVisibility(GONE);
    }

    @Override protected void onDraw(Canvas c) {
        int n = names.length;
        if (n == 0) return;
        float gap = 4 * d, w = (getWidth() - gap * (n + 1)) / n, h = getHeight();
        p.setTextAlign(Paint.Align.CENTER);
        for (int i = 0; i < n; i++) {
            float x = gap + i * (w + gap);
            box.set(x, 2 * d, x + w, h - 2 * d);
            int tone = change[i] > 0 ? 0x3DFF8A : 0xFF4D6D;
            p.setStyle(Paint.Style.FILL);
            p.setColor(FxSkin.bar);
            c.drawRoundRect(box, 8 * d, 8 * d, p);
            if (change[i] != 0 && flash > 0) {
                p.setColor(FxDraw.argb(110 * flash, tone));
                c.drawRoundRect(box, 8 * d, 8 * d, p);
            }
            p.setStyle(Paint.Style.STROKE);
            p.setStrokeWidth(d);
            p.setColor(0xFF000000 | (change[i] != 0 && flash > 0 ? tone : FxDraw.TEAL));
            c.drawRoundRect(box, 8 * d, 8 * d, p);
            p.setStyle(Paint.Style.FILL);
            p.setTypeface(FxDraw.MONO);
            p.setTextSize(Math.min(11 * d, w * .13f));
            p.setColor(FxSkin.dim);
            c.drawText(names[i], x + w / 2, h * .36f, p);
            p.setTypeface(FxDraw.MONO_BOLD);
            p.setTextSize(Math.min(16 * d, w / Math.max(6, values[i].length() + 3) * 1.6f));
            p.setColor(change[i] > 0 ? 0xFF3DFF8A : change[i] < 0 ? 0xFFFF6B85 : 0xFF000000 | FxDraw.ICE);
            c.drawText(values[i], x + w / 2, h * .72f, p);
            if (change[i] != 0) {
                p.setTextSize(9 * d);
                c.drawText(change[i] > 0 ? "▲" : "▼", x + w - 9 * d, h * .36f, p);
            }
        }
    }
}
