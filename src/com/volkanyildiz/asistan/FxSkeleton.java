package com.volkanyildiz.asistan;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.view.View;

/** Yükleniyor iskeleti: yanıt beklerken üzerinden parlaklık geçen satırlar. Düşükte sabit gri alan. */
final class FxSkeleton extends View {
    private final Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final float d;

    FxSkeleton(Context c) {
        super(c);
        d = c.getResources().getDisplayMetrics().density;
        setContentDescription("Yanıt bekleniyor");
    }

    @Override protected void onMeasure(int w, int h) { setMeasuredDimension(MeasureSpec.getSize(w), (int) (54 * d)); }

    @Override protected void onDraw(Canvas c) {
        float w = getWidth();
        boolean moving = FxLevel.level > 0 && !Access.still;
        float light = ((System.nanoTime() / 1000000) % 1200) / 1200f * w * 1.4f - w * .2f;
        for (int i = 0; i < 3; i++) {
            float y = (8 + i * 17) * d, end = w * (i == 2 ? .45f : .72f);
            p.setColor(0x66808A9C);
            c.drawRoundRect(10 * d, y, end, y + 10 * d, 5 * d, 5 * d, p);
            if (!moving) continue;
            p.setColor(0x55FFFFFF);
            float from = Math.max(10 * d, light), to = Math.min(end, light + w * .16f);
            if (to > from) c.drawRoundRect(from, y, to, y + 10 * d, 5 * d, 5 * d, p);
        }
        if (moving) postInvalidateOnAnimation();
    }
}
