package com.volkanyildiz.asistan;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.view.MotionEvent;
import android.view.View;

public class SimView extends View {
    private final Sim sim;
    private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private long last;

    public SimView(Context c, int mode) {
        super(c);
        sim = new Sim(mode);
    }

    @Override protected void onSizeChanged(int w, int h, int ow, int oh) { sim.size(w, h); }

    @Override protected void onDraw(Canvas canvas) {
        long now = System.nanoTime();
        float dt = last == 0 ? 0 : Math.min((now - last) / 1e9f, .033f);
        last = now;
        sim.step(dt);
        if (sim.mode != Sim.STARS) canvas.drawColor(0xFF0B1026);
        if (sim.mode == Sim.SOLAR) solar(canvas);
        for (Sim.P p : sim.list) {
            paint.setColor(p.color);
            if (sim.mode == Sim.FIREWORKS) paint.setAlpha((int) (255 * Math.max(0, Math.min(1, p.life))));
            if (sim.mode == Sim.STARS) paint.setAlpha((int) (120 + 110 * Math.sin(sim.time * 2 + p.life)));
            if (sim.mode == Sim.STARS) paint.setColor((paint.getColor() & 0xFF000000) | 0x5CE1FF);
            canvas.drawCircle(p.x, p.y, p.r, paint);
        }
        postInvalidateOnAnimation();
    }

    private void solar(Canvas canvas) {
        float cx = getWidth() / 2f, cy = getHeight() / 2f;
        float max = Math.min(cx, cy) * .95f;
        String[] names = {"Merkür", "Venüs", "Dünya", "Mars", "Jüpiter", "Satürn", "Uranüs", "Neptün"};
        float[] years = {.24f, .62f, 1f, 1.88f, 11.86f, 29.46f, 84f, 164.8f};
        int[] colors = {0xFFB0B0B0, 0xFFE8C27A, 0xFF4DA6FF, 0xFFE0603C, 0xFFD9A066, 0xFFE6D28A, 0xFF8FE3E8, 0xFF5C7CFF};
        float[] sizes = {.012f, .019f, .02f, .015f, .046f, .039f, .029f, .028f};
        paint.setColor(0xFFFFC83C);
        canvas.drawCircle(cx, cy, max * .07f, paint);
        paint.setTextSize(max * .045f);
        for (int i = 0; i < 8; i++) {
            float orbit = max * (.15f + i * .115f);
            paint.setStyle(Paint.Style.STROKE);
            paint.setColor(0x33FFFFFF);
            canvas.drawCircle(cx, cy, orbit, paint);
            paint.setStyle(Paint.Style.FILL);
            // Dünya'nın bir yılı 8 saniye
            double a = sim.time * Math.PI * 2 / (8 * years[i]) + i;
            float x = cx + (float) Math.cos(a) * orbit, y = cy + (float) Math.sin(a) * orbit;
            paint.setColor(colors[i]);
            canvas.drawCircle(x, y, max * sizes[i], paint);
            paint.setColor(0xCCFFFFFF);
            canvas.drawText(names[i], x + max * sizes[i], y - max * sizes[i], paint);
        }
    }

    @Override public boolean onTouchEvent(MotionEvent e) {
        if (sim.mode == Sim.STARS || sim.mode == Sim.SOLAR) return false;
        if (e.getActionMasked() == MotionEvent.ACTION_DOWN) sim.burst(e.getX(), e.getY());
        return true;
    }
}
