package com.volkanyildiz.asistan;

import android.content.Context;
import android.graphics.*;

/**
 * Ana ekrandaki robot sahnesi. Resim hazırdır; göğüs çekirdeği, gözler, göstergeler ve platform ışıkları asistanın
 * gerçek durumuna göre üstüne canlı çizilir. Ölçüler 756 x 370 birimlik sahneye göredir.
 */
final class RobotScene {
    static final float W = 756, H = 370, CX = 378, CY = 184.5f, REACH = 134;
    private static final int MINT = 0x7DFFD0;
    private final Bitmap art;
    private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG | Paint.FILTER_BITMAP_FLAG), add = FxDraw.additive(), line = FxDraw.additive();
    private final RectF box = new RectF(0, 0, W, H);
    private final RectF oval = new RectF();
    private final Shader core;

    private RobotScene(Bitmap art) {
        this.art = art;
        core = glow(0x58FFC0);
        line.setStyle(Paint.Style.STROKE);
        line.setStrokeCap(Paint.Cap.ROUND);
    }

    /** Resim açılamazsa null döner; ana ekran o zaman küreyi gösterir. */
    static RobotScene load(Context c) {
        try {
            BitmapFactory.Options o = new BitmapFactory.Options();
            o.inMutable = true;
            if (c.getResources().getDisplayMetrics().widthPixels <= 756) o.inSampleSize = 2;
            java.io.InputStream in = c.getAssets().open("robot-sahne.webp");
            Bitmap b;
            try { b = BitmapFactory.decodeStream(in, null, o); } finally { in.close(); }
            if (b == null) return null;
            b.setHasAlpha(true);
            feather(b);
            return new RobotScene(b);
        } catch (Exception e) { return null; }
        catch (OutOfMemoryError e) { return null; }
    }

    /** Kenarlar saydamlaşır; sahne her temanın gökyüzüne karışır. */
    private static void feather(Bitmap b) {
        Canvas c = new Canvas(b);
        Paint p = new Paint();
        p.setXfermode(new PorterDuffXfermode(PorterDuff.Mode.DST_IN));
        float w = b.getWidth(), h = b.getHeight();
        p.setShader(new LinearGradient(0, 0, 0, h, new int[]{0, 0x60000000, 0xFF000000, 0xFF000000, 0x70000000, 0}, new float[]{0, .07f, .2f, .84f, .93f, 1}, Shader.TileMode.CLAMP));
        c.drawRect(0, 0, w, h, p);
        p.setShader(new LinearGradient(0, 0, w, 0, new int[]{0, 0x38000000, 0xB0000000, 0xFF000000, 0xFF000000, 0xB0000000, 0x38000000, 0}, new float[]{0, .09f, .18f, .28f, .74f, .84f, .93f, 1}, Shader.TileMode.CLAMP));
        c.drawRect(0, 0, w, h, p);
    }

    private static Shader glow(int rgb) {
        return new RadialGradient(0, 0, 1, new int[]{0xFF000000 | rgb, 0x70000000 | rgb, 0x22000000 | rgb, rgb}, new float[]{0, .3f, .64f, 1}, Shader.TileMode.CLAMP);
    }

    private void light(Canvas c, Shader s, float x, float y, float rx, float ry, float alpha) {
        if (alpha < 2) return;
        c.save();
        c.translate(x, y);
        c.scale(rx, ry);
        add.setStyle(Paint.Style.FILL);
        add.setColor(0xFFFFFFFF);
        add.setShader(s);
        add.setAlpha(Math.min(255, (int) alpha));
        c.drawCircle(0, 0, 1, add);
        add.setShader(null);
        c.restore();
    }

    private void arc(Canvas c, float x, float y, float rx, float ry, float from, float sweep, float width, int color) {
        oval.set(x - rx, y - ry, x + rx, y + ry);
        line.setStrokeWidth(width);
        line.setColor(color);
        c.drawArc(oval, from, sweep, false, line);
    }

    /** x, y: göğsün yeri; r: dokunma yarıçapı. tone: durumun rengi, mood: o rengin parlaması. */
    void draw(Canvas c, float x, float y, float r, float show, int tone, Shader mood, boolean pressed) {
        float t = FxState.t, busy = Math.min(1, Math.max(FxState.alarm * 1.6f, Math.max(FxState.listen, Math.max(FxState.think, FxState.speak))));
        float loud = FxState.loud * Math.max(FxState.listen, FxState.speak), u = r / REACH * (1 + .006f * FxDraw.sin(t * .9f)) * (pressed ? .985f : 1);
        int mint = FxDraw.mix(MINT, tone, busy);
        c.save();
        c.translate(x + FxState.tiltX * 3 * u, y + FxState.tiltY * 2 * u);
        c.scale(u, u);
        c.translate(-CX, -CY);
        paint.setAlpha((int) (255 * show));
        c.drawBitmap(art, null, box, paint);

        // Arkadaki hale ve göğüs çekirdeği: beklerken yeşil, çalışırken durumun rengi
        float pulse = .5f + .5f * FxDraw.sin(t * (1.7f + FxState.think * 3));
        light(c, mood, CX, 176, 190, 170, show * busy * (80 + 60 * loud));
        light(c, core, CX, 184.5f, 46, 46, show * (1 - busy) * (60 + 70 * pulse));
        light(c, mood, CX, 184.5f, 52 + 34 * loud, 52 + 34 * loud, show * busy * (150 + 70 * pulse));
        // Gözler: ışıldar, arada kırpılır
        float blink = (t + 2) % 5.3f;
        boolean shut = blink < .13f && !Access.still && FxState.listen < .5f;
        for (int i = 0; i < 2; i++) {
            float ex = i == 0 ? 347.5f : 408;
            if (shut) {
                paint.setColor(0xFF1B3B22);
                paint.setAlpha((int) (255 * show));
                c.drawCircle(ex, 109.5f, 10, paint);
                paint.setColor(0xFFFFFFFF);
                line.setStrokeWidth(2);
                line.setColor(FxDraw.argb(220 * show, mint));
                c.drawLine(ex - 7, 110, ex + 7, 110, line);
            } else light(c, busy > .5f ? mood : core, ex, 109.5f, 24, 24, show * (70 + 40 * pulse + 110 * busy));
        }
        // Baş ile gövde arasındaki ışık, konuşurken sesle parlar
        light(c, busy > .5f ? mood : core, CX, 141.5f, 76, 9 + 10 * loud, show * (40 + 200 * loud));
        gauges(c, show, mint);
        platform(c, show, mint, t);
        if (FxState.listen > .02f) for (int i = 0; i < 3; i++) {
            float k = FxDraw.frac(t * .55f + i / 3f), far = 30 + 130 * k;
            arc(c, CX, 184.5f, far, far, 0, 360, 3 - 2 * k, FxDraw.argb(170 * show * (1 - k) * FxState.listen * (.45f + .55f * FxState.loud), tone));
        }
        c.restore();
    }

    /** İki yandaki yuvarlak göstergelerin dönen yayları; düşünürken hızlanır. */
    private void gauges(Canvas c, float show, int mint) {
        float spin = FxState.phase * 34 % 360;
        int bright = FxDraw.argb(170 * show, mint), soft = FxDraw.argb(90 * show, mint);
        arc(c, 255.5f, 75.5f, 33, 33, spin, 74, 1.6f, bright);
        arc(c, 255.5f, 75.5f, 33, 33, spin + 180, 40, 1.6f, soft);
        arc(c, 255.5f, 75.5f, 15, 15, -spin * 2 % 360, 110, 1.3f, bright);
        arc(c, 493, 60.5f, 30, 30, -spin, 88, 1.6f, bright);
        arc(c, 493, 60.5f, 30, 30, 150 - spin, 36, 1.6f, soft);
    }

    /** Platformda dolaşan ışık ve yükselen ışık tozu. */
    private void platform(Canvas c, float show, int mint, float t) {
        float run = FxState.phase * 46 % 360;
        light(c, core, CX, 302, 110, 20, show * (34 + 50 * FxState.energy));
        for (int k = 0; k < 4; k++) {
            arc(c, 377, 302.5f, 87, 14.5f, run - k * 13, -14, 2.2f - k * .4f, FxDraw.argb((190 - k * 44) * show, mint));
            arc(c, 370, 335, 168, 35, 180 - run * .6f + k * 9, 10, 2 - k * .35f, FxDraw.argb((190 - k * 44) * show, 0x7FB4FF));
        }
        if (Access.still) return;
        int n = FxLevel.particles() / 3;
        add.setStyle(Paint.Style.FILL);
        for (int i = 0; i < n; i++) {
            float seed = FxDraw.frac(i * .618034f), life = FxDraw.frac(seed * 5 + t * (.08f + .1f * seed)), side = FxDraw.frac(i * .7548f) * 2 - 1;
            add.setColor(FxDraw.argb(200 * show * Math.min(1, life * 6) * (1 - life), i % 3 == 0 ? 0xFFFFFF : mint));
            c.drawCircle(CX + side * (78 + 70 * life), 300 - 190 * life, .8f + 1.1f * seed, add);
        }
    }
}
