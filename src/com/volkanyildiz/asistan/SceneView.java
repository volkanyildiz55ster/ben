package com.volkanyildiz.asistan;

import android.content.Context;
import android.graphics.*;
import android.os.BatteryManager;
import android.view.View;
import java.io.InputStream;
import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.Locale;

/** Robot sahnesi: resim + gözlerde, göğüste ve platformda hareketli ışıklar. */
public class SceneView extends View {
    public static final int IDLE = 0, LISTENING = 1, THINKING = 2, SPEAKING = 3, LOCATING = 4;
    private final long born = System.nanoTime();
    private final float[][] taps = new float[6][3];
    private int nextTap;
    private final Matrix sweep = new Matrix();
    public boolean animated = true;
    /** true: holografik çekirdek, false: robot görselleri. */
    public boolean hologram = true;
    private final HudCore core = new HudCore();
    private final HudArt art = new HudArt();
    /** Bilim kurgu gösterge katmanı. */
    public boolean scifi = true;
    /** Seçili asistan modelinin adı; varsayılan modelde boş. */
    String persona = "";
    /** Arkadaki 3B çekirdek; yoksa veya çalışmazsa 2B çizilir. */
    CoreView core3d;
    /** Mikrofon ses seviyesi 0..1; -1 ise yapay dalga. */
    public float level = -1;
    private float mix;
    private long frame;
    public int accent = 0x5CFFE1;
    private int state = IDLE;
    private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG | Paint.FILTER_BITMAP_FLAG);
    private final Matrix matrix = new Matrix();
    private final RectF box = new RectF();
    private final Bitmap idle, talking;
    private final SimpleDateFormat clock = new SimpleDateFormat("HH:mm", new Locale("tr", "TR"));

    public SceneView(Context c) {
        super(c);
        idle = load("bekleme.jpg");
        talking = load("konusma.jpg");
    }

    private Bitmap load(String name) {
        try {
            InputStream in = getContext().getAssets().open(name);
            try { return BitmapFactory.decodeStream(in); } finally { in.close(); }
        } catch (java.io.IOException e) { throw new IllegalStateException(e); }
    }

    public void setState(int s) { state = s; invalidate(); }

    /** Dokunulan yerde ışık patlaması (görünüm koordinatları). */
    public void burst(float x, float y) {
        taps[nextTap][0] = x;
        taps[nextTap][1] = y;
        taps[nextTap][2] = (System.nanoTime() - born) / 1e9f;
        nextTap = (nextTap + 1) % taps.length;
        invalidate();
    }

    private void effects(Canvas c, float w, float h, float s, float cx, float cy, int rgb, boolean lines) {
        float age = (System.nanoTime() - born) / 1e9f;

        // Açılışta ve sonra ara ara yukarıdan aşağı tarama çizgisi
        float k = age < 2 ? age / 2 : ((age - 2) % 7) / 2.5f;
        if (lines && k < 1) {
            float y = k * h;
            paint.setShader(new LinearGradient(0, y - h * .08f, 0, y, rgb, 0x66000000 | rgb, Shader.TileMode.CLAMP));
            c.drawRect(0, y - h * .08f, w, y, paint);
            paint.setShader(null);
        }

        // Kayan ışıklar
        paint.setStrokeWidth(2 * s);
        for (int i = 0; lines && i < 4; i++) {
            float p = (age * (.17f + i * .04f) + i * .31f) % 1;
            float x = p * w * 1.6f - w * .3f, y = h * (.2f + i * .13f) - p * h * .08f;
            paint.setColor(((int) (170 * Math.sin(p * Math.PI)) << 24) | rgb);
            c.drawLine(x, y, x - w * .09f, y + h * .0045f, paint);
        }

        // Konum ararken radar
        if (state == LOCATING) {
            float r = w * .44f;
            SweepGradient g = new SweepGradient(cx, cy, new int[]{rgb, rgb, 0x99000000 | rgb}, new float[]{0, .7f, 1});
            sweep.setRotate(age * 220 % 360, cx, cy);
            g.setLocalMatrix(sweep);
            paint.setShader(g);
            c.drawCircle(cx, cy, r, paint);
            paint.setShader(null);
            paint.setStyle(Paint.Style.STROKE);
            paint.setColor(0x99000000 | rgb);
            for (int i = 1; i <= 3; i++) c.drawCircle(cx, cy, r * i / 3, paint);
            c.drawLine(cx - r, cy, cx + r, cy, paint);
            c.drawLine(cx, cy - r, cx, cy + r, paint);
            paint.setStyle(Paint.Style.FILL);
        }

        // Dokunma patlamaları
        for (float[] tap : taps) {
            float p = (age - tap[2]) / .8f;
            if (tap[2] == 0 || p >= 1) continue;
            int alpha = (int) (255 * (1 - p)) << 24;
            paint.setStyle(Paint.Style.STROKE);
            paint.setStrokeWidth(5 * s * (1 - p));
            paint.setColor(alpha | rgb);
            c.drawCircle(tap[0], tap[1], w * .22f * p, paint);
            paint.setStyle(Paint.Style.FILL);
            for (int i = 0; i < 14; i++) {
                double a = i * Math.PI * 2 / 14;
                c.drawCircle(tap[0] + (float) Math.cos(a) * w * .28f * p, tap[1] + (float) Math.sin(a) * w * .28f * p, 5 * s * (1 - p), paint);
            }
        }
    }

    private void glow(Canvas c, float x, float y, float r, int rgb, int alpha) {
        paint.setShader(new RadialGradient(x, y, r, (alpha << 24) | rgb, rgb, Shader.TileMode.CLAMP));
        c.drawCircle(x, y, r, paint);
        paint.setShader(null);
    }

    @Override protected void onDraw(Canvas c) {
        float w = getWidth(), h = getHeight();
        if (w <= 0 || h <= 0) return;
        float t = animated ? (System.nanoTime() / 1000000 % 3600000) / 1000f : 0;
        boolean wave = state == SPEAKING || state == THINKING;
        int rgb = state == LISTENING ? 0x5CFF9D : state == THINKING ? 0xFFC83C : state == LOCATING ? 0x5CB8FF : accent;
        float speed = state == IDLE ? 1 : 3;

        if (hologram) {
            float loud = state == LISTENING && level >= 0 ? level : state == SPEAKING
                    ? .45f + .4f * (float) Math.abs(Math.sin(t * 8) * Math.cos(t * 3.1f)) : state == THINKING ? .4f : 0;
            boolean real = core3d != null && !core3d.failed;
            if (real) core3d.update(rgb, Math.min(1, loud), speed, animated);
            else {
                c.drawColor(0xFF07080E);
                core.draw(c, w, h, t, speed, loud, rgb);
            }
            // 3B görünümde süs çizgileri kapalı; yalnızca dokunma ve konum radarı
            if (animated) effects(c, w, h, w / 756, w / 2, h * .38f, rgb, !real);
            if (scifi) readout(c, w, h, t, rgb, loud);
            else status(c, w, h, rgb);
            return;
        }

        // Robot ekranın üst-orta bölümünde kalsın diye resim biraz yukarı kaydırılır.
        long nowNanos = System.nanoTime();
        float dt = frame == 0 ? 0 : Math.min(.1f, (nowNanos - frame) / 1e9f);
        frame = nowNanos;
        // İki robot görseli arasında yumuşak geçiş
        float target = wave ? 1 : 0;
        mix = !animated ? target : mix < target ? Math.min(target, mix + dt * 3) : Math.max(target, mix - dt * 3);
        Bitmap image = idle;
        float s = Math.max(w / image.getWidth(), h / image.getHeight());
        // Robot havada hafifçe süzülür
        float left = (w - image.getWidth() * s) / 2, top = -h * .12f + (animated ? (float) Math.sin(t * 1.4f) * 9 * s : 0);
        c.drawColor(wave ? 0xFF030C1D : 0xFF080F1A);
        matrix.setScale(s, s);
        matrix.postTranslate(left, top);
        paint.setAlpha(255);
        c.drawBitmap(image, matrix, paint);
        if (mix > 0) {
            paint.setAlpha((int) (255 * mix));
            c.drawBitmap(talking, matrix, paint);
            paint.setAlpha(255);
        }
        float bottom = top + image.getHeight() * s;
        paint.setShader(new LinearGradient(0, bottom - h * .1f, 0, bottom,
                wave ? 0x00030C1D : 0x00080F1A, wave ? 0xFF030C1D : 0xFF080F1A, Shader.TileMode.CLAMP));
        c.drawRect(0, bottom - h * .1f, w, bottom, paint);
        paint.setShader(null);

        float pulse = .5f + .5f * (float) Math.sin(t * 2.5f * speed);
        float eyeY = wave ? 517 : 495;
        glow(c, left + 325 * s, top + eyeY * s, (24 + 14 * pulse) * s, rgb, 90 + (int) (100 * pulse));
        glow(c, left + 430 * s, top + eyeY * s, (24 + 14 * pulse) * s, rgb, 90 + (int) (100 * pulse));
        if (!wave) glow(c, left + 378 * s, top + 640 * s, (35 + 30 * pulse) * s, rgb, 80 + (int) (100 * pulse));

        // Platform: dönen ışık yayları ve yayılan halkalar
        float px = left + 378 * s, py = top + (wave ? 887 : 895) * s;
        float rx = (wave ? 170 : 150) * s, ry = 42 * s;
        paint.setStyle(Paint.Style.STROKE);
        paint.setStrokeWidth(4 * s);
        box.set(px - rx, py - ry, px + rx, py + ry);
        paint.setColor(0xDD000000 | rgb);
        for (int i = 0; i < 3; i++) c.drawArc(box, i * 120 + t * 70 * speed, 40, false, paint);
        for (int i = 0; i < 3; i++) {
            float k = (t * .4f * speed + i / 3f) % 1;
            box.set(px - rx * (1 + .7f * k), py - ry * (1 + .7f * k), px + rx * (1 + .7f * k), py + ry * (1 + .7f * k));
            paint.setColor(((int) (150 * (1 - k)) << 24) | rgb);
            c.drawOval(box, paint);
        }
        paint.setStyle(Paint.Style.FILL);

        // Mikrofon sesine göre büyüyen halka
        if (state == LISTENING && this.level >= 0) {
            paint.setStyle(Paint.Style.STROKE);
            paint.setStrokeWidth(3 * s);
            for (int i = 0; i < 3; i++) {
                paint.setColor(((150 - i * 45) << 24) | rgb);
                c.drawCircle(w / 2, top + 640 * s, (250 + i * 30 + 110 * this.level) * s, paint);
            }
            paint.setStyle(Paint.Style.FILL);
        }

        // Yükselen parçacıklar
        for (int i = 0; i < 28; i++) {
            float k = (t * (.08f + (i % 5) * .018f) + i * .137f) % 1;
            float x = px + (float) Math.sin(i * 12.9898) * rx * 1.3f + (float) Math.sin(t + i) * 8 * s;
            paint.setColor(((int) (200 * Math.sin(k * Math.PI)) << 24) | rgb);
            c.drawCircle(x, py - k * 420 * s, (1.5f + i % 3) * s, paint);
        }

        // Dinlerken ve konuşurken ses dalgası
        if (state == LISTENING || state == SPEAKING) {
            paint.setColor(0xCC000000 | rgb);
            for (int i = 0; i < 31; i++) {
                float loud = state == LISTENING && this.level >= 0 ? .2f + 1.3f * this.level : 1;
                float level = loud * (float) Math.abs(Math.sin(t * 8 + i * .9) * Math.cos(t * 3 + i * .37)) * (1 - Math.abs(i - 15) / 18f);
                float x = w / 2 + (i - 15) * w * .018f, half = h * (.003f + .022f * level);
                c.drawRect(x - w * .004f, h * .185f - half, x + w * .004f, h * .185f + half, paint);
            }
        }

        if (animated) effects(c, w, h, s, w / 2, top + 640 * s, rgb, true);
        status(c, w, h, rgb);
    }

    private void readout(Canvas c, float w, float h, float t, int rgb, float loud) {
        String[] names = {"HAZIR", "DİNLİYOR", "DÜŞÜNÜYOR", "KONUŞUYOR", "TARIYOR"};
        BatteryManager bm = (BatteryManager) getContext().getSystemService(Context.BATTERY_SERVICE);
        String place = getContext().getSharedPreferences("ayarlar", Context.MODE_PRIVATE).getString("place", "");
        place = place.split(",")[0].trim().toUpperCase(new Locale("tr", "TR"));
        if (place.length() > 14) place = place.substring(0, 13) + "…";
        art.draw(c, w, h, t, rgb, Math.min(1, loud), new String[]{clock.format(new Date()),
                "%" + bm.getIntProperty(BatteryManager.BATTERY_PROPERTY_CAPACITY),
                state == IDLE && !persona.isEmpty() ? persona : names[state], place.isEmpty() ? "—" : place});
        if (animated) postInvalidateDelayed(32);
    }

    private void status(Canvas c, float w, float h, int rgb) {
        String[] names = {hologram ? "ÇEKİRDEĞE DOKUN" : "ROBOTA DOKUN", "DİNLİYORUM", "DÜŞÜNÜYORUM", "KONUŞUYORUM", "KONUM ARANIYOR"};
        BatteryManager bm = (BatteryManager) getContext().getSystemService(Context.BATTERY_SERVICE);
        paint.setTypeface(Typeface.MONOSPACE);
        paint.setTextAlign(Paint.Align.CENTER);
        paint.setTextSize(w * .033f);
        paint.setColor(0xFF000000 | rgb);
        c.drawText(clock.format(new Date()) + "  ·  PİL %" + bm.getIntProperty(BatteryManager.BATTERY_PROPERTY_CAPACITY)
                + "  ·  " + names[state], w / 2, h * .15f, paint);

        if (animated) postInvalidateDelayed(32);
    }
}
