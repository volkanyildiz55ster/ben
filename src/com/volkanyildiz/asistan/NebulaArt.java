package com.volkanyildiz.asistan;

import android.graphics.*;

/**
 * NEBULA X komuta merkezi çizimi: uzay arka planı, kristal yapay zekâ çekirdeği, perspektifli cam paneller,
 * ses dalgaları, başlık ve komut alanı. Yalnızca Canvas kullanır; her karede nesne oluşturulmaz.
 */
final class NebulaArt {
    static final int IDLE = 0, LISTENING = 1, THINKING = 2, SPEAKING = 3, LOCATING = 4;
    static final int BLUE = 0x2F8CFF, TEAL = 0x2CF5E0, VIOLET = 0x8A4DFF, FUCHSIA = 0xFF3FC8, ICE = 0xE6FCFF;
    private static final int[] HOLO = {TEAL, BLUE, VIOLET, FUCHSIA};
    private static final String[] STATES = {"HAZIR", "DİNLİYOR", "İŞLİYOR", "YANITLIYOR", "KONUM TARAMA"};

    // Her karede görünüm tarafından doldurulan değerler
    float t, phase, energy, loud, yaw, pitch, lean;
    int state, accent = TEAL, battery = 100;
    String clock = "00:00", link = "ÇEVRİMDIŞI", persona = "YILDIZ", founder = "Kurucu: Volkan Yıldız";
    boolean online, hasKey;
    /** Dokunma patlaması: konum ve başladığı an. */
    float burstX, burstY, burstAt = -10;

    private float w, h, d;
    private final Paint p = new Paint(Paint.ANTI_ALIAS_FLAG | Paint.FILTER_BITMAP_FLAG);
    private final Paint add = new Paint(Paint.ANTI_ALIAS_FLAG | Paint.FILTER_BITMAP_FLAG);
    private final Path path = new Path();
    private final RectF box = new RectF();
    private final Matrix matrix = new Matrix();
    private final Matrix slide = new Matrix();
    private final float[] src = new float[8], dst = new float[8];
    private Bitmap back;
    private final Bitmap[] glow = new Bitmap[6];
    private LinearGradient titleShade, edgeShade, beamShade, cellShade;
    private float beamTop, beamBottom;

    // Geometri
    private static final float[][] ICO = new float[12][3];
    private static final int[][] ICO_EDGES = new int[30][2];
    private static final float[][] GEM = new float[8][3];
    private static final int[][] GEM_FACES = new int[12][3];
    private static final float[][] OCT = {{1, 0, 0}, {0, 1, 0}, {-1, 0, 0}, {0, -1, 0}, {0, 0, 1}, {0, 0, -1}};
    private static final int[][] OCT_EDGES = {{0, 1}, {1, 2}, {2, 3}, {3, 0}, {4, 0}, {4, 1}, {4, 2}, {4, 3}, {5, 0}, {5, 1}, {5, 2}, {5, 3}};
    private final float[][] ico = new float[12][3], gem = new float[8][3], oct = new float[6][3];
    private final float[] depth = new float[12];
    private final int[] order = new int[12];

    static {
        float g = 1.618034f, n = (float) Math.sqrt(1 + g * g);
        float[][] v = {{-1, g, 0}, {1, g, 0}, {-1, -g, 0}, {1, -g, 0}, {0, -1, g}, {0, 1, g}, {0, -1, -g}, {0, 1, -g},
                {g, 0, -1}, {g, 0, 1}, {-g, 0, -1}, {-g, 0, 1}};
        for (int i = 0; i < 12; i++) for (int k = 0; k < 3; k++) ICO[i][k] = v[i][k] / n;
        int e = 0;
        for (int i = 0; i < 12; i++)
            for (int j = i + 1; j < 12; j++) {
                float x = v[i][0] - v[j][0], y = v[i][1] - v[j][1], z = v[i][2] - v[j][2];
                if (x * x + y * y + z * z < 4.1f) { ICO_EDGES[e][0] = i; ICO_EDGES[e][1] = j; e++; }
            }
        GEM[0] = new float[]{0, -.9f, 0};
        GEM[1] = new float[]{0, .9f, 0};
        for (int i = 0; i < 6; i++) {
            double a = i * Math.PI / 3;
            float r = i % 2 == 0 ? .56f : .4f, y = i % 2 == 0 ? -.14f : .16f;
            GEM[2 + i] = new float[]{(float) Math.cos(a) * r, y, (float) Math.sin(a) * r};
            GEM_FACES[i * 2] = new int[]{0, 2 + i, 2 + (i + 1) % 6};
            GEM_FACES[i * 2 + 1] = new int[]{1, 2 + (i + 1) % 6, 2 + i};
        }
    }

    /** Boyut değişince arka plan ve ışık lekeleri bir kez hazırlanır. */
    void resize(int width, int height, float density) {
        if (width <= 0 || height <= 0 || width == (int) w && height == (int) h) return;
        w = width;
        h = height;
        d = density;
        int[] colors = {TEAL, BLUE, VIOLET, FUCHSIA, ICE, accent};
        for (int i = 0; i < glow.length; i++) glow[i] = sprite(colors[i]);
        background();
        add.setXfermode(new PorterDuffXfermode(PorterDuff.Mode.ADD));
        titleShade = new LinearGradient(0, 0, w * .55f, 0, new int[]{0xFF000000 | ICE, 0xFF000000 | TEAL, 0xFF000000 | BLUE},
                null, Shader.TileMode.CLAMP);
        edgeShade = new LinearGradient(0, 0, w * .5f, 0, new int[]{0xFF000000 | TEAL, 0xFF000000 | BLUE, 0xFF000000 | VIOLET,
                0xFF000000 | FUCHSIA, 0xFF000000 | TEAL}, null, Shader.TileMode.REPEAT);
        cellShade = new LinearGradient(w * .3f, 0, w * .7f, 0, 0xFF000000 | TEAL, 0xFF000000 | FUCHSIA, Shader.TileMode.CLAMP);
        beamTop = -1;
    }

    void setAccent(int rgb) {
        if (rgb == accent && glow[5] != null) return;
        accent = rgb;
        if (w > 0) glow[5] = sprite(rgb);
    }

    private Bitmap sprite(int rgb) {
        Bitmap b = Bitmap.createBitmap(96, 96, Bitmap.Config.ARGB_8888);
        Canvas c = new Canvas(b);
        Paint s = new Paint(Paint.ANTI_ALIAS_FLAG);
        s.setShader(new RadialGradient(48, 48, 48, new int[]{0xFF000000 | rgb, 0x66000000 | rgb, rgb},
                new float[]{0, .35f, 1}, Shader.TileMode.CLAMP));
        c.drawRect(0, 0, 96, 96, s);
        return b;
    }

    private void background() {
        int bw = Math.max(1, (int) w / 2), bh = Math.max(1, (int) h / 2);
        back = Bitmap.createBitmap(bw, bh, Bitmap.Config.ARGB_8888);
        Canvas c = new Canvas(back);
        Paint s = new Paint(Paint.ANTI_ALIAS_FLAG);
        s.setShader(new LinearGradient(0, 0, 0, bh, new int[]{0xFF010208, 0xFF050B22, 0xFF070A1E, 0xFF01020A},
                new float[]{0, .34f, .62f, 1}, Shader.TileMode.CLAMP));
        c.drawRect(0, 0, bw, bh, s);
        // Bulutsu
        float[][] clouds = {{.12f, .2f, .75f, VIOLET, 60}, {.92f, .36f, .7f, BLUE, 68}, {.3f, .52f, .65f, TEAL, 30},
                {.85f, .74f, .7f, FUCHSIA, 34}, {.5f, .34f, .5f, BLUE, 46}};
        for (float[] n : clouds) {
            int rgb = (int) n[3];
            s.setShader(new RadialGradient(n[0] * bw, n[1] * bh, n[2] * bw, ((int) n[4] << 24) | rgb, rgb, Shader.TileMode.CLAMP));
            c.drawRect(0, 0, bw, bh, s);
        }
        s.setShader(null);
        for (int i = 0; i < 260; i++) {
            float x = frac(i * .7548777f) * bw, y = frac(i * .5698403f) * bh;
            s.setColor(((40 + (i * 37) % 180) << 24) | (i % 9 == 0 ? TEAL : i % 13 == 0 ? FUCHSIA : 0xFFFFFF));
            c.drawCircle(x, y, (i % 23 == 0 ? 1.6f : .7f) * d / 2, s);
        }
        // Zemin: ufka doğru daralan güverte çizgileri
        float horizon = bh * .66f;
        s.setStrokeWidth(Math.max(1, d / 2));
        for (int i = -9; i <= 9; i++) {
            s.setShader(new LinearGradient(0, horizon, 0, bh, BLUE, 0x40000000 | BLUE, Shader.TileMode.CLAMP));
            c.drawLine(bw / 2f + i * bw * .035f, horizon, bw / 2f + i * bw * .26f, bh, s);
        }
        s.setShader(null);
        for (int i = 1; i <= 9; i++) {
            float k = i / 9f, y = horizon + (bh - horizon) * k * k;
            s.setColor(((int) (12 + 40 * k) << 24) | BLUE);
            c.drawLine(0, y, bw, y, s);
        }
        // Kokpit: iki yanda metal destekler
        for (int side = 0; side < 2; side++) {
            float edge = side == 0 ? 0 : bw, in = side == 0 ? 1 : -1;
            float[][] strut = {{0, .1f}, {.05f, .14f}, {.022f, .3f}, {.022f, .52f}, {.06f, .58f}, {.012f, .7f}, {0, .72f}};
            Path q = new Path();
            q.moveTo(edge, strut[0][1] * bh);
            for (float[] v : strut) q.lineTo(edge + in * v[0] * bw, v[1] * bh);
            q.close();
            s.setStyle(Paint.Style.FILL);
            s.setShader(new LinearGradient(edge, 0, edge + in * bw * .06f, 0, new int[]{0xFF0A0F1C, 0xFF3A4766, 0xFF121A2E},
                    null, Shader.TileMode.CLAMP));
            c.drawPath(q, s);
            s.setShader(null);
            s.setStyle(Paint.Style.STROKE);
            s.setColor(0x88000000 | (side == 0 ? TEAL : FUCHSIA));
            c.drawPath(q, s);
            s.setStyle(Paint.Style.FILL);
        }
        // Cam yansıması
        s.setShader(new LinearGradient(0, 0, bw, bh * .45f, new int[]{0x00FFFFFF, 0x00FFFFFF, 0x0DBFE8FF, 0x00FFFFFF, 0x07BFE8FF, 0x00FFFFFF},
                new float[]{0, .3f, .38f, .46f, .6f, .68f}, Shader.TileMode.CLAMP));
        c.drawRect(0, 0, bw, bh, s);
    }

    private static float frac(float v) { return v - (float) Math.floor(v); }
    private static float sin(float v) { return (float) Math.sin(v); }
    private static float cos(float v) { return (float) Math.cos(v); }

    private static int mix(int a, int b, float k) {
        int r = (int) (((a >> 16) & 255) * (1 - k) + ((b >> 16) & 255) * k);
        int g = (int) (((a >> 8) & 255) * (1 - k) + ((b >> 8) & 255) * k);
        int bl = (int) ((a & 255) * (1 - k) + (b & 255) * k);
        return (r << 16) | (g << 8) | bl;
    }

    private static int holo(float k) {
        float v = frac(k) * HOLO.length;
        int i = (int) v % HOLO.length;
        return mix(HOLO[i], HOLO[(i + 1) % HOLO.length], v - (int) v);
    }

    private static int argb(float alpha, int rgb) { return (Math.max(0, Math.min(255, (int) alpha)) << 24) | rgb; }

    private void light(Canvas c, int which, float x, float y, float rx, float ry, float alpha) {
        add.setAlpha(Math.max(0, Math.min(255, (int) alpha)));
        box.set(x - rx, y - ry, x + rx, y + ry);
        c.drawBitmap(glow[which], null, box, add);
    }

    private void line(Canvas c, float x1, float y1, float x2, float y2, float width, int color) {
        add.setStyle(Paint.Style.STROKE);
        add.setStrokeWidth(width);
        add.setColor(color);
        c.drawLine(x1, y1, x2, y2, add);
    }

    // ---------- Arka plan ----------

    void space(Canvas c) {
        box.set(0, 0, w, h);
        p.setAlpha(255);
        c.drawBitmap(back, null, box, p);
        // Süzülen ışık tozu
        for (int i = 0; i < 34; i++) {
            float k = frac(t * (.008f + (i % 7) * .0035f) + i * .137f);
            float x = frac(i * .618034f) * w + sin(t * .4f + i) * 9 * d;
            light(c, i % 4, x, h * (1 - k), (1.6f + i % 4) * d, (1.6f + i % 4) * d, 190 * sin(k * 3.14159f));
        }
        // Yavaş akan dijital devre çizgileri
        for (int i = 0; i < 5; i++) {
            float k = frac(t * (.035f + i * .008f) + i * .23f);
            float x = k * w * 1.5f - w * .25f, y = h * (.13f + i * .145f), len = w * .14f;
            int color = argb(75 * sin(k * 3.14159f), i % 2 == 0 ? TEAL : VIOLET);
            line(c, x - len, y, x, y, d, color);
            line(c, x, y, x + 14 * d, y - 14 * d, d, color);
            line(c, x + 14 * d, y - 14 * d, x + 14 * d + len * .3f, y - 14 * d, d, color);
            light(c, i % 2 == 0 ? 0 : 2, x + 14 * d + len * .3f, y - 14 * d, 5 * d, 5 * d, 150 * sin(k * 3.14159f));
        }
        // Güverte üzerinde yaklaşan ışık çizgileri
        float horizon = h * .66f;
        for (int i = 0; i < 4; i++) {
            float k = frac(t * .11f + i * .25f), y = horizon + (h - horizon) * k * k;
            line(c, 0, y, w, y, d, argb(55 * k, BLUE));
        }
    }

    // ---------- Başlık ----------

    void header(Canvas c, float top, float right) {
        float x = 16 * d;
        p.setStyle(Paint.Style.FILL);
        p.setTextAlign(Paint.Align.LEFT);
        p.setTypeface(Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD));
        p.setLetterSpacing(.14f);
        float size = Math.min(28 * d, w * .072f);
        p.setTextSize(size);
        p.setColor(0xFFFFFFFF);
        p.setShader(titleShade);
        c.drawText("NEBULA X", x, top + 32 * d, p);
        p.setShader(null);
        p.setTypeface(Typeface.MONOSPACE);
        p.setLetterSpacing(.08f);
        p.setTextSize(Math.min(9.5f * d, w * .0255f));
        p.setColor(argb(235, TEAL));
        c.drawText("ARTIFICIAL INTELLIGENCE SYSTEM", x, top + 47 * d, p);
        p.setColor(0x99C8D6F0);
        c.drawText(founder, x, top + 62 * d, p);
        p.setLetterSpacing(0);
        // Sağda bağlantı, saat ve sistem durumu
        float r = w - right;
        p.setTextAlign(Paint.Align.RIGHT);
        p.setTypeface(Typeface.create(Typeface.MONOSPACE, Typeface.BOLD));
        p.setTextSize(Math.min(15 * d, w * .042f));
        p.setColor(0xFF000000 | ICE);
        c.drawText(clock, r, top + 24 * d, p);
        p.setTextSize(Math.min(8.5f * d, w * .023f));
        p.setColor(online ? 0xFF4DFFA6 : 0xFFFF5C7A);
        c.drawText(link + " ●", r, top + 40 * d, p);
        p.setColor(0xFF000000 | stateColor());
        c.drawText(STATES[state] + " ▸", r, top + 54 * d, p);
        // Başlık altı ışık çizgisi
        float y = top + 72 * d;
        line(c, x, y, w * .34f, y, 1.5f * d, argb(210, TEAL));
        line(c, w * .34f, y, w * .34f + 7 * d, y + 6 * d, 1.5f * d, argb(170, TEAL));
        line(c, w * .34f + 7 * d, y + 6 * d, w - x, y + 6 * d, d, argb(70, BLUE));
        float k = frac(t * .16f);
        light(c, 1, x + k * (w - 2 * x), y + (k < .34f ? 0 : 6 * d), 16 * d, 3 * d, 220);
    }

    private int stateColor() {
        return state == LISTENING ? 0x4DFFA6 : state == THINKING ? 0xFFC857 : state == SPEAKING ? FUCHSIA : state == LOCATING ? BLUE : TEAL;
    }

    // ---------- Sahne: çekirdek ve paneller ----------

    void stage(Canvas c, float top, float bottom) {
        float height = bottom - top;
        if (height < 60 * d) return;
        boolean panels = height > w * .7f;
        float cx = w / 2, cy = top + height * (panels ? .43f : .45f);
        float r = Math.min(w * .27f, height * (panels ? .3f : .34f));
        core(c, cx, cy + sin(t * 1.1f) * r * .045f, r, cy + r * 1.42f);
        waves(c, cx, cy, r);
        if (panels) {
            float pw = w * .285f, unit = pw / 100, sway = lean * 6 * d;
            statusPanel(c, w * .025f + sway, top + height * .03f, unit);
            neuralPanel(c, w * .69f + sway, top + height * .015f, unit);
            dataPanel(c, w * .02f - sway, bottom - 84 * unit, unit);
            linkPanel(c, w * .695f - sway, bottom - 80 * unit, unit);
            energyBar(c, cx, bottom - 30 * unit, unit);
        }
        burst(c);
    }

    private void turn(float[][] in, float[][] out, float ry, float rx, float cx, float cy, float scale) {
        float cy1 = cos(ry), sy1 = sin(ry), cx1 = cos(rx), sx1 = sin(rx);
        for (int i = 0; i < in.length; i++) {
            float x = in[i][0] * cy1 + in[i][2] * sy1, z = -in[i][0] * sy1 + in[i][2] * cy1;
            float y = in[i][1] * cx1 - z * sx1;
            z = in[i][1] * sx1 + z * cx1;
            float k = 4 / (4 - z);
            out[i][0] = cx + x * scale * k;
            out[i][1] = cy + y * scale * k;
            out[i][2] = z;
        }
    }

    private void hexagon(float cx, float cy, float rx, float ry, float spin) {
        path.rewind();
        for (int i = 0; i < 6; i++) {
            float a = spin + i * 1.047198f, x = cx + cos(a) * rx, y = cy + sin(a) * ry;
            if (i == 0) path.moveTo(x, y); else path.lineTo(x, y);
        }
        path.close();
    }

    private void core(Canvas c, float cx, float cy, float r, float base) {
        float breathe = 1 + .03f * sin(t * 1.7f) + loud * .1f;
        float bright = .75f + .25f * energy;
        light(c, 2, cx, cy, r * 2.1f, r * 2.1f, 70 + 60 * energy);
        light(c, 1, cx, cy, r * 1.35f, r * 1.35f, 90 + 90 * energy);

        // Alttaki holografik yansıtıcı: altıgen taban ve yukarı doğru ışık huzmesi
        if (Math.abs(beamTop - cy) > 4 * d || Math.abs(beamBottom - base) > 4 * d) {
            beamTop = cy;
            beamBottom = base;
            beamShade = new LinearGradient(0, cy, 0, base, BLUE, 0x66000000 | BLUE, Shader.TileMode.CLAMP);
        }
        path.rewind();
        path.moveTo(cx - r * .34f, base);
        path.lineTo(cx + r * .34f, base);
        path.lineTo(cx + r * .8f, cy);
        path.lineTo(cx - r * .8f, cy);
        path.close();
        add.setStyle(Paint.Style.FILL);
        add.setShader(beamShade);
        add.setAlpha((int) (110 + 80 * energy));
        c.drawPath(path, add);
        add.setShader(null);
        light(c, 0, cx, base, r * .85f, r * .2f, 160 + 80 * energy);
        for (int i = 0; i < 3; i++) {
            hexagon(cx, base + i * 5 * d, r * (.42f + i * .2f), r * (.1f + i * .048f), t * (i == 1 ? -.5f : .35f));
            add.setStyle(Paint.Style.STROKE);
            add.setStrokeWidth((i == 0 ? 2 : 1) * d);
            add.setColor(argb(200 - i * 60, i == 1 ? VIOLET : TEAL));
            c.drawPath(path, add);
        }

        float ry = t * .24f + yaw, rx = .38f + .14f * sin(t * .31f) + pitch;
        turn(ICO, ico, ry, rx, cx, cy, r * 1.08f * breathe);
        turn(GEM, gem, -ry * 1.6f, rx * .5f, cx, cy, r * .92f * breathe);
        turn(OCT, oct, t * 1.3f + yaw, t * .7f, cx, cy, r * .25f * breathe);

        cage(c, false, bright);
        shards(c, cx, cy, r, false);
        faces(c, false, bright);
        particles(c, cx, cy, r, breathe);
        // İç çekirdek
        light(c, 5, cx, cy, r * .62f * breathe, r * .62f * breathe, 180 + 75 * energy);
        light(c, 4, cx, cy, r * (.2f + .08f * energy + .06f * loud), r * (.2f + .08f * energy + .06f * loud), 255);
        for (int[] e : OCT_EDGES)
            line(c, oct[e[0]][0], oct[e[0]][1], oct[e[1]][0], oct[e[1]][1], 1.4f * d, argb(215, ICE));
        faces(c, true, bright);
        cage(c, true, bright);
        shards(c, cx, cy, r, true);
    }

    /** Dış geometrik kafes (ikosahedron); arkadaki kenarlar önce ve soluk çizilir. */
    private void cage(Canvas c, boolean front, float bright) {
        for (int i = 0; i < ICO_EDGES.length; i++) {
            float[] a = ico[ICO_EDGES[i][0]], b = ico[ICO_EDGES[i][1]];
            float z = (a[2] + b[2]) / 2;
            if (z > 0 != front) continue;
            int color = holo(i / 30f + t * .06f);
            if (front) line(c, a[0], a[1], b[0], b[1], 4.5f * d, argb(38 * bright, color));
            line(c, a[0], a[1], b[0], b[1], (front ? 1.3f : .8f) * d, argb((front ? 220 : 80) * bright, color));
        }
        for (int i = 0; i < 12; i++) {
            if (ico[i][2] > 0 != front) continue;
            float s = (front ? 8 : 5) * d;
            light(c, i % 4, ico[i][0], ico[i][1], s, s, front ? 255 : 130);
        }
    }

    /** Yarı saydam kristal yüzeyler; renk, yüzeyin açısıyla değişir. */
    private void faces(Canvas c, boolean front, float bright) {
        for (int i = 0; i < GEM_FACES.length; i++) {
            float[] a = gem[GEM_FACES[i][0]], b = gem[GEM_FACES[i][1]], q = gem[GEM_FACES[i][2]];
            float z = (a[2] + b[2] + q[2]) / 3;
            if (z > 0 != front) continue;
            path.rewind();
            path.moveTo(a[0], a[1]);
            path.lineTo(b[0], b[1]);
            path.lineTo(q[0], q[1]);
            path.close();
            float facing = Math.abs((b[0] - a[0]) * (q[1] - a[1]) - (b[1] - a[1]) * (q[0] - a[0]))
                    / (1 + (w * .27f) * (w * .27f) * .6f);
            int color = holo(i / 12f + z * .5f + t * .05f);
            add.setStyle(Paint.Style.FILL);
            add.setColor(argb((front ? 34 + 70 * Math.min(1, facing) : 36) * bright, color));
            c.drawPath(path, add);
            add.setStyle(Paint.Style.STROKE);
            add.setStrokeWidth((front ? 1.6f : 1) * d);
            add.setColor(argb((front ? 210 : 90) * bright, mix(color, ICE, .45f)));
            c.drawPath(path, add);
        }
    }

    private void particles(Canvas c, float cx, float cy, float r, float breathe) {
        for (int i = 0; i < 64; i++) {
            float a = phase * (.5f + (i % 7) * .11f) + i * 2.39996f;
            float level = sin(phase * (.23f + (i % 5) * .06f) + i * 1.7f);
            float ring = r * .46f * breathe * (1 - level * level * .7f) * (.35f + .65f * frac(i * .618034f));
            float x = cx + cos(a) * ring, y = cy + level * r * .66f, z = sin(a);
            float s = (2.2f + (i % 3) + z) * d * (1 + .4f * energy);
            light(c, i % 5, x, y, s * 1.5f, s * 1.5f, 160 + 90 * z);
        }
    }

    /** Çekirdeğin çevresinde süzülen kristal kırıkları. */
    private void shards(Canvas c, float cx, float cy, float r, boolean front) {
        for (int i = 0; i < 9; i++) {
            float a = phase * .22f + i * .698f, z = sin(a);
            if (z > 0 != front) continue;
            float x = cx + cos(a) * r * 1.34f, y = cy + z * r * .3f + sin(t * .9f + i * 2) * r * .22f + cos(a) * r * .16f;
            float tall = r * (.07f + (i % 3) * .022f) * (1 + z * .25f), wide = tall * .38f, spin = sin(t * 1.4f + i) * wide;
            path.rewind();
            path.moveTo(x, y - tall);
            path.lineTo(x + wide, y);
            path.lineTo(x, y + tall);
            path.lineTo(x - wide, y);
            path.close();
            int color = holo(i / 9f + t * .04f);
            add.setStyle(Paint.Style.FILL);
            add.setColor(argb(front ? 110 : 55, color));
            c.drawPath(path, add);
            add.setStyle(Paint.Style.STROKE);
            add.setStrokeWidth(d);
            add.setColor(argb(front ? 230 : 110, color));
            c.drawPath(path, add);
            line(c, x + spin, y, x, y - tall, d, argb(front ? 170 : 80, ICE));
            line(c, x + spin, y, x, y + tall, d, argb(front ? 170 : 80, ICE));
        }
    }

    /** Dinlerken ve konuşurken çekirdeğin iki yanına yayılan ses dalgaları. */
    private void waves(Canvas c, float cx, float cy, float r) {
        if (state != LISTENING && state != SPEAKING) return;
        for (int side = -1; side <= 1; side += 2)
            for (int layer = 0; layer < 3; layer++) {
                float px = cx + side * r * .95f, py = cy;
                int color = layer == 0 ? stateColor() : layer == 1 ? TEAL : VIOLET;
                for (int i = 1; i <= 28; i++) {
                    float k = i / 28f, x = cx + side * (r * .95f + k * (w / 2 - r * .95f));
                    float y = cy + sin(k * (11 + layer * 4) - t * (9 + layer * 2) + side) * (1 - k) * r * (.08f + .55f * loud) * (1 - layer * .22f);
                    line(c, px, py, x, y, (2.6f - layer * .7f) * d, argb((230 - layer * 60) * (1 - k * .7f), color));
                    px = x;
                    py = y;
                }
            }
        // Altta frekans çubukları
        for (int i = 0; i < 25; i++) {
            float x = cx + (i - 12) * r * .085f;
            float level = (.15f + .85f * loud) * Math.abs(sin(t * 9 + i * .83f) * cos(t * 3.3f + i * .41f)) * (1 - Math.abs(i - 12) / 15f);
            line(c, x, cy + r * 1.18f - level * r * .3f, x, cy + r * 1.18f + level * r * .3f, 2.5f * d, argb(225, holo(i / 25f)));
        }
    }

    private void burst(Canvas c) {
        float k = (t - burstAt) / .7f;
        if (k < 0 || k >= 1) return;
        for (int i = 0; i < 16; i++) {
            float a = i * .3927f, in = w * .2f * k, out = in + w * .07f * (1 - k);
            line(c, burstX + cos(a) * in, burstY + sin(a) * in, burstX + cos(a) * out, burstY + sin(a) * out,
                    2.5f * d * (1 - k), argb(255 * (1 - k), holo(i / 16f)));
        }
        light(c, 4, burstX, burstY, w * .1f * k, w * .1f * k, 200 * (1 - k));
    }

    // ---------- Holografik cam paneller ----------

    /**
     * Panelin yerel koordinatlarını (genişlik 100) perspektifli dörtgene oturtur.
     * tilt &gt; 0 ise sağ kenar, &lt; 0 ise sol kenar geriye yatar.
     */
    private void open(Canvas c, float x, float y, float unit, float height, float tilt, int color, int shape) {
        float inset = height * Math.abs(tilt);
        src[0] = 0; src[1] = 0; src[2] = 100; src[3] = 0; src[4] = 100; src[5] = height; src[6] = 0; src[7] = height;
        dst[0] = x; dst[1] = y + (tilt < 0 ? inset * unit : 0);
        dst[2] = x + 100 * unit; dst[3] = y + (tilt > 0 ? inset * unit : 0);
        dst[4] = x + 100 * unit; dst[5] = y + (height - (tilt > 0 ? inset : 0)) * unit;
        dst[6] = x; dst[7] = y + (height - (tilt < 0 ? inset : 0)) * unit;
        matrix.setPolyToPoly(src, 0, dst, 0, 4);
        c.save();
        c.concat(matrix);
        outline(shape, height);
        p.setStyle(Paint.Style.FILL);
        p.setColor(0x8C07122E);
        c.drawPath(path, p);
        add.setStyle(Paint.Style.FILL);
        add.setColor(argb(20, color));
        c.drawPath(path, add);
        add.setStyle(Paint.Style.STROKE);
        add.setStrokeWidth(2.6f);
        add.setColor(argb(45, color));
        c.drawPath(path, add);
        add.setStrokeWidth(.8f);
        add.setColor(argb(200, color));
        c.drawPath(path, add);
        // Camdan geçen tarama ışığı
        float scan = frac(t * .19f + shape * .27f) * height;
        line(c, 4, scan, 96, scan, 1.4f, argb(50, color));
    }

    private void outline(int shape, float height) {
        path.rewind();
        float[][] v;
        if (shape == 0) v = new float[][]{{0, 0}, {78, 0}, {100, 18}, {100, height}, {10, height}, {0, height - 9}};
        else if (shape == 1) v = new float[][]{{14, 0}, {100, 0}, {100, height - 20}, {82, height}, {0, height}, {0, 12}};
        else if (shape == 2) v = new float[][]{{0, 7}, {7, 0}, {42, 0}, {50, 7}, {100, 7}, {100, height - 7}, {93, height}, {0, height}};
        else v = new float[][]{{0, 0}, {100, 0}, {100, height * .55f}, {92, height * .66f}, {92, height}, {8, height}, {0, height - 8}};
        path.moveTo(v[0][0], v[0][1]);
        for (int i = 1; i < v.length; i++) path.lineTo(v[i][0], v[i][1]);
        path.close();
    }

    private void text(Canvas c, String s, float x, float y, float size, int color, boolean bold) {
        p.setStyle(Paint.Style.FILL);
        p.setTextAlign(Paint.Align.LEFT);
        p.setTypeface(Typeface.create(Typeface.MONOSPACE, bold ? Typeface.BOLD : Typeface.NORMAL));
        p.setTextSize(size);
        p.setColor(color);
        c.drawText(s, x, y, p);
    }

    private void title(Canvas c, String s, float y, int color) {
        text(c, s, 7, y, 9, 0xFF000000 | color, true);
        line(c, 7, y + 4, 40, y + 4, 1.2f, argb(220, color));
        line(c, 43, y + 4, 93, y + 4, .5f, argb(90, color));
    }

    private void statusPanel(Canvas c, float x, float y, float unit) {
        open(c, x, y, unit, 66, .1f, TEAL, 0);
        title(c, "AI SYSTEM STATUS", 14, TEAL);
        text(c, "DURUM", 7, 29, 7, 0x99BFD6F5, false);
        text(c, STATES[state], 40, 29, 7.5f, 0xFF000000 | stateColor(), true);
        text(c, "MODEL", 7, 40, 7, 0x99BFD6F5, false);
        text(c, persona, 40, 40, 7.5f, 0xFF000000 | accent, true);
        text(c, "GEMİNİ", 7, 51, 7, 0x99BFD6F5, false);
        text(c, hasKey ? "HAZIR" : "ANAHTAR YOK", 40, 51, 7.5f, hasKey ? 0xFF4DFFA6 : 0xFFFFC857, true);
        for (int i = 0; i < 14; i++) {
            boolean on = i <= (int) (frac(phase * .18f) * 16);
            line(c, 8 + i * 6, 59, 11 + i * 6, 59, 2.4f, argb(on ? 230 : 55, TEAL));
        }
        c.restore();
    }

    private void neuralPanel(Canvas c, float x, float y, float unit) {
        open(c, x, y, unit, 80, -.11f, VIOLET, 1);
        title(c, "NEURAL NETWORK", 15, VIOLET);
        int[] layers = {3, 4, 4, 2};
        float fire = frac(phase * .5f) * 3;
        for (int l = 0; l < 3; l++)
            for (int i = 0; i < layers[l]; i++)
                for (int j = 0; j < layers[l + 1]; j++) {
                    float x1 = 12 + l * 25, y1 = 49 + (i - (layers[l] - 1) / 2f) * 14;
                    float x2 = 37 + l * 25, y2 = 49 + (j - (layers[l + 1] - 1) / 2f) * 14;
                    line(c, x1, y1, x2, y2, .5f, argb(55, VIOLET));
                    if ((int) fire == l && (i * 3 + j + (int) (phase * .5f)) % 4 == 0) {
                        float k = fire - l;
                        light(c, 0, x1 + (x2 - x1) * k, y1 + (y2 - y1) * k, 4.5f, 4.5f, 255);
                    }
                }
        for (int l = 0; l < 4; l++)
            for (int i = 0; i < layers[l]; i++) {
                float pulse = .5f + .5f * sin(phase * 3 - l * 1.4f + i);
                light(c, l == 3 ? 3 : 2, 12 + l * 25, 49 + (i - (layers[l] - 1) / 2f) * 14, 4 + 2 * pulse, 4 + 2 * pulse, 255);
            }
        c.restore();
    }

    private void dataPanel(Canvas c, float x, float y, float unit) {
        open(c, x, y, unit, 82, .08f, BLUE, 2);
        title(c, "DATA PROCESSING", 19, BLUE);
        for (int i = 0; i < 18; i++) {
            float v = .12f + .88f * Math.abs(sin(phase * 1.6f + i * .9f) * cos(phase * .7f + i * .37f));
            if (state == IDLE) v *= .55f;
            line(c, 9 + i * 4.8f, 58, 9 + i * 4.8f, 58 - v * 28, 3, argb(210, mix(BLUE, TEAL, v)));
        }
        line(c, 7, 60, 93, 60, .5f, argb(120, BLUE));
        float px = 7, py = 71;
        for (int i = 1; i <= 24; i++) {
            float nx = 7 + i * 3.6f, ny = 71 + sin(phase * 2.2f + i * .8f) * sin(i * .35f + phase * .4f) * 6;
            line(c, px, py, nx, ny, .9f, argb(220, FUCHSIA));
            px = nx;
            py = ny;
        }
        c.restore();
    }

    private void linkPanel(Canvas c, float x, float y, float unit) {
        open(c, x, y, unit, 78, -.08f, FUCHSIA, 3);
        title(c, "SYSTEM CONNECTION", 14, FUCHSIA);
        text(c, link, 7, 31, 9.5f, online ? 0xFF4DFFA6 : 0xFFFF5C7A, true);
        for (int i = 0; i < 5; i++)
            line(c, 72 + i * 5, 32, 72 + i * 5, 29 - i * 2.4f, 2.6f, argb(online ? 230 : 50, TEAL));
        line(c, 16, 52, 84, 52, .7f, argb(130, FUCHSIA));
        for (int i = 0; i < 3; i++) {
            float k = frac(phase * .35f + i / 3f);
            if (online) light(c, i % 2 == 0 ? 0 : 3, 16 + 68 * k, 52, 5, 5, 255);
        }
        light(c, 0, 16, 52, 9, 9, 230);
        light(c, 3, 84, 52, 9, 9, online ? 230 : 60);
        text(c, "CİHAZ", 7, 70, 6.5f, 0x99BFD6F5, false);
        text(c, "AĞ", 78, 70, 6.5f, 0x99BFD6F5, false);
        c.restore();
    }

    private void energyBar(Canvas c, float cx, float y, float unit) {
        float half = w * .185f, tall = 24 * unit, cut = 9 * unit;
        path.rewind();
        path.moveTo(cx - half + cut, y);
        path.lineTo(cx + half - cut, y);
        path.lineTo(cx + half, y + tall / 2);
        path.lineTo(cx + half - cut, y + tall);
        path.lineTo(cx - half + cut, y + tall);
        path.lineTo(cx - half, y + tall / 2);
        path.close();
        p.setStyle(Paint.Style.FILL);
        p.setColor(0x8C07122E);
        c.drawPath(path, p);
        add.setStyle(Paint.Style.STROKE);
        add.setStrokeWidth(d);
        add.setColor(argb(190, TEAL));
        c.drawPath(path, add);
        p.setTextAlign(Paint.Align.CENTER);
        p.setTypeface(Typeface.create(Typeface.MONOSPACE, Typeface.BOLD));
        p.setTextSize(8 * unit);
        p.setColor(0xFF000000 | ICE);
        c.drawText("CORE ENERGY  %" + battery, cx, y + 10 * unit, p);
        float step = (half * 2 - cut * 3) / 16, start = cx - half + cut * 1.5f;
        add.setStyle(Paint.Style.FILL);
        add.setShader(cellShade);
        for (int i = 0; i < 16; i++) {
            boolean on = i < Math.round(battery * .16f);
            float wave = on ? .75f + .25f * sin(t * 3 - i * .45f) : .16f;
            float x = start + i * step;
            path.rewind();
            path.moveTo(x + 2 * unit, y + 14 * unit);
            path.lineTo(x + step, y + 14 * unit);
            path.lineTo(x + step - 2 * unit, y + 19.5f * unit);
            path.lineTo(x, y + 19.5f * unit);
            path.close();
            add.setAlpha((int) (255 * wave));
            c.drawPath(path, add);
        }
        add.setShader(null);
    }

    // ---------- Komut alanı ----------

    void commandFrame(Canvas c, float left, float top, float right, float bottom) {
        float radius = (bottom - top) / 2;
        box.set(left, top, right, bottom);
        p.setStyle(Paint.Style.FILL);
        p.setColor(0xB3081231);
        c.drawRoundRect(box, radius, radius, p);
        slide.setTranslate(frac(t * .12f) * w * .5f, 0);
        edgeShade.setLocalMatrix(slide);
        add.setStyle(Paint.Style.STROKE);
        add.setShader(edgeShade);
        add.setStrokeWidth(6 * d);
        add.setAlpha(state == IDLE ? 45 : 100);
        c.drawRoundRect(box, radius, radius, add);
        add.setStrokeWidth(1.5f * d);
        add.setAlpha(255);
        c.drawRoundRect(box, radius, radius, add);
        add.setShader(null);
        // Üst kenarda cam parlaması
        line(c, left + radius, top + 4 * d, right - radius, top + 4 * d, d, 0x30FFFFFF);
    }
}
