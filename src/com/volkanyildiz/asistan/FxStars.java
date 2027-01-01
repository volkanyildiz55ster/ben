package com.volkanyildiz.asistan;

import android.graphics.*;

/** 3 katmanlı yıldız alanı: her katman farklı hızda kayar ve telefon eğimiyle farklı miktarda oynar. */
final class FxStars {
    private static final int MAX = 130;
    private final float[][] base = new float[3][MAX * 2], points = new float[3][MAX * 2];
    private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);

    FxStars() {
        for (int l = 0; l < 3; l++)
            for (int i = 0; i < MAX; i++) {
                base[l][i * 2] = FxDraw.frac((i + 1) * .7548777f + l * .37f);
                base[l][i * 2 + 1] = FxDraw.frac((i + 1) * .5698403f + l * .61f);
            }
        paint.setStrokeCap(FxSkin.skin == FxSkin.RETRO ? Paint.Cap.SQUARE : Paint.Cap.ROUND);
    }

    void draw(Canvas c, float w, float h, float t, float tiltX, float tiltY, float density) {
        int count = FxSkin.skin == FxSkin.SPACE || FxSkin.skin == FxSkin.RETRO ? FxLevel.stars() : FxLevel.stars() / 3;
        if (FxSkin.skin == FxSkin.SPACE) count = count * 2 / 3;
        for (int l = 0; l < 3; l++) {
            float speed = .004f * (l + 1) * (l + 1), shift = 9 * density * (l + 1);
            for (int i = 0; i < count; i++) {
                points[l][i * 2] = base[l][i * 2] * (w + shift * 2) - shift - tiltX * shift;
                points[l][i * 2 + 1] = FxDraw.frac(base[l][i * 2 + 1] + t * speed) * h + tiltY * shift;
            }
            paint.setStrokeWidth((.8f + l * .5f) * density);
            paint.setColor(l == 0 ? 0x4DFFFFFF : l == 1 ? 0x66BFD4FF : 0x8CFFFFFF);
            c.drawPoints(points[l], 0, count * 2, paint);
        }
    }
}
