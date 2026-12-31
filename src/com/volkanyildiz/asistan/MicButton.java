package com.volkanyildiz.asistan;

import android.content.Context;
import android.graphics.*;
import android.view.View;

/** Yuvarlak mikrofon düğmesi; dinlerken halkaları ses seviyesine göre büyür. */
public class MicButton extends View {
    private final Theme theme;
    private final Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
    private boolean active;
    private float level;

    public MicButton(Context c, Theme theme) {
        super(c);
        this.theme = theme;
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

    @Override protected void onDraw(Canvas c) {
        float x = getWidth() / 2f, y = getHeight() / 2f, u = Math.min(x, y);
        if (u <= 0) return;
        int color = active ? 0xFFFF4D6A : theme.accent;
        p.setStyle(Paint.Style.FILL);
        if (active) {
            p.setColor((color & 0x00FFFFFF) | 0x55000000);
            c.drawCircle(x, y, u * (.75f + .25f * level), p);
        }
        p.setColor(color);
        c.drawCircle(x, y, u * (isPressed() ? .68f : .74f), p);
        p.setColor(theme.light ? Color.WHITE : 0xFF06121C);
        c.drawRoundRect(new RectF(x - u * .16f, y - u * .42f, x + u * .16f, y + u * .1f), u * .16f, u * .16f, p);
        p.setStyle(Paint.Style.STROKE);
        p.setStrokeWidth(u * .08f);
        p.setStrokeCap(Paint.Cap.ROUND);
        c.drawArc(new RectF(x - u * .3f, y - u * .3f, x + u * .3f, y + u * .24f), 0, 180, false, p);
        c.drawLine(x, y + u * .24f, x, y + u * .4f, p);
    }
}
