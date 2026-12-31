package com.volkanyildiz.asistan;

import android.content.Context;
import android.graphics.*;
import android.widget.LinearLayout;

/** Komut satırı: çevresinde SweepGradient döndürülerek oluşan ışık halkası. */
final class FxCommandRing extends LinearLayout {
    private final Paint fill = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint ring = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Matrix spin = new Matrix();
    private final RectF box = new RectF();
    private final float d;
    private SweepGradient sweep;

    FxCommandRing(Context c) {
        super(c);
        d = c.getResources().getDisplayMetrics().density;
        setWillNotDraw(false);
        fill.setColor(0xD9081231);
        ring.setStyle(Paint.Style.STROKE);
    }

    @Override protected void onSizeChanged(int w, int h, int oldW, int oldH) {
        super.onSizeChanged(w, h, oldW, oldH);
        sweep = new SweepGradient(w / 2f, h / 2f, new int[]{0xFF2CF5E0, 0xFF2F8CFF, 0x332F8CFF, 0xFF8A4DFF, 0xFFFF3FC8,
                0x33FF3FC8, 0xFF2CF5E0}, null);
        ring.setShader(sweep);
    }

    @Override protected void onDraw(Canvas c) {
        if (sweep == null) return;
        box.set(10 * d, 3 * d, getWidth() - 10 * d, getHeight() - 3 * d);
        float r = box.height() / 2;
        c.drawRoundRect(box, r, r, fill);
        spin.setRotate(FxState.phase * 70 % 360, getWidth() / 2f, getHeight() / 2f);
        sweep.setLocalMatrix(spin);
        if (FxLevel.softGlow()) {
            ring.setStrokeWidth(6 * d);
            ring.setAlpha(FxState.state == FxState.IDLE ? 50 : 110);
            c.drawRoundRect(box, r, r, ring);
        }
        ring.setStrokeWidth(1.6f * d);
        ring.setAlpha(255);
        c.drawRoundRect(box, r, r, ring);
    }
}
