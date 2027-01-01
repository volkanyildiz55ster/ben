package com.volkanyildiz.asistan;

import android.content.Context;
import android.graphics.*;
import android.view.View;

/**
 * Ana ekranın ortasındaki çekirdek: dıştaki kadran gerçek pil yüzdesini, içteki boncuk saniyeyi gösterir;
 * bobinler ve çubuklar dinlerken, düşünürken ve konuşurken canlanır. Dokununca mikrofon açılır.
 */
final class CoreView extends View {
    private static final int TICKS = 100, COILS = 10, NOTCHES = 60;
    private static final Typeface THIN = Typeface.create("sans-serif-light", Typeface.NORMAL);
    private final Paint add = FxDraw.additive();
    private final Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final RectF box = new RectF();
    private final FxRings rings = new FxRings();
    private final float[] ticks = new float[TICKS * 4], notches = new float[NOTCHES * 4];
    private final float d;
    private float spin, born = -9;
    /** Çekirdeğin sahnedeki yeri ve yarıçapı (piksel); StageLayout belirler. */
    private float cx, cy, r;
    /** Kartlardan çekirdeğe uzanan bağlantı çizgileri: x1, y1, x2, y2. */
    private float[] leads = {};

    CoreView(Context c) {
        super(c);
        d = c.getResources().getDisplayMetrics().density;
    }

    void place(float x, float y, float radius, float[] lines) {
        cx = x;
        cy = y;
        r = radius;
        leads = lines;
        for (int i = 0; i < TICKS; i++) spoke(ticks, i, TICKS, i % 10 == 0 ? .925f : .955f, 1);
        for (int i = 0; i < NOTCHES; i++) spoke(notches, i, NOTCHES, .5f, i % 5 == 0 ? .535f : .518f);
        invalidate();
    }

    /** Merkezden dışa doğru, tepeden başlayıp saat yönünde ilerleyen çizgi. */
    private void spoke(float[] out, int i, int n, float in, float end) {
        double a = i * 2 * Math.PI / n - Math.PI / 2;
        float x = (float) Math.cos(a) * r, y = (float) Math.sin(a) * r;
        out[i * 4] = x * in;
        out[i * 4 + 1] = y * in;
        out[i * 4 + 2] = x * end;
        out[i * 4 + 3] = y * end;
    }

    /** Asistan durumu değişince çağrılır. */
    Runnable changed;

    void setState(int s) {
        boolean differs = FxState.state != s;
        if (s == FxState.SPEAKING && differs) rings.pulse();
        FxState.state = s;
        FxSound.sync();
        invalidate();
        if (differs && changed != null) changed.run();
    }

    /** Yanıt geldiğinde (ses kapalı olsa da) halka yayar. */
    void answered() { rings.pulse(); }

    /** Açılışta halkalar sıfırdan dolarak kurulur. */
    void arrive() { born = FxState.t; }

    void drag(float dx, float dy, boolean down) {
        spin = (spin + (dx + dy) * 40) % 360;
        invalidate();
    }

    void burst(float x, float y) {
        rings.burst(x, y);
        invalidate();
    }

    private void arc(Canvas c, float radius, float from, float sweep, float width, int color) {
        box.set(-radius, -radius, radius, radius);
        add.setStyle(Paint.Style.STROKE);
        add.setStrokeWidth(width);
        add.setColor(color);
        c.drawArc(box, from, sweep, false, add);
    }

    @Override protected void onDraw(Canvas c) {
        if (r <= 0) return;
        float t = FxState.t, turn = FxState.phase * 9 % 360, loud = FxState.loud, age = (t - born) / 1.1f;
        float grow = age < 0 || age >= 1 ? 1 : 1 - (1 - age) * (1 - age) * (1 - age);
        int tone = FxState.color(), state = FxState.state;
        boolean voice = state == FxState.LISTENING || state == FxState.SPEAKING;
        float leanX = Math.max(-1, Math.min(1, FxState.tiltX)) * 5 * d, leanY = Math.max(-1, Math.min(1, FxState.tiltY)) * 5 * d;
        if (Access.still) leanX = leanY = 0;

        for (int i = 0; i + 3 < leads.length; i += 4) {
            FxDraw.line(c, add, leads[i], leads[i + 1], leads[i + 2], leads[i + 3], d, FxDraw.argb(150 * grow, FxDraw.TEAL));
            add.setStyle(Paint.Style.FILL);
            c.drawCircle(leads[i + 2], leads[i + 3], 2 * d, add);
        }
        FxDraw.light(c, add, state == FxState.THINKING ? 3 : 1, cx, cy, r * 1.3f, r * 1.3f, 70 + 70 * FxState.energy + 50 * loud);
        rings.draw(c, add, cx, cy, r * .62f, d);

        // Dış kadran: yanan çizgi sayısı pil yüzdesidir
        c.save();
        c.translate(cx - leanX, cy - leanY);
        int lit = Math.round(FxState.battery * grow * TICKS / 100f) * 4;
        add.setStyle(Paint.Style.STROKE);
        add.setStrokeWidth(1.5f * d);
        add.setColor(FxDraw.argb(55, FxDraw.TEAL));
        c.drawLines(ticks, lit, ticks.length - lit, add);
        add.setColor(FxDraw.argb(235, FxState.battery <= 20 ? 0xFF6B5E : FxDraw.TEAL));
        c.drawLines(ticks, 0, lit, add);

        // Kalın parçalı halka ve ters dönen ince halka
        float thick = r * .04f;
        arc(c, r * .88f, 0, 360, .8f * d, FxDraw.argb(70, FxDraw.TEAL));
        arc(c, r * .88f, turn + spin, 74 * grow, thick, FxDraw.argb(200, tone));
        arc(c, r * .88f, turn + spin + 84, 14 * grow, thick, FxDraw.argb(120, tone));
        arc(c, r * .88f, turn + spin + 176, 46 * grow, thick, FxDraw.argb(150, FxDraw.BLUE));
        arc(c, r * .88f, turn + spin + 262, 30 * grow, thick * .5f, FxDraw.argb(200, tone));
        arc(c, r * .80f, -turn * 2 + spin, 118 * grow, 1.4f * d, FxDraw.argb(190, tone));
        arc(c, r * .80f, -turn * 2 + spin + 180, 64 * grow, 1.4f * d, FxDraw.argb(120, tone));
        c.restore();

        c.save();
        c.translate(cx, cy);
        if (voice && Fx.on(Fx.SPECTRUM)) spectrum(c, t, loud, tone);
        // Bobinler: düşünürken ışık sırayla dolaşır, seste hepsi birden parlar
        for (int i = 0; i < COILS; i++) {
            float chase = 1 - FxDraw.frac(FxState.phase * .22f - i / (float) COILS);
            float power = state == FxState.THINKING || state == FxState.LOCATING ? .15f + .85f * chase * chase
                    : .42f + .58f * loud * Math.abs(FxDraw.sin(t * 7 + i * 1.9f)) + .06f * FxDraw.sin(t * 1.6f);
            float from = i * 360f / COILS - 90 + 5, sweep = (360f / COILS - 10) * grow;
            arc(c, r * .665f, from, sweep, r * .12f, FxDraw.argb(150 * power, tone));
            arc(c, r * .725f, from, sweep, 1.4f * d, FxDraw.argb(90 + 165 * power, FxDraw.ICE));
            arc(c, r * .605f, from, sweep, d, FxDraw.argb(60 + 120 * power, tone));
        }
        c.restore();

        // İç kadran: boncuk gerçek saniyeyi gösterir
        c.save();
        c.translate(cx + leanX, cy + leanY);
        p.setShader(null);
        p.setStyle(Paint.Style.FILL);
        p.setColor(0x8C000000 | (FxSkin.background[0] & 0xFFFFFF));
        c.drawCircle(0, 0, r * .55f, p);
        FxDraw.light(c, add, state == FxState.THINKING ? 3 : 0, 0, 0, r * .56f, r * .56f, 34 + 110 * loud);
        arc(c, r * .55f, 0, 360, 1.6f * d, FxDraw.argb(220, tone));
        add.setStrokeWidth(d);
        add.setColor(FxDraw.argb(130, FxDraw.TEAL));
        c.drawLines(notches, add);
        float second = System.currentTimeMillis() % 60000 / 1000f * 6;
        arc(c, r * .55f, -90, second, 3.2f * d, FxDraw.argb(120, FxDraw.ICE));
        float a = (float) Math.toRadians(second - 90);
        add.setStyle(Paint.Style.FILL);
        add.setColor(FxDraw.argb(255, FxDraw.ICE));
        c.drawCircle(FxDraw.cos(a) * r * .55f, FxDraw.sin(a) * r * .55f, 3.4f * d, add);

        p.setTextAlign(Paint.Align.CENTER);
        label(c, FxState.clock, THIN, r * .3f, r * .04f, 0xFF000000 | FxDraw.ICE);
        float size = Math.max(r * .1f, 11 * d);
        label(c, FxState.NAMES[state], FxDraw.SANS_BOLD, size, Math.max(r * .2f, r * .07f + size), 0xFF000000 | tone);
        if (state == FxState.IDLE && r > 90 * d) label(c, "Dokun ve konuş", Typeface.SANS_SERIF, r * .082f, r * .32f, FxSkin.dim);
        c.restore();
    }

    private void label(Canvas c, String s, Typeface face, float size, float y, int color) {
        p.setTypeface(face);
        p.setTextSize(size);
        float w = p.measureText(s), room = r * .88f;
        if (w > room) p.setTextSize(size * room / w);
        p.setColor(color);
        c.drawText(s, 0, y, p);
    }

    /** Ses spektrumu: bobinlerin dışına doğru uzayan çubuklar. Düşükte az çubuk. */
    private void spectrum(Canvas c, float t, float loud, int tone) {
        int n = FxLevel.level == 0 ? 24 : FxLevel.level == 1 ? 60 : 90;
        for (int i = 0; i < n; i++) {
            float wave = .25f + .75f * Math.abs(FxDraw.sin(t * 9 + i * 1.7f) * FxDraw.cos(t * 4 + i * .6f));
            float a = i * 6.28319f / n, x = FxDraw.cos(a) * r, y = FxDraw.sin(a) * r, end = .755f + .012f + .16f * loud * wave;
            FxDraw.line(c, add, x * .755f, y * .755f, x * end, y * end, r * 2.1f / n, FxDraw.argb(220, tone));
        }
    }
}
