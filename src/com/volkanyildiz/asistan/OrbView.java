package com.volkanyildiz.asistan;

import android.content.Context;
import android.graphics.*;
import android.view.MotionEvent;
import android.view.View;

/**
 * Holografik yapay zekâ küresi. Tamamı kodla çizilir: eğik yörüngeler, dönen ışık ağı, enerji akımları, ortada sonsuzluk
 * işareti. Beklerken nefes alır, dinlerken camgöbeği dalgalar yayar, düşünürken yörüngeler hızlanır, konuşurken sesin
 * gücüyle dalgalanır, hatada yumuşak kırmızıya döner. Görünüm orta alanı kaplar; küre içinde yer ve boy değiştirir.
 */
final class OrbView extends View {
    /** Yörüngeler: yarıçap, basıklık, duruş açısı, dönüş hızı, kuyruklu ışığın başlangıcı. */
    private static final float[][] ORBITS = {{1.22f, .30f, -24, .55f, 0}, {1.36f, .22f, 18, -.42f, .4f}, {1.5f, .36f, -52, .34f, .7f},
            {1.14f, .5f, 64, -.66f, .2f}, {1.66f, .16f, -8, .26f, .9f}};
    private static final int WAVE = 44;
    private final Paint add = FxDraw.additive(), fill = new Paint(Paint.ANTI_ALIAS_FLAG), line = FxDraw.additive();
    private final Path infinity = NexusIcon.infinity(), mic = NexusIcon.shape("mic"), wisp = new Path();
    private final RectF box = new RectF();
    private final Matrix turn = new Matrix();
    private final FxRings rings = new FxRings();
    private final float d;
    private final int points;
    private final float[] px, py, pz, sx, sy, depth;
    private final int[] pairs;
    private final float[][] batch = new float[4][];
    private final int[] used = new int[4];

    private Shader body, rim, glowA, glowB, mark, sheen, ribbon;
    private SweepGradient orbit;
    private int tint = -1, tintAccent, tintListen, colorA, colorB, ribbonWidth;
    private float last = -1, yaw, pitch, spinX, spinY;
    private float x, y, r, toX, toY, toR;
    private float downX, downY, lastX, lastY, moved;
    private boolean held, placed;
    /** Ses modunda dalgalar beklerken de sakince akar. */
    boolean voice;
    /** Ana ekrandaki robot; null ise her yerde küre görünür. */
    RobotScene scene;
    private boolean robot;
    /** Asistan durumu değişince çağrılır. */
    Runnable changed;

    OrbView(Context c) {
        super(c);
        d = c.getResources().getDisplayMetrics().density;
        points = FxLevel.level == 0 ? 60 : FxLevel.level == 1 ? 120 : 170;
        px = new float[points];
        py = new float[points];
        pz = new float[points];
        sx = new float[points];
        sy = new float[points];
        depth = new float[points];
        for (int i = 0; i < points; i++) {
            float up = 1 - 2 * (i + .5f) / points, round = (float) Math.sqrt(1 - up * up), a = i * 2.39996f;
            px[i] = FxDraw.cos(a) * round;
            py[i] = up;
            pz[i] = FxDraw.sin(a) * round;
        }
        // Komşu noktalar ışık ağının tellerini oluşturur
        float near = 3.9f / (float) Math.sqrt(points);
        int[] found = new int[points * 8];
        int n = 0;
        for (int i = 0; i < points; i++)
            for (int k = i + 1; k < points && n < found.length - 1; k++) {
                float a = px[i] - px[k], b = py[i] - py[k], e = pz[i] - pz[k];
                if (a * a + b * b + e * e < near * near && (i * 7 + k * 3) % 5 != 0) { found[n++] = i; found[n++] = k; }
            }
        pairs = java.util.Arrays.copyOf(found, n);
        for (int i = 0; i < 4; i++) batch[i] = new float[n * 2];
        fill.setStrokeCap(Paint.Cap.ROUND);
        fill.setStrokeJoin(Paint.Join.ROUND);
        line.setStyle(Paint.Style.STROKE);
        line.setStrokeCap(Paint.Cap.ROUND);
        line.setStrokeJoin(Paint.Join.ROUND);
        setClickable(true);
        setFocusable(true);
    }

    /** Karşılamada robot, diğer görünümlerde küre; geçiş birbirinin içinde solar. */
    void robot(boolean on) {
        robot = on && scene != null;
        if (!placed || Access.still) FxState.robot = robot ? 1 : 0;
        invalidate();
    }

    void setState(int s) {
        boolean differs = FxState.state != s;
        if (s == FxState.SPEAKING && differs) rings.pulse();
        if (s != FxState.IDLE) FxState.alarm = 0;
        FxState.state = s;
        FxSound.sync();
        invalidate();
        if (differs && changed != null) changed.run();
    }

    /** Yanıt geldiğinde (ses kapalı olsa da) halka yayar. */
    void answered() { rings.pulse(); }

    /** Kürenin yeni yeri; hareketler kapalıysa hemen geçer. */
    void place(float cx, float cy, float radius, boolean animate) {
        toX = cx;
        toY = cy;
        toR = radius;
        if (!placed || !animate || Access.still) { x = cx; y = cy; r = radius; placed = true; }
        invalidate();
    }

    float centerX() { return toX; }
    float centerY() { return toY; }
    float radius() { return toR; }

    @Override public boolean onTouchEvent(MotionEvent e) {
        int action = e.getActionMasked();
        if (action == MotionEvent.ACTION_DOWN) {
            float a = e.getX() - x, b = e.getY() - y, reach = Math.max(r * 1.35f, 30 * d);
            if (a * a + b * b > reach * reach) return false;
            downX = lastX = e.getX();
            downY = lastY = e.getY();
            moved = 0;
            held = true;
            rings.burst(downX, downY);
            setPressed(true);
            return true;
        }
        if (action == MotionEvent.ACTION_MOVE) {
            float a = e.getX() - lastX, b = e.getY() - lastY;
            lastX = e.getX();
            lastY = e.getY();
            moved += Math.abs(a) + Math.abs(b);
            spinX = a / Math.max(1, r);
            spinY = b / Math.max(1, r);
            yaw += spinX;
            pitch = Math.max(-1, Math.min(1, pitch + spinY));
            invalidate();
            return true;
        }
        held = false;
        setPressed(false);
        if (action == MotionEvent.ACTION_UP && moved < 14 * d) performClick();
        return true;
    }

    @Override public boolean performClick() { return super.performClick(); }

    private static int mix(int a, int b, float k) { return k <= 0 ? a : FxDraw.mix(a, b, Math.min(1, k)); }

    /** Renkler durumdan duruma akar; gölgelendiriciler yalnızca renk değişirken yenilenir. */
    private void retint() {
        float alarm = Math.min(1, FxState.alarm * 1.6f);
        int key = Math.round(FxState.listen * 12) | Math.round(FxState.think * 12) << 5 | Math.round(FxState.speak * 12) << 10
                | Math.round(alarm * 12) << 15;
        if (key == tint && tintAccent == FxState.accent && tintListen == FxSkin.listen) return;
        tint = key;
        tintAccent = FxState.accent;
        tintListen = FxSkin.listen;
        int a = FxDraw.TEAL, b = FxDraw.VIOLET;
        if (FxState.accent != 0 && FxState.accent != FxDraw.TEAL) a = FxDraw.mix(a, FxState.accent, .7f); // seçili asistanın rengi
        a = mix(mix(a, FxSkin.listen, FxState.listen), FxDraw.mix(FxDraw.VIOLET, FxDraw.BLUE, .4f), FxState.think * .7f);
        b = mix(mix(b, FxDraw.TEAL, FxState.listen * .7f), FxDraw.FUCHSIA, Math.max(FxState.think, FxState.speak));
        colorA = mix(a, 0xFF5470, alarm);
        colorB = mix(b, 0xC2386E, alarm);
        int deep = FxDraw.mix(FxDraw.mix(colorA, colorB, .5f), 0x02030F, .82f), ice = FxDraw.mix(FxDraw.ICE, colorA, .25f);
        Shader.TileMode clamp = Shader.TileMode.CLAMP;
        body = new RadialGradient(0, 0, 1, new int[]{0xB0000000 | deep, 0xB8000000 | deep, 0xA0000000 | FxDraw.mix(deep, colorA, .28f),
                0xC8000000 | FxDraw.mix(colorA, colorB, .45f)}, new float[]{0, .55f, .84f, 1}, clamp);
        rim = new SweepGradient(0, 0, new int[]{0xFF000000 | colorB, 0xFF000000 | FxDraw.mix(colorB, colorA, .5f), 0xFF000000 | colorA,
                0xFF000000 | ice, 0xFF000000 | colorB}, new float[]{0, .25f, .5f, .7f, 1});
        glowA = glow(colorA);
        glowB = glow(colorB);
        sheen = new RadialGradient(-.34f, -.5f, .75f, 0x66000000 | ice, ice & 0xFFFFFF, clamp);
        mark = new LinearGradient(-1, -.3f, 1, .3f, new int[]{0xFF000000 | FxDraw.mix(colorA, 0x39D8FF, .35f), 0xFF000000 | FxDraw.mix(colorA, 0xFFFFFF, .25f),
                0xFF000000 | FxDraw.mix(colorB, 0xFFFFFF, .2f), 0xFF000000 | colorB}, null, clamp);
        orbit = new SweepGradient(0, 0, new int[]{colorA, 0x50000000 | colorA, 0xFF000000 | ice, 0xC0000000 | colorB, 0x28000000 | colorB,
                0x90000000 | colorA, colorA}, null);
        ribbonWidth = 0;
    }

    private static Shader glow(int rgb) {
        return new RadialGradient(0, 0, 1, new int[]{0xFF000000 | rgb, 0x70000000 | rgb, 0x22000000 | rgb, rgb}, new float[]{0, .32f, .66f, 1}, Shader.TileMode.CLAMP);
    }

    private void glow(Canvas c, Shader s, float gx, float gy, float rx, float ry, float alpha) {
        if (alpha < 2) return;
        c.save();
        c.translate(gx, gy);
        c.scale(rx, ry);
        add.setStyle(Paint.Style.FILL);
        add.setShader(s);
        add.setAlpha(Math.min(255, (int) alpha));
        c.drawCircle(0, 0, 1, add);
        add.setShader(null);
        c.restore();
    }

    private void motion() {
        float t = FxState.t, dt = last < 0 || t < last ? 0 : Math.min(.1f, t - last);
        last = t;
        float k = 1 - (float) Math.exp(-dt * 6.5f);
        x += (toX - x) * k;
        y += (toY - y) * k;
        r += (toR - r) * k;
        FxState.robot += ((robot ? 1 : 0) - FxState.robot) * k;
        if (Math.abs(FxState.robot - (robot ? 1 : 0)) < .01f) FxState.robot = robot ? 1 : 0;
        if (!held) {
            yaw += spinX;
            pitch = (pitch + spinY) * (float) Math.exp(-dt * .8f);
            spinX *= (float) Math.exp(-dt * 3);
            spinY *= (float) Math.exp(-dt * 3);
        }
    }

    @Override protected void onDraw(Canvas c) {
        if (r < 2 && toR < 2) return;
        motion();
        retint();
        float show = scene == null ? 0 : FxState.robot;
        if (show < 1) {
            if (show > 0) c.saveLayerAlpha(0, 0, getWidth(), getHeight(), (int) (255 * (1 - show)));
            orb(c);
            if (show > 0) c.restore();
        }
        if (show > 0) {
            scene.draw(c, x, y, r, show, colorA, glowA, isPressed());
            rings.draw(c, add, x, y, r * .5f, d);
        }
    }

    private void orb(Canvas c) {
        float t = FxState.t, loud = FxState.loud, big = Math.max(0, Math.min(1, (r / d - 44) / 50));
        float breath = FxDraw.sin(t * (1.15f + FxState.think)) * .018f + loud * .075f * (FxState.listen + FxState.speak);
        float radius = r * (1 + breath) * (isPressed() ? .97f : 1), lift = Access.still ? 0 : FxDraw.sin(t * .8f) * r * .022f * big;
        float cx = x, cy = y + lift;
        // Hologram bozulması: arada bir an yatay titreme
        float slip = t % 11;
        boolean broken = Fx.on(Fx.DISTORT) && !Access.still && FxLevel.level > 0 && slip < .28f && big > .5f;
        if (broken) cx += FxDraw.sin(t * 90) * r * .03f;

        glow(c, glowB, cx + radius * .25f, cy + radius * .1f, radius * 2.5f, radius * 2.5f, 74 + 70 * FxState.energy);
        glow(c, glowA, cx - radius * .3f, cy - radius * .1f, radius * 2.05f, radius * 2.05f, 84 + 80 * FxState.energy + 50 * loud);
        if (big > 0) pedestal(c, x, y + r * 1.62f, r, t, big);
        float flow = Math.max(FxState.listen, FxState.speak);
        if (voice) flow = Math.max(flow, .45f);
        if (flow > .02f && r > 40 * d) ribbons(c, cx, cy, radius, t, flow);
        if (FxState.listen > .02f) pulses(c, cx, cy, radius, t);
        rings.draw(c, add, cx, cy, radius * 1.1f, d);

        orbits(c, cx, cy, radius, big, true);
        sphere(c, cx, cy, radius, t, big);
        orbits(c, cx, cy, radius, big, false);
        if (big > 0) sparks(c, cx, cy, radius, t, big);
        if (broken) for (int i = 0; i < 3; i++) {
            float yy = cy - radius + 2 * radius * FxDraw.frac(slip * 3 + i * .37f);
            FxDraw.line(c, add, cx - radius * 1.1f, yy, cx + radius * 1.1f, yy, 2 * d, FxDraw.argb(90, colorA));
        }
        if (voice) FxSpectrum.draw(c, add, getWidth(), Math.min(getHeight(), y + r * 2.1f), d);
    }

    /** Kürenin altındaki ışıklı platform. */
    private void pedestal(Canvas c, float px0, float base, float size, float t, float k) {
        glow(c, glowA, px0, base, size * 1.25f, size * .3f, 120 * k);
        for (int i = 0; i < 4; i++) {
            float rx = size * (.42f + i * .2f), ry = rx * .17f;
            box.set(px0 - rx, base - ry, px0 + rx, base + ry);
            line.setShader(null);
            line.setStrokeWidth((i == 0 ? 2.4f : 1.2f) * d);
            line.setColor(FxDraw.argb((210 - i * 45) * k, i % 2 == 0 ? FxDraw.mix(colorA, 0xFFFFFF, .25f) : colorB));
            if (i % 2 == 0) c.drawOval(box, line);
            else for (int a = 0; a < 5; a++) c.drawArc(box, a * 72 + FxState.phase * (i == 1 ? 16 : -12) % 360, 46, false, line);
        }
        glow(c, glowB, px0, base - size * .3f, size * .36f, size * .62f, 74 * k);
    }

    /** Arkadaki yarı küreden önce, öndeki yarı sonra çizilir: halkalar küreyi gerçekten sarar. */
    private void orbits(Canvas c, float cx, float cy, float radius, float big, boolean behind) {
        int n = big < .3f ? 2 : FxLevel.level == 0 ? 3 : 5;
        for (int i = 0; i < n; i++) {
            float[] o = ORBITS[i];
            float rx = radius * o[0] * (1 + .02f * FxDraw.sin(FxState.t * .9f + i)), ry = rx * Math.max(.06f, o[1] + FxState.tiltY * .05f + pitch * .2f);
            c.save();
            c.translate(cx, cy);
            c.rotate(o[2] + FxDraw.sin(FxState.t * .17f + i) * 7 + FxState.tiltX * 5 + yaw * 6);
            box.set(-rx, -ry, rx, ry);
            float spin = (FxState.phase * o[3] * 42 + yaw * 57) % 360;
            turn.setRotate(spin);
            orbit.setLocalMatrix(turn);
            line.setShader(orbit);
            float from = behind ? 180 : 0;
            if (FxLevel.softGlow() && big > .2f) {
                line.setStrokeWidth(radius * .05f);
                line.setAlpha(behind ? 26 : 46);
                c.drawArc(box, from, 180, false, line);
            }
            line.setStrokeWidth(Math.max(d, radius * .0135f));
            line.setAlpha(behind ? 120 : 235);
            c.drawArc(box, from, 180, false, line);
            line.setShader(null);
            // Yörüngede dolaşan kuyruklu ışık
            float a = (FxDraw.frac(o[4] + FxState.phase * o[3] * .11f) * 360 + yaw * 57) % 360;
            if (a < 0) a += 360;
            if ((a >= 180) == behind) {
                float rad = (float) Math.toRadians(a), tail = o[3] > 0 ? -1 : 1;
                for (int k = 0; k < 5; k++) {
                    line.setStrokeWidth(radius * (.032f - k * .005f));
                    line.setColor(FxDraw.argb((behind ? 90 : 190) - k * (behind ? 17 : 36), i % 2 == 0 ? colorA : colorB));
                    c.drawArc(box, a + tail * k * 7, tail * 7.5f, false, line);
                }
                float ex = FxDraw.cos(rad) * rx, ey = FxDraw.sin(rad) * ry, s = radius * (behind ? .07f : .11f);
                glow(c, i % 2 == 0 ? glowA : glowB, ex, ey, s * 1.6f, s * 1.6f, 220);
                add.setColor(FxDraw.argb(behind ? 150 : 255, FxDraw.ICE));
                c.drawCircle(ex, ey, s * .24f, add);
            }
            c.restore();
        }
    }

    private void sphere(Canvas c, float cx, float cy, float radius, float t, float big) {
        c.save();
        c.translate(cx, cy);
        c.scale(radius, radius);
        fill.setStyle(Paint.Style.FILL);
        fill.setColor(0xFFFFFFFF);
        fill.setShader(body);
        c.drawCircle(0, 0, 1, fill);
        fill.setShader(null);
        c.restore();
        // İçteki bulutsu
        float s = FxState.phase;
        glow(c, glowA, cx + FxDraw.cos(s * .5f) * radius * .3f, cy + FxDraw.sin(s * .37f) * radius * .28f, radius * .68f, radius * .6f, 105 + 90 * loudness());
        glow(c, glowB, cx - FxDraw.cos(s * .41f) * radius * .32f, cy + FxDraw.cos(s * .53f) * radius * .3f, radius * .7f, radius * .64f, 120 + 70 * FxState.think);
        net(c, cx, cy, radius, big);
        wisps(c, cx, cy, radius, t);
        c.save();
        c.translate(cx, cy);
        c.scale(radius, radius);
        add.setStyle(Paint.Style.FILL);
        add.setShader(sheen);
        add.setAlpha(120);
        c.drawCircle(0, 0, .98f, add);
        add.setShader(null);
        // Kenar ışığı
        c.rotate(FxDraw.sin(t * .3f) * 14 + FxState.think * (FxState.phase * 40 % 360));
        line.setShader(rim);
        if (FxLevel.level > 0) {
            line.setStrokeWidth(.16f);
            line.setAlpha(36 + (int) (40 * loudness()));
            c.drawCircle(0, 0, 1, line);
            line.setStrokeWidth(.07f);
            line.setAlpha(90);
            c.drawCircle(0, 0, 1, line);
        }
        line.setStrokeWidth(.022f);
        line.setAlpha(255);
        c.drawCircle(0, 0, 1, line);
        line.setShader(null);
        c.restore();
        emblem(c, cx, cy, radius);
    }

    private static float loudness() { return FxState.loud * Math.max(FxState.listen, FxState.speak); }

    /** Dönen nokta ve tel ağı: derindekiler soluk, öndekiler parlak. */
    private void net(Canvas c, float cx, float cy, float radius, float big) {
        float a = FxState.phase * .22f + yaw, tilt = .32f + pitch * .5f + FxState.tiltY * .12f;
        float ca = FxDraw.cos(a), sa = FxDraw.sin(a), cb = FxDraw.cos(tilt), sb = FxDraw.sin(tilt), size = radius * .93f;
        float swell = loudness() * .1f;
        for (int i = 0; i < points; i++) {
            float vx = px[i] * ca + pz[i] * sa, vz = pz[i] * ca - px[i] * sa, vy = py[i] * cb - vz * sb;
            vz = vz * cb + py[i] * sb;
            float k = size * (1 + swell * FxDraw.sin(i * 1.3f + FxState.t * 9)) * (.9f + .1f * vz);
            sx[i] = cx + vx * k;
            sy[i] = cy + vy * k;
            depth[i] = vz;
        }
        used[0] = used[1] = used[2] = used[3] = 0;
        if (big > .1f && FxLevel.level > 0) for (int i = 0; i < pairs.length; i += 2) {
            int p = pairs[i], q = pairs[i + 1];
            int level = Math.max(0, Math.min(3, (int) ((depth[p] + depth[q] + 2) * 1.02f)));
            float[] to = batch[level];
            int n = used[level];
            to[n] = sx[p];
            to[n + 1] = sy[p];
            to[n + 2] = sx[q];
            to[n + 3] = sy[q];
            used[level] = n + 4;
        }
        for (int i = 0; i < 4; i++) {
            if (used[i] == 0) continue;
            line.setStrokeWidth(Math.max(.6f * d, radius * .004f) * (.7f + i * .2f));
            line.setColor(FxDraw.argb((12 + i * 22) * big, i % 2 == 0 ? colorB : colorA));
            c.drawLines(batch[i], 0, used[i], line);
        }
        add.setStyle(Paint.Style.FILL);
        for (int i = 0; i < points; i++) {
            float k = (depth[i] + 1) / 2;
            add.setColor(FxDraw.argb(30 + 200 * k * k, i % 3 == 0 ? FxDraw.ICE : i % 3 == 1 ? colorA : colorB));
            c.drawCircle(sx[i], sy[i], radius * (.004f + .010f * k) + .25f * d, add);
        }
    }

    /** Kürenin içinde akan enerji telleri. */
    private void wisps(Canvas c, float cx, float cy, float radius, float t) {
        int n = FxLevel.level == 0 ? 2 : 4;
        for (int i = 0; i < n; i++) {
            wisp.rewind();
            float turnBy = i * .785f + FxState.phase * .12f * (i % 2 == 0 ? 1 : -1), flat = .34f + .12f * FxDraw.sin(t * .5f + i);
            float ct = FxDraw.cos(turnBy), st = FxDraw.sin(turnBy);
            for (int k = 0; k <= 40; k++) {
                float a = k * .15708f, wave = .74f + .1f * FxDraw.sin(a * 3 + FxState.phase * 1.3f + i * 2) + .14f * loudness() * FxDraw.sin(a * 7 + t * 12);
                float u = FxDraw.cos(a) * wave, v = FxDraw.sin(a) * wave * flat;
                float wx = cx + (u * ct - v * st) * radius, wy = cy + (u * st + v * ct) * radius;
                if (k == 0) wisp.moveTo(wx, wy); else wisp.lineTo(wx, wy);
            }
            int color = i % 2 == 0 ? colorA : colorB;
            line.setStrokeWidth(radius * .045f);
            line.setColor(FxDraw.argb(26 + 26 * FxState.energy, color));
            c.drawPath(wisp, line);
            line.setStrokeWidth(radius * .011f);
            line.setColor(FxDraw.argb(120 + 90 * FxState.energy, FxDraw.mix(color, 0xFFFFFF, .25f)));
            c.drawPath(wisp, line);
        }
    }

    /** Ortadaki işaret: sonsuzluk; dinlerken mikrofona dönüşür. */
    private void emblem(Canvas c, float cx, float cy, float radius) {
        float k = Math.min(1, FxState.listen * 1.2f), size = radius * (.5f + .03f * FxDraw.sin(FxState.t * 1.6f) + .07f * loudness());
        glow(c, glowA, cx, cy, radius * .62f, radius * .42f, 120);
        if (k < .98f) {
            c.save();
            c.translate(cx, cy);
            c.scale(size * (1 - .3f * k) * (.9f + .1f * FxDraw.cos(FxState.t * .7f + yaw)), size * (1 - .3f * k));
            stroke(c, infinity, mark, 1 - k, 1);
            c.restore();
        }
        if (k > .02f) {
            float u = size * (.7f + .3f * k) / 11.5f;
            c.save();
            c.translate(cx, cy);
            c.scale(u, u);
            c.translate(-12, -12);
            line.setShader(null);
            stroke(c, mic, null, k, 11.5f);
            c.restore();
        }
    }

    private void stroke(Canvas c, Path path, Shader shader, float alpha, float unit) {
        fill.setStyle(Paint.Style.STROKE);
        float[] width = {.34f, .2f, .125f};
        for (int i = FxLevel.level == 0 ? 2 : 0; i < 3; i++) {
            Paint p = i == 2 ? fill : line;
            p.setColor(shader == null ? 0xFF000000 | FxDraw.mix(colorA, 0xFFFFFF, i == 2 ? .8f : 0) : 0xFFFFFFFF);
            p.setShader(shader);
            p.setStrokeWidth(width[i] * unit * (shader == null ? .8f : 1));
            p.setAlpha((int) (alpha * (i == 0 ? 46 : i == 1 ? 80 : 255)));
            c.drawPath(path, p);
            p.setShader(null);
        }
        if (shader == null) return;
        line.setColor(FxDraw.argb(150 * alpha, 0xFFFFFF)); // içteki parlak damar
        line.setStrokeWidth(.028f);
        c.drawPath(path, line);
    }

    /** Dinlerken dışa yayılan camgöbeği halkalar. */
    private void pulses(Canvas c, float cx, float cy, float radius, float t) {
        for (int i = 0; i < 3; i++) {
            float k = FxDraw.frac(t * .55f + i / 3f);
            line.setShader(null);
            line.setStrokeWidth((3.4f - 2.6f * k) * d);
            line.setColor(FxDraw.argb(190 * (1 - k) * FxState.listen * (.45f + .55f * FxState.loud), FxSkin.listen));
            c.drawCircle(cx, cy, radius * (1.04f + .95f * k), line);
        }
    }

    /** İki yana akan ses şeritleri: solda mavi, sağda mor. Yükseklikleri gerçek ses gücüne bağlıdır. */
    private void ribbons(Canvas c, float cx, float cy, float radius, float t, float flow) {
        float w = getWidth();
        if (ribbonWidth != getWidth()) {
            ribbonWidth = getWidth();
            ribbon = new LinearGradient(0, 0, w, 0, new int[]{colorA, 0xFF000000 | colorA, 0xFF000000 | FxDraw.mix(colorA, colorB, .5f),
                    0xFF000000 | colorB, colorB}, new float[]{0, .22f, .5f, .78f, 1}, Shader.TileMode.CLAMP);
        }
        float power = radius * (.1f + .62f * (voice ? Math.max(.12f, loudness()) : loudness())) * flow;
        int n = FxLevel.level == 0 ? 3 : FxLevel.level == 1 ? 6 : 9;
        line.setShader(ribbon);
        for (int i = 0; i < n; i++) {
            wisp.rewind();
            float shift = i * .42f, speed = t * (1.5f + i * .09f);
            for (int k = 0; k <= WAVE; k++) {
                float u = k / (float) WAVE, hill = (float) Math.pow(FxDraw.sin(u * 3.14159f), 1.4f);
                float yy = cy + hill * power * (FxDraw.sin(u * 9 - speed * 2 + shift) + .45f * FxDraw.sin(u * 17 + speed * 1.7f + shift * 2)) * (1 - i * .06f);
                if (k == 0) wisp.moveTo(0, yy); else wisp.lineTo(u * w, yy);
            }
            line.setStrokeWidth((i == 0 ? 2.2f : 1.1f) * d);
            line.setAlpha((int) (flow * (i == 0 ? 220 : 130 - i * 9)));
            c.drawPath(wisp, line);
        }
        line.setShader(null);
    }

    /** Çevredeki ışık tozu; düşünürken içeri çekilir. */
    private void sparks(Canvas c, float cx, float cy, float radius, float t, float big) {
        int n = FxLevel.particles();
        add.setStyle(Paint.Style.FILL);
        for (int i = 0; i < n; i++) {
            float seed = FxDraw.frac(i * .618034f), life = FxDraw.frac(seed * 7 + FxState.phase * (.03f + .03f * seed));
            float a = i * 2.39996f + FxState.phase * (.05f + .09f * seed), away = 1.12f + .95f * (FxState.think > .5f ? 1 - life : life);
            float fade = Math.min(1, life * 5) * Math.min(1, (1 - life) * 3);
            add.setColor(FxDraw.argb(210 * fade * big * (.35f + .65f * seed), i % 3 == 0 ? FxDraw.ICE : i % 3 == 1 ? colorA : colorB));
            c.drawCircle(cx + FxDraw.cos(a) * radius * away, cy + FxDraw.sin(a) * radius * away * .86f, (.6f + 1.3f * seed) * d, add);
        }
    }
}
