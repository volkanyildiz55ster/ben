package com.volkanyildiz.asistan;

import android.content.Context;
import android.graphics.*;
import android.widget.LinearLayout;

/** Mesaj alanının çevresinde dönen ışık halkası; yazarken ve asistan çalışırken güçlenir. */
class FxCommandRing extends LinearLayout {
    private final Paint fill = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint ring = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Matrix spin = new Matrix();
    private final RectF box = new RectF();
    private final float d;
    private SweepGradient sweep;
    private float power, powerTo;

    FxCommandRing(Context c) {
        super(c);
        d = c.getResources().getDisplayMetrics().density;
        setWillNotDraw(false);
        fill.setColor(FxSkin.bar);
        ring.setStyle(Paint.Style.STROKE);
    }

    /** Yazı alanı odaklanınca halka parlar. */
    void focus(boolean on) {
        powerTo = on ? 1 : 0;
        if (Access.still) power = powerTo;
        invalidate();
    }

    @Override protected void onSizeChanged(int w, int h, int oldW, int oldH) {
        super.onSizeChanged(w, h, oldW, oldH);
        int t = FxDraw.TEAL, b = FxDraw.BLUE, v = FxDraw.VIOLET, f = FxDraw.FUCHSIA;
        sweep = new SweepGradient(w / 2f, h / 2f, new int[]{0xFF000000 | t, 0xFF000000 | b, 0x33000000 | b, 0xFF000000 | v,
                0xFF000000 | f, 0x33000000 | f, 0xFF000000 | t}, null);
        ring.setShader(sweep);
    }

    @Override protected void onDraw(Canvas c) {
        if (sweep == null) return;
        power += (powerTo - power) * .12f;
        if (Math.abs(powerTo - power) > .01f) postInvalidateOnAnimation();
        float busy = Math.max(power, FxState.state == FxState.IDLE ? 0 : .8f), inset = 3 * d, r = 26 * d;
        box.set(inset, inset, getWidth() - inset, getHeight() - inset);
        c.drawRoundRect(box, r, r, fill);
        // Uzun kutuda ışık köşelerde koşmasın diye açı kutunun oranına göre düzeltilir
        float flat = Math.max(.2f, getHeight() / (float) Math.max(1, getWidth()));
        spin.setRotate(Fx.on(Fx.RING) ? FxState.phase * 46 % 360 : 0, getWidth() / 2f, getHeight() / 2f);
        spin.postScale(1, flat * 1.6f, getWidth() / 2f, getHeight() / 2f);
        sweep.setLocalMatrix(spin);
        if (FxLevel.softGlow()) {
            box.inset(-d, -d);
            ring.setStrokeWidth(5 * d);
            ring.setAlpha((int) (46 + 110 * busy));
            c.drawRoundRect(box, r, r, ring);
            box.inset(d, d);
        }
        ring.setStrokeWidth((1.3f + .7f * busy) * d);
        ring.setAlpha(255);
        c.drawRoundRect(box, r, r, ring);
    }
}
