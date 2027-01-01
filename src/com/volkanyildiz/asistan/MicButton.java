package com.volkanyildiz.asistan;

import android.content.Context;
import android.graphics.*;
import android.view.View;

/** Mikrofon düğmesi: dinlerken nabız gibi atar, çevresine ses gücüne bağlı halkalar yayar. big: bilgi panelindeki büyük hâli. */
public class MicButton extends View {
    private final Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final NexusIcon icon = new NexusIcon("mic", 0xFFFFFFFF, 20), stop = new NexusIcon("stop", 0xFFFFFFFF, 20);
    private final boolean big;
    private LinearGradient calm, hot;
    private boolean active;
    private float level;

    MicButton(Context c, boolean big) {
        super(c);
        this.big = big;
        setClickable(true);
        setFocusable(true);
        setContentDescription("Mikrofon");
    }

    public void set(boolean active, float level) {
        if (this.active != active) setContentDescription(active ? "Dinlemeyi durdur" : "Mikrofon");
        this.active = active;
        this.level = level;
        invalidate();
    }

    @Override protected void drawableStateChanged() {
        super.drawableStateChanged();
        invalidate();
    }

    @Override protected void onSizeChanged(int w, int h, int oldW, int oldH) {
        calm = new LinearGradient(0, 0, w, h, 0xFF000000 | FxDraw.TEAL, 0xFF000000 | FxDraw.VIOLET, Shader.TileMode.CLAMP);
        hot = new LinearGradient(0, 0, w, h, 0xFF000000 | FxSkin.listen, 0xFF000000 | FxDraw.TEAL, Shader.TileMode.CLAMP);
    }

    @Override protected void onDraw(Canvas c) {
        float x = getWidth() / 2f, y = getHeight() / 2f, u = Math.min(x, y), d = Nexus.dp(1);
        if (u <= 0) return;
        float beat = active && !Access.still ? 1 + .05f * FxDraw.sin(FxState.t * 8) + .1f * level : 1;
        float b = u * (big ? .6f : .78f) * beat * (isPressed() ? .94f : 1);
        p.setStyle(Paint.Style.STROKE);
        if (active) for (int i = 0; i < 2; i++) {
            float k = FxDraw.frac(FxState.t * .9f + i / 2f);
            p.setStrokeWidth(d * 2);
            p.setColor(FxDraw.argb(210 * (1 - k), FxSkin.listen));
            c.drawCircle(x, y, b + (u - b) * k, p);
        } else if (big) for (int i = 0; i < 2; i++) {
            p.setStrokeWidth(d * (i == 0 ? 1.4f : 1));
            p.setColor(FxDraw.argb(150 - i * 80, i == 0 ? FxDraw.VIOLET : FxDraw.TEAL));
            c.drawCircle(x, y, b + (u - b) * (i == 0 ? .38f : .92f) * (.94f + .06f * FxDraw.sin(FxState.t * 1.4f + i)), p);
        }
        p.setStyle(Paint.Style.FILL);
        boolean strong = active || big || isPressed() || isHovered();
        if (strong) {
            p.setColor(0xFFFFFFFF);
            p.setShader(active ? hot : calm);
            p.setAlpha(active || big ? 255 : 200);
            c.drawCircle(x, y, b, p);
            p.setShader(null);
        } else {
            p.setColor(0x2A8EA0FF);
            c.drawCircle(x, y, b, p);
            p.setStyle(Paint.Style.STROKE);
            p.setStrokeWidth(d);
            p.setColor(0x5A93A6FF);
            c.drawCircle(x, y, b, p);
        }
        NexusIcon mark = active ? stop : icon;
        int s = (int) (b * (big ? .5f : .58f));
        mark.tint(active ? 0xFF04102A : 0xFFFFFFFF);
        mark.setBounds((int) x - s, (int) y - s, (int) x + s, (int) y + s);
        mark.draw(c);
    }
}
