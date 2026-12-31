package com.volkanyildiz.asistan;

import android.content.Context;
import android.graphics.*;
import android.view.View;
import java.util.Random;

/** Tema arka planı. Boyut veya tema değişince küçük bir resme bir kez çizilir; büyütülünce yumuşak görünür. */
final class ArkBackground extends View {
    private final Paint p = new Paint(Paint.ANTI_ALIAS_FLAG | Paint.FILTER_BITMAP_FLAG);
    private final Rect all = new Rect();
    private Bitmap picture;
    private int theme = 2;

    ArkBackground(Context c) { super(c); }

    void theme(int t) {
        theme = ArkTheme.index(t);
        render();
    }

    @Override protected void onSizeChanged(int w, int h, int ow, int oh) {
        all.set(0, 0, w, h);
        render();
    }

    private void render() {
        if (all.isEmpty()) return;
        // şehir daha küçük çizilir: büyütülünce bulanık görünür
        int scale = theme == 3 ? 8 : 3;
        int w = Math.max(1, all.width() / scale), h = Math.max(1, all.height() / scale);
        ArkTheme t = ArkTheme.ALL[theme];
        Bitmap b = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888);
        Canvas c = new Canvas(b);
        Paint q = new Paint(Paint.ANTI_ALIAS_FLAG);
        q.setShader(new LinearGradient(0, 0, 0, h, t.top, t.bottom, Shader.TileMode.CLAMP));
        c.drawRect(0, 0, w, h, q);
        q.setShader(null);
        Random r = new Random(7);
        if (theme == 0) { // koyu metal: ince fırça izleri
            for (int y = 0; y < h; y += 2) {
                q.setColor(r.nextInt(18) << 24 | 0x00C8B0B0);
                c.drawRect(0, y, w, y + 1, q);
            }
            glow(c, q, w / 2f, h * .55f, w * .7f, 0x33FF2020);
        } else if (theme == 1) { // nebula ve yıldızlar
            glow(c, q, w * .2f, h * .3f, w * .8f, 0x557A3CFF);
            glow(c, q, w * .85f, h * .65f, w * .7f, 0x442E6BFF);
            glow(c, q, w * .6f, h * .1f, w * .5f, 0x33FF5AC8);
            for (int i = 0; i < 90; i++) {
                q.setColor((60 + r.nextInt(150)) << 24 | 0x00FFFFFF);
                c.drawCircle(r.nextInt(w), r.nextInt(h), r.nextFloat() * 1.1f, q);
            }
        } else if (theme == 2) { // pulsar halkaları
            glow(c, q, w / 2f, h * .55f, w * .8f, 0x3300E6C8);
            q.setStyle(Paint.Style.STROKE);
            for (int i = 1; i < 7; i++) {
                q.setColor((40 - i * 5) << 24 | 0x002CF5E0);
                c.drawCircle(w / 2f, h * .55f, w * .14f * i, q);
            }
        } else { // gece şehri
            float x = 0;
            while (x < w) {
                float bw = w * (.08f + r.nextFloat() * .12f), bh = h * (.12f + r.nextFloat() * .3f);
                q.setColor(0xFF0B0810);
                c.drawRect(x, h - bh, x + bw, h, q);
                for (float wy = h - bh + 3; wy < h - 2; wy += 5)
                    for (float wx = x + 2; wx < x + bw - 2; wx += 4)
                        if (r.nextInt(4) == 0) {
                            q.setColor(r.nextBoolean() ? 0xAAFFA632 : 0x88FFD58A);
                            c.drawRect(wx, wy, wx + 2, wy + 2, q);
                        }
                x += bw + 1;
            }
            for (int i = 0; i < 26; i++) glow(c, q, r.nextInt(w), h * (.45f + r.nextFloat() * .5f), w * (.03f + r.nextFloat() * .07f), 0x55FF9A28);
        }
        picture = b;
        invalidate();
    }

    private static void glow(Canvas c, Paint q, float x, float y, float radius, int color) {
        q.setStyle(Paint.Style.FILL);
        q.setColor(0xFF000000);
        q.setShader(new RadialGradient(x, y, Math.max(1, radius), color, color & 0x00FFFFFF, Shader.TileMode.CLAMP));
        c.drawCircle(x, y, Math.max(1, radius), q);
        q.setShader(null);
    }

    @Override protected void onDraw(Canvas c) {
        if (picture != null) c.drawBitmap(picture, null, all, p);
    }
}
