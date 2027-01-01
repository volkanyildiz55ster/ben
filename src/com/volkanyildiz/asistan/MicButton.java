package com.volkanyildiz.asistan;

import android.content.Context;
import android.graphics.*;
import android.view.View;

/** Mikrofon düğmesi: dinlerken nabız gibi atar ve çevresine ses dalgası halkaları yayar. */
public class MicButton extends View {
    private final Paint p = new Paint(Paint.ANTI_ALIAS_FLAG | Paint.FILTER_BITMAP_FLAG);
    private final RectF box = new RectF();
    private final Bitmap icon;
    private LinearGradient calm, hot;
    private boolean active;
    private float level;

    public MicButton(Context c) {
        super(c);
        icon = IconView.load(c, "mikrofon");
        setClickable(true);
        setFocusable(true);
        setContentDescription("Mikrofon");
    }

    public void set(boolean active, float level) {
        this.active = active;
        this.level = level;
        invalidate();
    }

    @Override protected void drawableStateChanged() {
        super.drawableStateChanged();
        invalidate();
    }

    @Override protected void onSizeChanged(int w, int h, int oldW, int oldH) {
        calm = new LinearGradient(0, 0, w, h, new int[]{0xFF000000 | FxDraw.TEAL, 0xFF000000 | FxDraw.VIOLET,
                0xFF000000 | FxDraw.FUCHSIA}, new float[]{.1f, .6f, 1}, Shader.TileMode.CLAMP);
        hot = new LinearGradient(0, 0, w, h, 0xFF000000 | FxDraw.FUCHSIA, 0xFFFF8A4D, Shader.TileMode.CLAMP);
    }

    @Override protected void onDraw(Canvas c) {
        float x = getWidth() / 2f, y = getHeight() / 2f, u = Math.min(x, y);
        if (u <= 0) return;
        float beat = active ? 1 + .03f * (float) Math.sin(FxState.t * 9) + .05f * level : 1;
        float b = u * (isPressed() ? .72f : .78f) * beat;
        p.setStyle(Paint.Style.STROKE);
        p.setStrokeCap(Paint.Cap.BUTT);
        if (active)
            for (int i = 0; i < 3; i++) {
                float k = (FxState.t * 1.1f + i / 3f) % 1;
                p.setStrokeWidth(u * .05f);
                p.setColor(((int) (220 * (1 - k)) << 24) | FxDraw.FUCHSIA);
                c.drawCircle(x, y, u * (.78f + .2f * k), p);
            }
        p.setStyle(Paint.Style.FILL);
        p.setColor(0xFFFFFFFF);
        p.setShader(active ? hot : calm);
        c.drawCircle(x, y, b, p);
        p.setShader(null);
        IconView.draw(c, p, box, icon, x, y, b * .6f);
    }
}
