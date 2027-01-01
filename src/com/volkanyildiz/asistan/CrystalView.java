package com.volkanyildiz.asistan;

import android.content.Context;
import android.graphics.*;
import android.view.View;
import java.io.InputStream;

/** Ortadaki robot: ışıklı platformda durur, yanında dönen küre; dinlerken ve konuşurken ışıkları canlanır. */
final class CrystalView extends View {
    private static Bitmap robot;
    private final Paint add = FxDraw.additive();
    private final Paint p = new Paint(Paint.ANTI_ALIAS_FLAG | Paint.FILTER_BITMAP_FLAG);
    private final RectF box = new RectF();
    private final FxRings rings = new FxRings();
    private final float d;
    private float dragX, last;
    /** Robotun başı karşılama kartının altında kalsın diye üstte bırakılan boşluk (piksel). */
    float headroom;
    private boolean held;

    CrystalView(Context c) {
        super(c);
        d = c.getResources().getDisplayMetrics().density;
        if (robot == null) try {
            InputStream in = c.getAssets().open("robot.png");
            robot = BitmapFactory.decodeStream(in);
            in.close();
        } catch (java.io.IOException e) { /* görsel okunamazsa platform yine çizilir */ }
    }

    /** Asistan durumu değişince çağrılır. */
    Runnable changed;

    void setState(int s) {
        boolean differs = FxState.state != s;
        if (s == FxState.SPEAKING && FxState.state != s) rings.pulse();
        FxState.state = s;
        FxSound.sync();
        invalidate();
        if (differs && changed != null) changed.run();
    }

    /** Yanıt geldiğinde (ses kapalı olsa da) halka yayar. */
    void answered() { rings.pulse(); }

    void drag(float dx, float dy, boolean down) {
        held = down;
        dragX += dx;
        invalidate();
    }

    void burst(float x, float y) {
        rings.burst(x, y);
        invalidate();
    }

    @Override protected void onDraw(Canvas c) {
        scene(c);
        FxSpectrum.draw(c, add, getWidth(), getHeight() - 30 * d, d);
    }

    private void scene(Canvas c) {
        float w = getWidth(), h = getHeight(), t = FxState.t, loud = FxState.loud, energy = FxState.energy;
        if (w <= 0 || h <= 0) return;
        float dt = Math.max(0, Math.min(.1f, t - last));
        last = t;
        if (!held) dragX *= (float) Math.exp(-dt * 2);
        int tone = FxState.state == FxState.LISTENING ? 0x2FE6A0 : Hud.EDGE;
        float cx = w * .46f, base = h - 46 * d, tall = Math.max(0, Math.min(base - headroom, w * 1.4f));
        float sway = Math.max(-1, Math.min(1, dragX + FxState.tiltX * .3f)) * 10 * d;

        FxDraw.light(c, add, 2, cx, h * .5f, w * .42f, h * .45f, 80 + 60 * energy);
        // Platform halkaları
        for (int i = 0; i < 4; i++) {
            float rx = w * (.13f + i * .058f), ry = rx * .24f;
            box.set(cx - rx, base - ry, cx + rx, base + ry);
            add.setStyle(Paint.Style.STROKE);
            add.setStrokeWidth((i == 0 ? 3 : 1.3f) * d);
            add.setColor(FxDraw.argb(230 - i * 50, tone));
            if (i % 2 == 0) c.drawOval(box, add);
            else for (int a = 0; a < 6; a++) c.drawArc(box, a * 60 + t * (i == 1 ? 28 : -20), 38, false, add);
        }
        FxDraw.light(c, add, 0, cx, base, w * .26f, w * .07f, 170 + 70 * loud);
        rings.draw(c, add, cx, h * .45f, w * .2f, d);

        float globe = Math.min(w * .12f, h * .11f);
        globe(c, globe, w * .16f, h - 40 * d - globe, t);

        if (robot != null) {
            float bob = Access.still ? 0 : FxDraw.sin(t * 1.4f) * 2.5f * d;
            float rw = tall * robot.getWidth() / robot.getHeight();
            box.set(cx - rw / 2 + sway, base - tall * .985f + bob, cx + rw / 2 + sway, base + tall * .015f + bob);
            c.drawBitmap(robot, null, box, p);
            // göğüs yıldızının nabzı
            float glow = tall * (.06f + .035f * loud + .008f * FxDraw.sin(t * 3));
            FxDraw.light(c, add, FxState.state == FxState.LISTENING ? 0 : 2, cx + sway + rw * .025f, box.top + tall * .262f, glow, glow, 190);
        }

        // Durum plakası
        float pw = Math.min(w * .56f, 240 * d), top = h - 36 * d;
        Hud.frame(c, p, cx - pw / 2, top, cx + pw / 2, h - 3 * d, 10 * d, Hud.CYAN, d, false);
        p.setTypeface(FxDraw.SANS_BOLD);
        p.setTextAlign(Paint.Align.CENTER);
        p.setTextSize(12 * d);
        p.setColor(0xFF000000 | Hud.CYAN);
        c.drawText("YILDIZ SESLİ ASİSTAN", cx, top + 15 * d, p);
        p.setTextSize(8.5f * d);
        p.setColor(Hud.TEXT);
        c.drawText(FxState.NAMES[FxState.state] + "  •  DOKUN VE KONUŞ", cx, top + 27 * d, p);
    }

    private void globe(Canvas c, float r, float x, float y, float t) {
        add.setStyle(Paint.Style.STROKE);
        add.setStrokeWidth(d);
        FxDraw.light(c, add, 2, x, y, r * 1.4f, r * 1.4f, 120);
        add.setColor(FxDraw.argb(230, Hud.CYAN));
        c.drawCircle(x, y, r, add);
        add.setColor(FxDraw.argb(120, Hud.CYAN));
        for (int i = 0; i < 6; i++) {
            float rx = r * Math.abs(FxDraw.cos(t * .4f + i * .5236f));
            box.set(x - rx, y - r, x + rx, y + r);
            c.drawOval(box, add);
        }
        for (int i = -2; i <= 2; i++) {
            float yy = y + i * r * .32f, half = (float) Math.sqrt(Math.max(0, r * r - (yy - y) * (yy - y)));
            c.drawLine(x - half, yy, x + half, yy, add);
        }
        add.setColor(FxDraw.argb(200, Hud.EDGE));
        box.set(x - r * 1.35f, y - r * .35f, x + r * 1.35f, y + r * .35f);
        c.drawArc(box, t * 40, 250, false, add);
        box.set(x - r * .9f, y + r * 1.05f, x + r * .9f, y + r * 1.3f);
        c.drawOval(box, add);
    }
}
