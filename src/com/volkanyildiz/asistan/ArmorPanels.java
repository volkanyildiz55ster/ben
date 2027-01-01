package com.volkanyildiz.asistan;

import android.content.Context;
import android.content.Intent;
import android.graphics.*;
import android.view.View;

/** Ana ekranın panelleri. */
final class ArmorPanels {
    private static final int GOOD = 0xFF35E39A, WARN = 0xFFFFC04D;

    static HoloPanel[] all(Context c) { return new HoloPanel[]{new Greeting(c), new Status(c), new Place(c), new Recent(c)}; }

    /** Selamlama ve sıradaki hatırlatıcı; dokununca hatırlatıcılar açılır. */
    static final class Greeting extends HoloPanel {
        private final Path shield = new Path();
        private int seen = -1;
        private String line = "";

        Greeting(final Context c) {
            super(c, "", FxDraw.TEAL);
            setContentDescription("Hatırlatıcılar");
            setOnClickListener(new OnClickListener() {
                public void onClick(View v) { FxSound.key(); c.startActivity(new Intent(c, RemindersActivity.class)); }
            });
        }

        float units() { return 46; }

        void body(Canvas c) {
            if (seen != ArmorData.version) {
                seen = ArmorData.version;
                line = fit(ArmorData.next, 6.6f, 84, false);
            }
            emblem(c, p, shield, 15, 15.5f, 9.5f);
            text(c, ArmorData.greeting, 29, 12.5f, 6.4f, FxSkin.dim, false);
            text(c, "Volkan", 29, 23, 11, 0xFFF4FAFF, true);
            text(c, "Sıradaki hatırlatıcı", 8, 32.5f, 5.6f, FxSkin.dim, false);
            text(c, line, 8, 41, 6.6f, 0xFFE2F1FF, false);
        }

        String[][] detail() { return new String[0][]; }
    }

    /** Pil halkası, asistan durumu ve gerçek izin/bağlantı bilgileri. */
    static final class Status extends HoloPanel {
        private static final String[] LABELS = {"İnternet", "Gemini", "Mikrofon", "Bildirim"};
        private final RectF box = new RectF(36, 23, 64, 51);

        Status(Context c) { super(c, "SİSTEM DURUMU", FxDraw.TEAL); }

        float units() { return 101; }

        private static boolean ok(int i) { return i == 0 ? FxState.online : i == 1 ? FxState.hasKey : i == 2 ? ArmorData.mic : ArmorData.notify; }

        private static String value(int i) {
            boolean ok = ok(i);
            return i == 0 ? (!ok ? "Yok" : FxState.link.startsWith("Wi") ? "Wi-Fi" : FxState.link.startsWith("MOB") ? "Mobil" : "Var")
                    : i == 1 ? (ok ? "Hazır" : "Anahtar yok") : i == 2 ? (ok ? "İzinli" : "İzin yok") : ok ? "Açık" : "Kapalı";
        }

        private static int batteryColor() { return FxState.battery <= 20 ? 0xFF5C7A : 0x35E39A; }

        void body(Canvas c) {
            int tone = batteryColor();
            add.setStyle(Paint.Style.STROKE);
            add.setStrokeCap(Paint.Cap.BUTT);
            add.setStrokeWidth(4);
            add.setColor(FxDraw.argb(50, tone));
            c.drawArc(box, 0, 360, false, add);
            add.setColor(FxDraw.argb(235, tone));
            c.drawArc(box, -90, 3.6f * FxState.battery, false, add);
            add.setStrokeWidth(.6f);
            add.setColor(FxDraw.argb(140, tone));
            c.drawCircle(50, 37, 17.5f, add);
            p.setTextAlign(Paint.Align.CENTER);
            text(c, "%" + FxState.battery, 50, 38.5f, 8.2f, 0xFFF4FAFF, true);
            text(c, "PİL", 50, 44, 4.6f, FxSkin.dim, false);
            text(c, FxState.NAMES[FxState.state], 50, 64, 8.6f, 0xFF000000 | (FxState.state == FxState.IDLE ? 0x35E39A : FxState.color()), true);
            p.setTextAlign(Paint.Align.LEFT);
            for (int i = 0; i < 4; i++) {
                float y = 72.5f + i * 7.5f;
                boolean ok = ok(i);
                p.setStyle(Paint.Style.FILL);
                p.setColor(ok ? GOOD : WARN);
                c.drawCircle(10, y - 2.2f, 2.9f, p);
                FxDraw.line(c, p, ok ? 8.7f : 10, ok ? y - 2.1f : y - 3.8f, ok ? 9.7f : 10, ok ? y - 1.1f : y - 2, .8f, 0xFF03101F);
                if (ok) FxDraw.line(c, p, 9.7f, y - 1.1f, 11.5f, y - 3.3f, .8f, 0xFF03101F);
                text(c, LABELS[i], 16, y, 6.2f, 0xFFD5E6FF, false);
                p.setTextAlign(Paint.Align.RIGHT);
                text(c, value(i), 93, y, 6.2f, ok ? 0xFFF4FAFF : WARN, true);
                p.setTextAlign(Paint.Align.LEFT);
            }
        }

        String[][] detail() {
            long ms = FxState.lastReplyMs;
            return new String[][]{{"Durum", FxState.NAMES[FxState.state]}, {"Model", FxState.persona},
                    {"Son yanıt", ms == 0 ? "Henüz yok" : (ms / 1000) + "," + (ms % 1000 / 100) + " sn"}, {"Ağ", FxState.link},
                    {"Pil", "%" + FxState.battery}};
        }
    }

    /** Kayıtlı konumun dünya haritasındaki yeri ve hava. */
    static final class Place extends HoloPanel {
        private int seen = -1;
        private String place = "", sky = "";
        private final WorldMap map = new WorldMap();

        Place(Context c) { super(c, "KONUM VE HAVA", FxDraw.TEAL); }

        float units() { return 80; }

        void body(Canvas c) {
            if (seen != ArmorData.version) {
                seen = ArmorData.version;
                place = fit(ArmorData.place, 7, 84, true);
                sky = fit(ArmorData.sky, 6.2f, 84, false);
            }
            map.flat(c, p, 6, 22.5f, 88, 0xFF2C6FD6);
            if (ArmorData.located) {
                float x = 6 + 88 * WorldMap.mapX(ArmorData.lon), y = 22.5f + 88 * 140 / 360f * WorldMap.mapY(ArmorData.lat);
                float k = FxDraw.frac(FxState.t * .6f);
                add.setStyle(Paint.Style.STROKE);
                add.setStrokeWidth(.8f);
                add.setColor(FxDraw.argb(230 * (1 - k), 0xFF6A5A));
                c.drawCircle(x, y, 1.5f + 7 * k, add);
                p.setStyle(Paint.Style.FILL);
                p.setColor(0xFFFF5548);
                c.drawCircle(x, y, 1.7f, p);
                p.setColor(0xFFFFFFFF);
                c.drawCircle(x, y, .7f, p);
            }
            text(c, place, 7, 66, 7, 0xFFF4FAFF, true);
            text(c, sky, 7, 74.5f, 6.2f, FxSkin.dim, false);
        }

        String[][] detail() {
            return new String[][]{{"Yer", ArmorData.place}, {"Hava", ArmorData.sky}, {"Saat", FxState.clock}};
        }
    }

    /** Son sesli ve yazılı komutlar. */
    static final class Recent extends HoloPanel {
        private static final int[] TONES = {0xFF2E8BFF, 0xFF35E39A, 0xFFFFB347, 0xFF8C7BFF};
        private final LineIcons icons = new LineIcons();
        private int seen = -1;
        private String[] lines = new String[0];

        Recent(Context c) { super(c, "SON KOMUTLAR", FxDraw.TEAL); }

        float units() { return 82; }

        void body(Canvas c) {
            if (seen != ArmorData.version) {
                seen = ArmorData.version;
                lines = new String[Math.min(4, ArmorData.said.length)];
                for (int i = 0; i < lines.length; i++) lines[i] = fit(ArmorData.said[i], 6.3f, 73, false);
            }
            if (lines.length == 0) {
                text(c, ArmorData.empty, 7, 36, 6.6f, FxSkin.dim, false);
                return;
            }
            for (int i = 0; i < lines.length; i++) {
                float y = 29 + i * 14.6f;
                p.setStyle(Paint.Style.FILL);
                p.setColor((TONES[i] & 0x00FFFFFF) | 0x50000000);
                c.drawCircle(12.5f, y, 5.2f, p);
                icons.draw(c, p, TileView.VOICE, 12.5f, y, 3, TONES[i]);
                text(c, lines[i], 21, y - .6f, 6.3f, 0xFFF0F7FF, false);
                text(c, ArmorData.ago[i], 21, y + 5.6f, 5, FxSkin.dim, false);
            }
        }

        String[][] detail() {
            if (ArmorData.said.length == 0) return new String[][]{{ArmorData.empty, ""}};
            String[][] out = new String[ArmorData.said.length][];
            for (int i = 0; i < out.length; i++) out[i] = new String[]{ArmorData.ago[i], ArmorData.said[i]};
            return out;
        }
    }

    /** Kalkan içinde yıldız: uygulamanın bu temadaki arması. */
    static void emblem(Canvas c, Paint p, Path path, float x, float y, float r) {
        path.rewind();
        path.moveTo(x, y - r);
        path.lineTo(x + r * .86f, y - r * .66f);
        path.lineTo(x + r * .8f, y + r * .2f);
        path.quadTo(x + r * .55f, y + r * .8f, x, y + r * 1.1f);
        path.quadTo(x - r * .55f, y + r * .8f, x - r * .8f, y + r * .2f);
        path.lineTo(x - r * .86f, y - r * .66f);
        path.close();
        p.setShader(null);
        p.setStyle(Paint.Style.FILL);
        p.setColor(0x66000000 | FxDraw.BLUE);
        c.drawPath(path, p);
        p.setStyle(Paint.Style.STROKE);
        p.setStrokeJoin(Paint.Join.ROUND);
        p.setStrokeWidth(r * .13f);
        p.setColor(0xFF000000 | FxDraw.TEAL);
        c.drawPath(path, p);
        path.rewind();
        for (int i = 0; i < 8; i++) {
            float a = i * .785398f - 1.570796f, q = r * (i % 2 == 0 ? .58f : .19f);
            if (i == 0) path.moveTo(x + FxDraw.cos(a) * q, y + FxDraw.sin(a) * q);
            else path.lineTo(x + FxDraw.cos(a) * q, y + FxDraw.sin(a) * q);
        }
        path.close();
        p.setStyle(Paint.Style.FILL);
        p.setColor(0xFFF2FAFF);
        c.drawPath(path, p);
    }
}
