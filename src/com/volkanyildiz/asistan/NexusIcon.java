package com.volkanyildiz.asistan;

import android.graphics.*;
import android.graphics.drawable.Drawable;
import java.util.HashMap;

/**
 * 24 birimlik tuvale çizilen ince çizgi simgeler. Komutlar: M x y, L x y, C (üçüncü derece eğri), Z kapat,
 * O x y r daire, R x y genişlik yükseklik köşe, D x y r dolu nokta.
 */
final class NexusIcon extends Drawable {
    private static final HashMap<String, String> DATA = new HashMap<String, String>();
    private static final HashMap<String, Path[]> READY = new HashMap<String, Path[]>();
    private final Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final String name;
    private final int size;
    private int color;

    static {
        put("plus", "M 12 5 L 12 19 M 5 12 L 19 12");
        put("menu", "M 4 7 L 20 7 M 4 12 L 15 12 M 4 17 L 20 17");
        put("close", "M 6 6 L 18 18 M 18 6 L 6 18");
        put("back", "M 19 12 L 5 12 M 11 6 L 5 12 L 11 18");
        put("go", "M 5 12 L 19 12 M 13 6 L 19 12 L 13 18");
        put("down", "M 7 10 L 12 15 L 17 10");
        put("right", "M 10 7 L 15 12 L 10 17");
        put("bottom", "M 12 5 L 12 19 M 6 13 L 12 19 L 18 13");
        put("chat", "M 5 5 L 19 5 C 20.5 5 21 5.8 21 7 L 21 14 C 21 15.5 20.3 16 19 16 L 11 16 L 6.5 20 L 6.5 16 L 5 16 C 3.6 16 3 15.4 3 14 L 3 7 C 3 5.7 3.6 5 5 5 Z D 8.3 10.5 1 D 12 10.5 1 D 15.7 10.5 1");
        put("history", "M 4.2 9 C 5.4 5.8 8.4 3.8 12 3.8 C 16.6 3.8 20.2 7.4 20.2 12 C 20.2 16.6 16.6 20.2 12 20.2 C 8.6 20.2 5.7 18.2 4.5 15.2 M 4 4.6 L 4 9.2 L 8.6 9.2 M 12 7.6 L 12 12.2 L 15.2 14");
        put("mic", "R 9 3 6 11 3 M 5.5 11 C 5.5 15 8.4 17.5 12 17.5 C 15.6 17.5 18.5 15 18.5 11 M 12 17.5 L 12 21 M 8.8 21 L 15.2 21");
        put("compass", "O 12 12 8.7 M 15.6 8.4 L 13.6 13.6 L 8.4 15.6 L 10.4 10.4 Z");
        put("gear", "O 12 12 3 M 12 2.8 L 13.6 2.8 L 14.2 5.3 L 16.2 6.2 L 18.4 4.9 L 20 6.7 L 18.5 8.8 L 19.2 10.8 L 21.6 11.3 L 21.6 13.6 L 19.1 14.1 L 18.3 16 L 19.6 18.2 L 17.9 19.8 L 15.8 18.4 L 13.8 19.2 L 13.2 21.6 L 10.8 21.6 L 10.2 19.2 L 8.2 18.4 L 6.1 19.8 L 4.4 18.2 L 5.7 16 L 4.9 14.1 L 2.4 13.6 L 2.4 11.3 L 4.8 10.8 L 5.5 8.8 L 4 6.7 L 5.6 4.9 L 7.8 6.2 L 9.8 5.3 L 10.4 2.8 Z");
        put("palette", "M 12 3.2 C 6.8 3.2 3 7.2 3 12 C 3 16.8 6.8 20.8 11.4 20.8 C 13.6 20.8 13.8 19 13 17.8 C 12 16.2 13 14.6 15 14.6 L 17.6 14.6 C 19.8 14.6 21 13.2 21 11.2 C 21 6.6 17 3.2 12 3.2 Z D 7.6 11.4 1.2 D 10 7.6 1.2 D 14.4 7.4 1.2");
        put("search", "O 10.8 10.8 6.6 M 15.7 15.7 L 20.4 20.4");
        put("user", "O 12 8.2 4.2 M 4.4 20.4 C 5 16.4 8 14.6 12 14.6 C 16 14.6 19 16.4 19.6 20.4");
        put("users", "O 9 8.4 3.6 M 2.8 19.8 C 3.2 16.2 5.6 14.6 9 14.6 C 12.4 14.6 14.8 16.2 15.2 19.8 M 15.2 5.2 C 17 5.2 18.6 6.6 18.6 8.5 C 18.6 10.3 17.2 11.7 15.5 11.8 M 17.6 14.9 C 19.8 15.5 21 17.2 21.3 19.8");
        put("send", "M 20.6 3.4 L 3.4 10.2 L 10.4 13.6 L 13.8 20.6 Z M 20.6 3.4 L 10.4 13.6");
        put("stop", "R 7 7 10 10 2.4");
        put("image", "R 3.4 4.4 17.2 15.2 3.4 O 8.6 9.4 1.7 M 4 17 L 9.2 12.8 L 12.6 15.8 L 16 11.8 L 20.4 16");
        put("camera", "M 8.2 6.8 L 9.6 4.6 L 14.4 4.6 L 15.8 6.8 L 18.4 6.8 C 20 6.8 20.8 7.6 20.8 9.2 L 20.8 17 C 20.8 18.6 20 19.4 18.4 19.4 L 5.6 19.4 C 4 19.4 3.2 18.6 3.2 17 L 3.2 9.2 C 3.2 7.6 4 6.8 5.6 6.8 Z O 12 12.9 3.6");
        put("code", "M 8.4 7 L 3.4 12 L 8.4 17 M 15.6 7 L 20.6 12 L 15.6 17 M 13.6 5 L 10.4 19");
        put("bulb", "M 9 17.4 C 9 15.6 6 13.8 6 9.8 C 6 6.2 8.7 3.4 12 3.4 C 15.3 3.4 18 6.2 18 9.8 C 18 13.8 15 15.6 15 17.4 Z M 9.6 20.6 L 14.4 20.6 M 12 12 L 12 17");
        put("globe", "O 12 12 8.7 M 3.3 12 L 20.7 12 M 12 3.3 C 7.4 8 7.4 16 12 20.7 M 12 3.3 C 16.6 8 16.6 16 12 20.7");
        put("more", "D 5.6 12 1.5 D 12 12 1.5 D 18.4 12 1.5");
        put("copy", "R 8.4 8.4 12 12 2.6 M 15.6 8.2 L 15.6 6 C 15.6 4.4 14.8 3.6 13.2 3.6 L 6 3.6 C 4.4 3.6 3.6 4.4 3.6 6 L 3.6 13.2 C 3.6 14.8 4.4 15.6 6 15.6 L 8.2 15.6");
        put("check", "M 5 12.6 L 10 17.4 L 19.4 7");
        put("sound", "M 4 9.6 L 7.4 9.6 L 12 5.4 L 12 18.6 L 7.4 14.4 L 4 14.4 Z M 15.4 9 C 17 10.8 17 13.2 15.4 15 M 18.2 6.4 C 21.2 9.6 21.2 14.4 18.2 17.6");
        put("share", "O 6 12 2.5 O 17.6 5.6 2.5 O 17.6 18.4 2.5 M 8.3 10.8 L 15.4 6.8 M 8.3 13.2 L 15.4 17.2");
        put("refresh", "M 19.8 10 C 18.9 6.4 15.8 3.9 12 3.9 C 7.5 3.9 3.9 7.5 3.9 12 C 3.9 16.5 7.5 20.1 12 20.1 C 15.4 20.1 18.3 18 19.5 15 M 20 4.8 L 20 10 L 14.8 10");
        put("panel", "R 3.4 4.4 17.2 15.2 3.4 M 14.6 4.6 L 14.6 19.4");
        put("bars", "M 5 19.4 L 5 13.6 M 9.7 19.4 L 9.7 9.4 M 14.4 19.4 L 14.4 11.8 M 19.1 19.4 L 19.1 4.8");
        put("pulse", "M 2.6 12 L 7 12 L 9.4 5.6 L 14 18.4 L 16.6 12 L 21.4 12");
        put("wifi", "M 2.8 9.2 C 8 4.2 16 4.2 21.2 9.2 M 6 12.8 C 9.4 9.6 14.6 9.6 18 12.8 M 9.2 16.2 C 10.8 14.7 13.2 14.7 14.8 16.2 D 12 19.2 1.2");
        put("chip", "R 6.4 6.4 11.2 11.2 2.4 M 9.6 3 L 9.6 6 M 14.4 3 L 14.4 6 M 9.6 18 L 9.6 21 M 14.4 18 L 14.4 21 M 3 9.6 L 6 9.6 M 3 14.4 L 6 14.4 M 18 9.6 L 21 9.6 M 18 14.4 L 21 14.4");
        put("battery", "R 2.8 7.4 16 9.2 2.4 M 21.2 10.6 L 21.2 13.4 M 6.2 10.4 L 6.2 13.6 M 9.4 10.4 L 9.4 13.6");
        put("cloud", "M 7 18.6 C 4.4 18.6 2.8 16.8 2.8 14.6 C 2.8 12.4 4.4 10.8 6.6 10.6 C 7.2 7.6 9.4 5.6 12.3 5.6 C 15.4 5.6 17.8 7.8 18 10.8 C 20 11 21.3 12.6 21.3 14.6 C 21.3 16.9 19.6 18.6 17.4 18.6 Z");
        put("timer", "O 12 13.2 7.6 M 12 9 L 12 13.4 L 14.8 15 M 9.4 2.8 L 14.6 2.8");
        put("bolt", "M 13.4 2.8 L 5 13.6 L 11.2 13.6 L 10.2 21.2 L 19 10 L 12.6 10 Z");
        put("trash", "M 4.4 6.8 L 19.6 6.8 M 9.4 6.6 L 9.4 4 L 14.6 4 L 14.6 6.6 M 6.4 7 L 7.4 20.2 L 16.6 20.2 L 17.6 7 M 10.2 10.6 L 10.5 16.6 M 13.8 10.6 L 13.5 16.6");
        put("bell", "M 6 16.8 L 6 10.8 C 6 7.2 8.6 4.6 12 4.6 C 15.4 4.6 18 7.2 18 10.8 L 18 16.8 L 20 18 L 4 18 Z M 10 20.8 C 11 21.6 13 21.6 14 20.8 M 12 2.6 L 12 4.4");
        put("note", "M 6 3.4 L 15 3.4 L 19.4 7.8 L 19.4 18.2 C 19.4 19.8 18.6 20.6 17 20.6 L 6.8 20.6 C 5.2 20.6 4.4 19.8 4.4 18.2 L 4.4 5 C 4.4 4 5 3.4 6 3.4 Z M 14.6 3.6 L 14.6 8.2 L 19.2 8.2 M 8 12.4 L 15.8 12.4 M 8 16.2 L 13.4 16.2");
        put("cart", "M 2.8 4 L 5.4 4 L 7.8 15.4 L 18.4 15.4 L 20.8 7.4 L 6.2 7.4 O 9 19 1.5 O 17 19 1.5");
        put("coin", "O 12 12 8.7 M 10.2 7 L 10.2 17 C 14.2 17 15.8 14.8 15.8 12.4 M 8 11.6 L 13.4 9 M 8 14.2 L 13.4 11.6");
        put("moon", "M 19.8 14.6 C 18.6 15.1 17.4 15.4 16.2 15.3 C 11.6 15 8.4 11.2 8.8 6.8 C 8.9 5.6 9.2 4.6 9.8 3.6 C 6 4.6 3.4 8 3.4 12 C 3.4 16.8 7.2 20.6 12 20.6 C 15.6 20.6 18.6 18.2 19.8 14.6 Z");
        put("news", "R 3.2 4.6 17.6 14.8 2.6 M 6.6 8.4 L 11.6 8.4 L 11.6 12.4 L 6.6 12.4 Z M 14.4 8.6 L 17.6 8.6 M 14.4 12 L 17.6 12 M 6.6 15.8 L 17.6 15.8");
        put("wave", "M 3.4 10.4 L 3.4 13.6 M 7.7 7.4 L 7.7 16.6 M 12 3.8 L 12 20.2 M 16.3 7.4 L 16.3 16.6 M 20.6 10.4 L 20.6 13.6");
        put("scan", "M 3.6 8 L 3.6 5.8 C 3.6 4.4 4.4 3.6 5.8 3.6 L 8 3.6 M 16 3.6 L 18.2 3.6 C 19.6 3.6 20.4 4.4 20.4 5.8 L 20.4 8 M 20.4 16 L 20.4 18.2 C 20.4 19.6 19.6 20.4 18.2 20.4 L 16 20.4 M 8 20.4 L 5.8 20.4 C 4.4 20.4 3.6 19.6 3.6 18.2 L 3.6 16 M 7 12 L 17 12");
        put("translate", "M 3 6.2 L 13 6.2 M 8 3.6 L 8 6.2 M 10.8 6.2 C 10 10 7.2 13 3.6 14.6 M 5.2 6.4 C 6 9.6 8.4 12.4 11.6 13.8 M 11.6 20.4 L 16.2 10.4 L 20.8 20.4 M 13.2 17 L 19.2 17");
        put("atom", "D 12 12 1.6 M 3.2 12 C 3.2 5.6 20.8 5.6 20.8 12 C 20.8 18.4 3.2 18.4 3.2 12 Z M 12 3.2 C 18.4 3.2 18.4 20.8 12 20.8 C 5.6 20.8 5.6 3.2 12 3.2 Z");
        put("pin", "M 12 21 C 8.4 17 5.4 13.6 5.4 9.8 C 5.4 6 8.3 3.2 12 3.2 C 15.7 3.2 18.6 6 18.6 9.8 C 18.6 13.6 15.6 17 12 21 Z O 12 9.8 2.5");
        put("phone", "M 6 3.6 L 9.2 3.6 L 10.8 8 L 8.4 9.8 C 9.5 12.3 11.7 14.5 14.2 15.6 L 16 13.2 L 20.4 14.8 L 20.4 18 C 20.4 19.5 19.3 20.5 17.8 20.4 C 10.2 19.8 4.2 13.8 3.6 6.2 C 3.5 4.7 4.5 3.6 6 3.6 Z");
        put("wallpaper", "R 6 2.8 12 18.4 3 M 6.4 14.6 C 9 12.2 11.4 17 17.6 12.6 D 14.4 7.6 1.3");
        put("sun", "O 12 12 3.9 M 12 2.8 L 12 5 M 12 19 L 12 21.2 M 2.8 12 L 5 12 M 19 12 L 21.2 12 M 5.5 5.5 L 7 7 M 17 17 L 18.5 18.5 M 18.5 5.5 L 17 7 M 7 17 L 5.5 18.5");
        put("edit", "M 4 20 L 4.8 15.8 L 16.2 4.4 C 17 3.6 18.2 3.6 19 4.4 L 19.6 5 C 20.4 5.8 20.4 7 19.6 7.8 L 8.2 19.2 Z M 14.2 6.4 L 17.6 9.8");
        put("home", "M 3.6 11.2 L 12 4 L 20.4 11.2 M 5.8 9.6 L 5.8 20 L 18.2 20 L 18.2 9.6 M 10 20 L 10 14.4 L 14 14.4 L 14 20");
        put("spark", "M 11 4 C 11.6 9 13.4 10.8 18.4 11.4 C 13.4 12 11.6 13.8 11 18.8 C 10.4 13.8 8.6 12 3.6 11.4 C 8.6 10.8 10.4 9 11 4 Z M 18.6 3 L 18.6 6.6 M 16.8 4.8 L 20.4 4.8 M 19 17 L 19 20.4 M 17.3 18.7 L 20.7 18.7");
        put("download", "M 12 4 L 12 15.4 M 7 10.8 L 12 15.8 L 17 10.8 M 4.4 20 L 19.6 20");
        put("key", "O 8 15.6 4.2 M 11 12.6 L 19.8 3.8 M 16.2 7.4 L 19 10.2");
        put("info", "O 12 12 8.7 M 12 11 L 12 16.4 D 12 7.8 1.1");
        put("data", "M 4 6.4 C 4 3 20 3 20 6.4 C 20 9.8 4 9.8 4 6.4 Z M 4 6.4 L 4 17.6 C 4 21 20 21 20 17.6 L 20 6.4 M 4 12 C 4 15.4 20 15.4 20 12");
    }

    private static void put(String name, String data) { DATA.put(name, data); }

    NexusIcon(String name, int color, int size) {
        this.name = name;
        this.color = color;
        this.size = size;
        p.setStrokeCap(Paint.Cap.ROUND);
        p.setStrokeJoin(Paint.Join.ROUND);
    }

    void tint(int color) { this.color = color; invalidateSelf(); }

    /** {çizgiler, dolu noktalar} */
    private static Path[] path(String name) {
        Path[] out = READY.get(name);
        if (out != null) return out;
        out = new Path[]{new Path(), new Path()};
        String[] s = DATA.get(name).split(" ");
        int i = 0;
        while (i < s.length) {
            char op = s[i++].charAt(0);
            int n = op == 'C' ? 6 : op == 'R' ? 5 : op == 'O' || op == 'D' ? 3 : op == 'Z' ? 0 : 2;
            float[] v = new float[n];
            for (int k = 0; k < n; k++) v[k] = Float.parseFloat(s[i++]);
            if (op == 'M') out[0].moveTo(v[0], v[1]);
            else if (op == 'L') out[0].lineTo(v[0], v[1]);
            else if (op == 'C') out[0].cubicTo(v[0], v[1], v[2], v[3], v[4], v[5]);
            else if (op == 'Z') out[0].close();
            else if (op == 'O') out[0].addCircle(v[0], v[1], v[2], Path.Direction.CW);
            else if (op == 'R') out[0].addRoundRect(v[0], v[1], v[0] + v[2], v[1] + v[3], v[4], v[4], Path.Direction.CW);
            else out[1].addCircle(v[0], v[1], v[2], Path.Direction.CW);
        }
        READY.put(name, out);
        return out;
    }

    /** Simgenin 24 birimlik çizgi yolu. */
    static Path shape(String name) { return path(name)[0]; }

    @Override public void draw(Canvas c) {
        Rect b = getBounds();
        float k = Math.min(b.width(), b.height()) / 24f;
        Path[] shape = path(name);
        c.save();
        c.translate(b.exactCenterX() - 12 * k, b.exactCenterY() - 12 * k);
        c.scale(k, k);
        p.setColor(color);
        p.setStyle(Paint.Style.STROKE);
        p.setStrokeWidth(1.7f);
        c.drawPath(shape[0], p);
        p.setStyle(Paint.Style.FILL);
        c.drawPath(shape[1], p);
        c.restore();
    }

    /** Sonsuzluk işareti: markanın simgesi. Birim: yarı genişlik 1, yarı yükseklik yaklaşık 0,5. */
    static Path infinity() {
        Path p = new Path();
        p.moveTo(0, 0);
        p.cubicTo(.22f, -.3f, .42f, -.48f, .62f, -.48f);
        p.cubicTo(.84f, -.48f, 1, -.27f, 1, 0);
        p.cubicTo(1, .27f, .84f, .48f, .62f, .48f);
        p.cubicTo(.42f, .48f, .22f, .3f, 0, 0);
        p.cubicTo(-.22f, -.3f, -.42f, -.48f, -.62f, -.48f);
        p.cubicTo(-.84f, -.48f, -1, -.27f, -1, 0);
        p.cubicTo(-1, .27f, -.84f, .48f, -.62f, .48f);
        p.cubicTo(-.42f, .48f, -.22f, .3f, 0, 0);
        p.close();
        return p;
    }

    @Override public int getIntrinsicWidth() { return Nexus.dp(size); }
    @Override public int getIntrinsicHeight() { return Nexus.dp(size); }
    @Override public void setAlpha(int a) { }
    @Override public void setColorFilter(ColorFilter f) { p.setColorFilter(f); }
    @Override public int getOpacity() { return PixelFormat.TRANSLUCENT; }
}
