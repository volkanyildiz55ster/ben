package com.volkanyildiz.asistan;

import android.content.Context;
import android.graphics.*;
import android.view.View;

/** Altıgen kristal mikrofon düğmesi; dinlerken çevresindeki altıgenler ses seviyesiyle büyür. */
public class MicButton extends View {
    private final Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Path path = new Path();
    private final RectF box = new RectF();
    private LinearGradient calm, hot;
    private boolean active;
    private float level;

    public MicButton(Context c) {
        super(c);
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
        calm = new LinearGradient(0, 0, w, h, 0xFF2CF5E0, 0xFF6A4DFF, Shader.TileMode.CLAMP);
        hot = new LinearGradient(0, 0, w, h, 0xFFFF3FC8, 0xFFFF8A4D, Shader.TileMode.CLAMP);
    }

    private void hexagon(float x, float y, float r) {
        path.rewind();
        for (int i = 0; i < 6; i++) {
            double a = i * Math.PI / 3;
            float px = x + (float) Math.cos(a) * r, py = y + (float) Math.sin(a) * r;
            if (i == 0) path.moveTo(px, py); else path.lineTo(px, py);
        }
        path.close();
    }

    @Override protected void onDraw(Canvas c) {
        float x = getWidth() / 2f, y = getHeight() / 2f, u = Math.min(x, y);
        if (u <= 0) return;
        p.setStyle(Paint.Style.STROKE);
        p.setStrokeWidth(u * .04f);
        hexagon(x, y, u * (active ? .84f + .15f * level : .9f));
        p.setColor(active ? 0xCCFF3FC8 : 0x772CF5E0);
        c.drawPath(path, p);
        hexagon(x, y, u * (isPressed() ? .68f : .74f));
        p.setStyle(Paint.Style.FILL);
        p.setColor(Color.WHITE);
        p.setShader(active ? hot : calm);
        c.drawPath(path, p);
        p.setShader(null);
        p.setColor(0xFF050B22);
        box.set(x - u * .14f, y - u * .38f, x + u * .14f, y + u * .09f);
        c.drawRoundRect(box, u * .14f, u * .14f, p);
        p.setStyle(Paint.Style.STROKE);
        p.setStrokeWidth(u * .075f);
        p.setStrokeCap(Paint.Cap.ROUND);
        box.set(x - u * .27f, y - u * .28f, x + u * .27f, y + u * .22f);
        c.drawArc(box, 0, 180, false, p);
        c.drawLine(x, y + u * .22f, x, y + u * .37f, p);
    }
}
