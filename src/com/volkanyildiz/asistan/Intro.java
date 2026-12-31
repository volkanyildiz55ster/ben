package com.volkanyildiz.asistan;

import android.content.Context;
import android.graphics.*;
import android.view.View;
import android.view.ViewGroup;

/** Açılışta 3 boyutlu karşılama: dönen halkalar ve yaklaşan yıldızlar. Dokununca geçilir. */
final class Intro extends View {
    private static final long LENGTH = 2400;
    private final Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Camera camera = new Camera();
    private final Matrix matrix = new Matrix();
    private final int glow;
    private final long start = System.nanoTime();
    private boolean done;

    Intro(Context c, int glow) {
        super(c);
        this.glow = glow & 0x00FFFFFF;
        setClickable(true);
        setOnClickListener(new OnClickListener() {
            public void onClick(View v) { close(); }
        });
    }

    private void close() {
        if (done) return;
        done = true;
        animate().alpha(0).setDuration(300).withEndAction(new Runnable() {
            public void run() {
                if (getParent() != null) ((ViewGroup) getParent()).removeView(Intro.this);
            }
        });
    }

    @Override protected void onDraw(Canvas c) {
        float w = getWidth(), h = getHeight(), cx = w / 2, cy = h * .45f;
        float t = (System.nanoTime() - start) / 1e9f;
        c.drawColor(0xFF03060D);
        p.setStyle(Paint.Style.FILL);
        for (int i = 0; i < 90; i++) {
            float z = 1 - ((i * .137f + t * .45f) % 1);
            double a = i * 2.39996;
            float d = w * (.08f + (i % 11) * .03f) / Math.max(.12f, z);
            p.setColor(((int) (230 * (1 - z)) << 24) | 0xFFFFFF);
            c.drawCircle(cx + (float) Math.cos(a) * d, cy + (float) Math.sin(a) * d, 1 + 4 * (1 - z), p);
        }
        float grow = Math.min(1, t / .9f);
        grow = 1 - (1 - grow) * (1 - grow) * (1 - grow);
        p.setStyle(Paint.Style.STROKE);
        for (int i = 0; i < 3; i++) {
            float r = w * (.2f + i * .08f) * grow;
            camera.save();
            camera.rotateX(i == 1 ? 68 : 62 - i * 14 + t * 40);
            camera.rotateY(t * (90 - i * 25) + i * 60);
            camera.getMatrix(matrix);
            camera.restore();
            matrix.preTranslate(-cx, -cy);
            matrix.postTranslate(cx, cy);
            c.save();
            c.concat(matrix);
            p.setStrokeWidth(w * .022f);
            p.setColor(glow | 0x33000000);
            c.drawCircle(cx, cy, r, p);
            p.setStrokeWidth(w * .007f);
            p.setColor(glow | 0xFF000000);
            for (int k = 0; k < 6; k++) c.drawArc(new RectF(cx - r, cy - r, cx + r, cy + r), k * 60, 42, false, p);
            c.restore();
        }
        p.setStyle(Paint.Style.FILL);
        float core = w * .09f * grow * (1 + .06f * (float) Math.sin(t * 8));
        if (core > 0) {
            p.setShader(new RadialGradient(cx, cy, core * 2, new int[]{0xFFFFFFFF, glow | 0xEE000000, glow},
                    new float[]{0, .4f, 1}, Shader.TileMode.CLAMP));
            c.drawCircle(cx, cy, core * 2, p);
            p.setShader(null);
        }
        p.setTextAlign(Paint.Align.CENTER);
        p.setTypeface(Typeface.create(Typeface.MONOSPACE, Typeface.BOLD));
        int alpha = (int) (255 * Math.max(0, Math.min(1, (t - .6f) / .7f)));
        p.setColor((alpha << 24) | glow);
        p.setTextSize(w * .09f);
        c.drawText("Y I L D I Z", cx, h * .72f, p);
        p.setColor((alpha << 24) | 0xCCCCCC);
        p.setTextSize(w * .04f);
        c.drawText("Kurucu: Volkan Yıldız", cx, h * .77f, p);
        if (t * 1000 > LENGTH) close();
        postInvalidateDelayed(16);
    }
}
