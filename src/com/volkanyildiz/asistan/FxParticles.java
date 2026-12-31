package com.volkanyildiz.asistan;

import android.graphics.*;

/** Kristalin içinde dolaşan ışık parçacıkları ve çevresinde dönen kristal kırıkları. */
final class FxParticles {
    private final Path path = new Path();

    void inner(Canvas c, Paint add, float cx, float cy, float r, float density) {
        for (int i = 0; i < FxLevel.particles(); i++) {
            float a = FxState.phase * (.5f + (i % 7) * .11f) + i * 2.39996f;
            float level = FxDraw.sin(FxState.phase * (.23f + (i % 5) * .06f) + i * 1.7f);
            float ring = r * .46f * (1 - level * level * .7f) * (.35f + .65f * FxDraw.frac(i * .618034f));
            float z = FxDraw.sin(a), s = (2.2f + (i % 3) + z) * density * (1 + .4f * FxState.energy) * 1.5f;
            FxDraw.light(c, add, i % 5, cx + FxDraw.cos(a) * ring, cy + level * r * .66f, s, s, 160 + 90 * z);
        }
    }

    /** front: kristalin önünde kalanlar. */
    void orbit(Canvas c, Paint add, float cx, float cy, float r, float density, boolean front) {
        int n = FxLevel.shards();
        for (int i = 0; i < n; i++) {
            float a = FxState.phase * .22f + i * 6.2832f / n, z = FxDraw.sin(a);
            if (z > 0 != front) continue;
            float x = cx + FxDraw.cos(a) * r * 1.34f;
            float y = cy + z * r * .3f + FxDraw.sin(FxState.t * .9f + i * 2) * r * .22f + FxDraw.cos(a) * r * .16f;
            float tall = r * (.07f + (i % 3) * .022f) * (1 + z * .25f), wide = tall * .38f;
            path.rewind();
            path.moveTo(x, y - tall);
            path.lineTo(x + wide, y);
            path.lineTo(x, y + tall);
            path.lineTo(x - wide, y);
            path.close();
            int color = FxDraw.holo(i / (float) n + FxState.t * .04f);
            add.setStyle(Paint.Style.FILL);
            add.setColor(FxDraw.argb(front ? 110 : 55, color));
            c.drawPath(path, add);
            add.setStyle(Paint.Style.STROKE);
            add.setStrokeWidth(density);
            add.setColor(FxDraw.argb(front ? 230 : 110, color));
            c.drawPath(path, add);
        }
    }
}
