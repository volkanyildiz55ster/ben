package com.volkanyildiz.asistan;

import android.content.Context;
import android.graphics.*;
import android.os.SystemClock;
import android.view.View;

/** Ark çekirdek: farklı hız ve yönlerde dönen bölmeli halkalar, nefes alan ışık ve "NX" amblemi. */
final class ArkCoreView extends View {
    private static final int RINGS = 4;
    private static final float[] RADIUS = {.97f, .80f, .64f, .49f};
    private static final float[] SPEED = {9, -16, 26, -38};
    private static final int[] PARTS = {48, 6, 12, 3};

    private final Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint glow = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Path[] rings = new Path[RINGS];
    private final float[] turn = new float[RINGS];
    private final RectF box = new RectF();
    private float cx, cy, r, level;
    private long last;
    private boolean running;
    private int strength = 1;
    private float intro = 1;
    private final Path sector = new Path();
    private final PersonaArt art = new PersonaArt();
    private int persona, personaColor;
    private int color = 0xFF2CF5E0, light = 0xFF2CF5E0;

    ArkCoreView(Context c) {
        super(c);
        setClickable(true);
        setContentDescription("Konuş");
        for (int i = 0; i < RINGS; i++) rings[i] = new Path();
    }

    void theme(ArkTheme t) {
        color = t.ring;
        light = t.core;
        shade();
        invalidate();
    }

    private void shade() {
        glow.setShader(new RadialGradient(cx, cy, Math.max(1, r * .5f), new int[]{0xFFFFFFFF, light, light & 0x00FFFFFF},
                new float[]{0, .35f, 1}, Shader.TileMode.CLAMP));
    }

    /** Efekt yoğunluğu: düşükte halkalar yavaşlar, parlama kapanır. */
    void strength(int s) {
        strength = s;
        invalidate();
    }

    /** Açılışta halkalar sırayla çizilir; 1 tamamlanmış hâl. */
    void intro(float t) {
        intro = t;
        invalidate();
    }

    /** Atlas, Bekçi, Titan kendi görünümünü çizer; 0 ise ark halkaları. */
    void persona(int style, int color) {
        persona = style;
        personaColor = color;
        invalidate();
    }

    void run(boolean on) {
        running = on;
        last = 0;
        if (on) invalidate();
    }

    /** Mikrofon ses seviyesi 0..1; dinlemiyorken 0. */
    void level(float l) {
        level = l;
        invalidate();
    }

    /** Çekirdek yarıçapı; dışındaki alan uygulama halkasınındır. */
    static float radius(int w, int h) { return Math.min(w, h) * .26f; }

    /** Yalnızca çekirdeğin üstüne dokununca mikrofon açılır. */
    @Override public boolean onTouchEvent(android.view.MotionEvent e) {
        if (e.getActionMasked() == android.view.MotionEvent.ACTION_DOWN && Math.hypot(e.getX() - cx, e.getY() - cy) > r) return false;
        return super.onTouchEvent(e);
    }

    @Override protected void onSizeChanged(int w, int h, int ow, int oh) {
        cx = w / 2f;
        cy = h / 2f;
        r = radius(w, h);
        for (int i = 0; i < RINGS; i++) {
            rings[i].reset();
            float rr = r * RADIUS[i];
            box.set(cx - rr, cy - rr, cx + rr, cy + rr);
            float step = 360f / PARTS[i];
            for (int n = 0; n < PARTS[i]; n++) rings[i].addArc(box, n * step, step * (i == 0 ? .35f : .72f));
        }
        shade();
    }

    @Override protected void onDraw(Canvas c) {
        long now = SystemClock.uptimeMillis();
        float dt = last == 0 ? 0 : Math.min(.05f, (now - last) / 1000f);
        last = now;
        float breath = .5f + .5f * (float) Math.sin(now / 700.0);
        float speed = strength == 0 ? .4f : strength == 1 ? 1 : 1.4f;
        c.save();
        c.scale(1 + level * .12f, 1 + level * .12f, cx, cy);
        if (persona > 0) {
            art.draw(c, persona, personaColor, cx, cy, r, strength == 0 ? now / 2 : now, Math.min(1, intro * 1.5f));
            c.restore();
            if (running) postInvalidateOnAnimation();
            return;
        }
        for (int i = 0; i < RINGS; i++) {
            float drawn = Math.max(0, Math.min(1, intro * 2.2f - i * .3f));
            if (drawn <= 0) continue;
            turn[i] = (turn[i] + SPEED[i] * speed * dt * (1 + level * 3)) % 360;
            p.setStyle(Paint.Style.STROKE);
            p.setColor(color);
            p.setStrokeWidth(r * (i == 0 ? .05f : i == 1 ? .09f : i == 2 ? .035f : .06f));
            p.setAlpha(i == 0 ? 110 : 200 - i * 20);
            c.save();
            if (drawn < 1) {
                sector.reset();
                sector.moveTo(cx, cy);
                box.set(cx - r * 1.1f, cy - r * 1.1f, cx + r * 1.1f, cy + r * 1.1f);
                sector.arcTo(box, -90, 359.9f * drawn);
                sector.close();
                c.clipPath(sector);
            }
            c.rotate(turn[i], cx, cy);
            c.drawPath(rings[i], p);
            c.restore();
        }
        p.setStrokeWidth(1.5f);
        p.setAlpha(90);
        c.drawCircle(cx, cy, r * .88f, p);
        c.drawCircle(cx, cy, r * .72f, p);
        float grow = (1 + .08f * breath + level * .5f) * Math.min(1, intro * 1.5f);
        p.setStyle(Paint.Style.FILL);
        if (strength == 0) { // parlama yok: düz çekirdek
            p.setColor(light);
            p.setAlpha(230);
            c.drawCircle(cx, cy, r * .3f * grow, p);
        } else {
            glow.setAlpha((int) (150 + 80 * breath));
            c.save();
            c.scale(grow, grow, cx, cy);
            c.drawCircle(cx, cy, r * (strength == 2 ? .58f : .5f), glow);
            c.restore();
        }
        p.setColor(0xFF04121C);
        p.setTextAlign(Paint.Align.CENTER);
        p.setTypeface(Typeface.DEFAULT_BOLD);
        p.setTextSize(r * .23f);
        c.drawText("NX", cx, cy + r * .08f, p);
        c.restore();
        if (running) postInvalidateOnAnimation();
    }
}
