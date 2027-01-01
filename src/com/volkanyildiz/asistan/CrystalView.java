package com.volkanyildiz.asistan;

import android.content.Context;
import android.graphics.*;
import android.view.View;

/**
 * Ortadaki kristal: köşeler 3B tanımlıdır, her karede döndürülüp 2B'ye izdüşürülür.
 * Dinlerken ses seviyesine göre titrer ve renk değiştirir; cevapta halkalar yayar.
 */
final class CrystalView extends View {
    private static final float[][] ICO = new float[12][3];
    private static final int[][] EDGES = new int[30][2];
    private static final float[][] GEM = new float[8][3];
    private static final int[][] FACES = new int[12][3];
    private static final float[][] OCT = {{1, 0, 0}, {0, 1, 0}, {-1, 0, 0}, {0, -1, 0}, {0, 0, 1}, {0, 0, -1}};
    private static final int[][] OCT_EDGES = {{0, 1}, {1, 2}, {2, 3}, {3, 0}, {4, 0}, {4, 1}, {4, 2}, {4, 3}, {5, 0}, {5, 1}, {5, 2}, {5, 3}};

    static {
        float g = 1.618034f, n = (float) Math.sqrt(1 + g * g);
        float[][] v = {{-1, g, 0}, {1, g, 0}, {-1, -g, 0}, {1, -g, 0}, {0, -1, g}, {0, 1, g}, {0, -1, -g}, {0, 1, -g},
                {g, 0, -1}, {g, 0, 1}, {-g, 0, -1}, {-g, 0, 1}};
        for (int i = 0; i < 12; i++) for (int k = 0; k < 3; k++) ICO[i][k] = v[i][k] / n;
        int e = 0;
        for (int i = 0; i < 12; i++)
            for (int j = i + 1; j < 12; j++) {
                float x = v[i][0] - v[j][0], y = v[i][1] - v[j][1], z = v[i][2] - v[j][2];
                if (x * x + y * y + z * z < 4.1f) { EDGES[e][0] = i; EDGES[e][1] = j; e++; }
            }
        GEM[0] = new float[]{0, -.9f, 0};
        GEM[1] = new float[]{0, .9f, 0};
        for (int i = 0; i < 6; i++) {
            double a = i * Math.PI / 3;
            float r = i % 2 == 0 ? .56f : .4f, y = i % 2 == 0 ? -.14f : .16f;
            GEM[2 + i] = new float[]{(float) Math.cos(a) * r, y, (float) Math.sin(a) * r};
            FACES[i * 2] = new int[]{0, 2 + i, 2 + (i + 1) % 6};
            FACES[i * 2 + 1] = new int[]{1, 2 + (i + 1) % 6, 2 + i};
        }
    }

    private final float[][] ico = new float[12][3], gem = new float[8][3], oct = new float[6][3];
    private final Paint add = FxDraw.additive();
    private final Path path = new Path();
    private final FxParticles particles = new FxParticles();
    private final FxRings rings = new FxRings();
    private final float d;
    private LinearGradient beam;
    private float dragX, dragY, tint, last;
    private boolean held;
    /** Robot temasının sahnesi; diğer temalarda yok. */
    final ArmorScene armor;

    CrystalView(Context c) {
        super(c);
        d = c.getResources().getDisplayMetrics().density;
        armor = FxSkin.skin == FxSkin.ARMOR ? new ArmorScene(c.getResources()) : null;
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
        dragY = Math.max(-1f, Math.min(1f, dragY + dy));
        invalidate();
    }

    void burst(float x, float y) {
        rings.burst(x, y);
        invalidate();
    }

    @Override protected void onSizeChanged(int w, int h, int oldW, int oldH) {
        beam = new LinearGradient(0, h * .42f, 0, h * .85f, FxDraw.BLUE, 0x66000000 | FxDraw.BLUE, Shader.TileMode.CLAMP);
    }

    private static void turn(float[][] in, float[][] out, float ry, float rx, float cx, float cy, float scale) {
        float cosY = FxDraw.cos(ry), sinY = FxDraw.sin(ry), cosX = FxDraw.cos(rx), sinX = FxDraw.sin(rx);
        for (int i = 0; i < in.length; i++) {
            float x = in[i][0] * cosY + in[i][2] * sinY, z = -in[i][0] * sinY + in[i][2] * cosY;
            float y = in[i][1] * cosX - z * sinX;
            z = in[i][1] * sinX + z * cosX;
            float k = 4 / (4 - z);
            out[i][0] = cx + x * scale * k;
            out[i][1] = cy + y * scale * k;
            out[i][2] = z;
        }
    }

    /** Dinlerken bütün renkler yeşile kayar. */
    private int color(float k) { return FxDraw.mix(FxDraw.holo(k), FxSkin.listen, tint); }

    @Override protected void onDraw(Canvas c) {
        scene(c);
        if (armor != null) {
            // Çubuklar robotun ayaklarının önünde, tabelanın üstünde
            float d = getResources().getDisplayMetrics().density, w = armor.room.width() * 1.7f;
            c.save();
            c.translate(armor.room.centerX() - w / 2, 0);
            FxSpectrum.draw(c, add, w, armor.room.bottom - 34 * d, d);
            c.restore();
            return;
        }
        FxSpectrum.draw(c, add, getWidth(), getHeight(), getResources().getDisplayMetrics().density);
    }

    private void scene(Canvas c) {
        float w = getWidth(), h = getHeight(), t = FxState.t, loud = FxState.loud, energy = FxState.energy;
        if (w <= 0 || h <= 0) return;
        float dt = Math.max(0, Math.min(.1f, t - last));
        last = t;
        tint += ((FxState.state == FxState.LISTENING ? .75f : 0) - tint) * Math.min(1, dt * 5);
        if (!held) {
            float back = (float) Math.exp(-dt * .9);
            dragX *= back;
            dragY *= back;
        }
        if (armor != null) {
            armor.draw(c, add, rings, dragX);
            return;
        }
        float cx = w / 2, cy = h * (h > w * .7f ? .43f : .41f), r = Math.min(w * .27f, h * (h > w * .7f ? .29f : .27f));
        float base = cy + r * 1.42f;
        cy += FxDraw.sin(t * 1.1f) * r * .045f;
        // Ses titreşimi
        float shake = FxState.state == FxState.LISTENING ? loud * r * .045f : 0;
        float x = cx + FxDraw.sin(t * 53) * shake, y = cy + FxDraw.cos(t * 47) * shake;
        float breathe = 1 + .035f * FxDraw.sin(t * 1.7f) + loud * .12f, bright = .75f + .25f * energy;

        FxDraw.light(c, add, 2, x, y, r * 2.1f, r * 2.1f, 70 + 60 * energy);
        FxDraw.light(c, add, FxState.state == FxState.LISTENING ? 0 : 1, x, y, r * 1.35f, r * 1.35f, 90 + 90 * energy);

        // Altıgen yansıtıcı taban ve ışık huzmesi
        path.rewind();
        path.moveTo(cx - r * .34f, base);
        path.lineTo(cx + r * .34f, base);
        path.lineTo(cx + r * .8f, cy);
        path.lineTo(cx - r * .8f, cy);
        path.close();
        add.setStyle(Paint.Style.FILL);
        add.setShader(beam);
        add.setAlpha((int) (100 + 80 * energy));
        c.drawPath(path, add);
        add.setShader(null);
        FxDraw.light(c, add, 0, cx, base, r * .85f, r * .2f, 160 + 80 * energy);
        for (int n = 0; n < 3; n++) {
            path.rewind();
            for (int i = 0; i < 6; i++) {
                float a = t * (n == 1 ? -.5f : .35f) + i * 1.047198f;
                float px = cx + FxDraw.cos(a) * r * (.42f + n * .2f), py = base + n * 5 * d + FxDraw.sin(a) * r * (.1f + n * .048f);
                if (i == 0) path.moveTo(px, py); else path.lineTo(px, py);
            }
            path.close();
            add.setStyle(Paint.Style.STROKE);
            add.setStrokeWidth((n == 0 ? 2 : 1) * d);
            add.setColor(FxDraw.argb(200 - n * 60, n == 1 ? FxDraw.VIOLET : FxDraw.TEAL));
            c.drawPath(path, add);
        }

        float ry = t * .24f + dragX + FxState.tiltX * .45f, rx = .38f + .14f * FxDraw.sin(t * .31f) - dragY + FxState.tiltY * .3f;
        turn(ICO, ico, ry, rx, x, y, r * 1.08f * breathe);
        // Konuşurken kafes, kelimelerle birlikte dalgalanır
        if (FxState.state == FxState.SPEAKING && !Access.still)
            for (int i = 0; i < ico.length; i++) {
                float wave = 1 + loud * .16f * FxDraw.sin(t * 11 + i * 1.9f);
                ico[i][0] = x + (ico[i][0] - x) * wave;
                ico[i][1] = y + (ico[i][1] - y) * wave;
            }
        turn(GEM, gem, -ry * 1.6f, rx * .5f, x, y, r * .92f * breathe);
        turn(OCT, oct, t * 1.3f + dragX, t * .7f, x, y, r * .25f * breathe);

        rings.draw(c, add, x, y, r, d);
        cage(c, false, bright);
        particles.orbit(c, add, x, y, r, d, false);
        faces(c, false, bright, r);
        particles.inner(c, add, x, y, r * breathe, d);
        FxDraw.light(c, add, FxState.state == FxState.LISTENING ? 0 : 2, x, y, r * .62f * breathe, r * .62f * breathe, 180 + 75 * energy);
        float heart = r * (.2f + .08f * energy + .06f * loud);
        FxDraw.light(c, add, 4, x, y, heart, heart, 255);
        for (int i = 0; i < OCT_EDGES.length; i++) {
            float[] a = oct[OCT_EDGES[i][0]], b = oct[OCT_EDGES[i][1]];
            FxDraw.line(c, add, a[0], a[1], b[0], b[1], 1.4f * d, FxDraw.argb(215, FxDraw.ICE));
        }
        faces(c, true, bright, r);
        cage(c, true, bright);
        particles.orbit(c, add, x, y, r, d, true);
    }

    private void cage(Canvas c, boolean front, float bright) {
        for (int i = 0; i < EDGES.length; i++) {
            float[] a = ico[EDGES[i][0]], b = ico[EDGES[i][1]];
            if ((a[2] + b[2]) > 0 != front) continue;
            int color = color(i / 30f + FxState.t * .06f);
            if (front && FxLevel.softGlow()) FxDraw.line(c, add, a[0], a[1], b[0], b[1], 4.5f * d, FxDraw.argb(38 * bright, color));
            FxDraw.line(c, add, a[0], a[1], b[0], b[1], (front ? 1.3f : .8f) * d, FxDraw.argb((front ? 220 : 80) * bright, color));
        }
        for (int i = 0; i < 12; i++) {
            if (ico[i][2] > 0 != front) continue;
            float s = (front ? 8 : 5) * d;
            FxDraw.light(c, add, i % 4, ico[i][0], ico[i][1], s, s, front ? 255 : 130);
        }
    }

    private void faces(Canvas c, boolean front, float bright, float r) {
        for (int i = 0; i < FACES.length; i++) {
            float[] a = gem[FACES[i][0]], b = gem[FACES[i][1]], q = gem[FACES[i][2]];
            float z = (a[2] + b[2] + q[2]) / 3;
            if (z > 0 != front) continue;
            path.rewind();
            path.moveTo(a[0], a[1]);
            path.lineTo(b[0], b[1]);
            path.lineTo(q[0], q[1]);
            path.close();
            float facing = Math.abs((b[0] - a[0]) * (q[1] - a[1]) - (b[1] - a[1]) * (q[0] - a[0])) / (1 + r * r * .6f);
            int color = color(i / 12f + z * .5f + FxState.t * .05f);
            add.setStyle(Paint.Style.FILL);
            add.setColor(FxDraw.argb((front ? 34 + 70 * Math.min(1, facing) : 36) * bright, color));
            c.drawPath(path, add);
            add.setStyle(Paint.Style.STROKE);
            add.setStrokeWidth((front ? 1.6f : 1) * d);
            add.setColor(FxDraw.argb((front ? 210 : 90) * bright, FxDraw.mix(color, FxDraw.ICE, .45f)));
            c.drawPath(path, add);
        }
    }
}
