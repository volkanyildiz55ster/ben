package com.volkanyildiz.asistan;

import android.content.res.Resources;
import android.graphics.*;

/** "Robot" temasının sahnesi: ışıklı kaide üstünde zırhlı robot, arkasında dönen dünya, solda küçük hologram küre. */
final class ArmorScene {
    /** Robotun ve yazının yeri; StageLayout belirler (piksel). */
    final RectF room = new RectF(), orb = new RectF();
    private final Resources res;
    private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG | Paint.FILTER_BITMAP_FLAG);
    private final RectF box = new RectF();
    private final Path path = new Path();
    private final WorldMap world = new WorldMap();
    private final float d;
    private Bitmap robot;

    ArmorScene(Resources res) {
        this.res = res;
        d = res.getDisplayMetrics().density;
    }

    private void load(float height) {
        BitmapFactory.Options o = new BitmapFactory.Options();
        o.inScaled = false;
        o.inSampleSize = height < 480 ? 2 : 1; // kaynak 1400 piksel yüksekliğinde
        robot = BitmapFactory.decodeResource(res, R.drawable.robot, o);
        if (robot != null) robot.setHasMipMap(true);
    }

    void draw(Canvas c, Paint add, FxRings rings, float turn) {
        if (room.width() <= 0 || room.height() < 40 * d) return;
        float t = FxState.t, loud = FxState.loud, energy = FxState.energy;
        int tone = FxState.state == FxState.IDLE ? FxDraw.BLUE : FxState.color();
        boolean label = room.height() > 190 * d;
        float plinth = label ? 34 * d : 6 * d, cx = room.centerX(), base = room.bottom - plinth - 10 * d;
        float h = base - room.top + 4 * d, w = h * .505f;
        if (w > room.width() * 1.04f) { w = room.width() * 1.04f; h = w / .505f; }
        float top = base + 4 * d - h, r = Math.min(h * .36f, room.width() * .62f), gy = top + h * .47f;

        // Arkadaki dünya ve ışık
        FxDraw.light(c, add, 1, cx, gy, r * 1.9f, r * 1.9f, 95 + 70 * energy);
        world.globe(c, add, box, cx, gy, r, t * .12f + turn, .42f + .2f * energy, FxDraw.mix(FxDraw.BLUE, tone, .35f));
        rings.draw(c, add, cx, gy, r * .8f, d);

        // Kaide: iç içe ışık halkaları
        float pr = Math.min(room.width() * .5f, w * .62f);
        FxDraw.light(c, add, 1, cx, base, pr * 1.25f, pr * .36f, 190 + 60 * energy);
        add.setStyle(Paint.Style.STROKE);
        for (int i = 0; i < 4; i++) {
            float q = pr * (.5f + i * .17f), flat = .2f;
            add.setStrokeWidth((i == 2 ? 2.2f : 1) * d);
            add.setColor(FxDraw.argb(230 - i * 40, i % 2 == 0 ? FxDraw.TEAL : tone));
            box.set(cx - q, base - q * flat, cx + q, base + q * flat);
            if (i % 2 == 0) c.drawOval(box, add);
            else for (int k = 0; k < 6; k++) c.drawArc(box, k * 60 + t * (i == 1 ? 26 : -18), 38, false, add);
        }

        if (robot == null) load(h);
        float sway = Access.still ? 0 : FxDraw.sin(t * .9f) * d * .8f, lean = Math.max(-1, Math.min(1, FxState.tiltX)) * 3 * d;
        float left = cx - w / 2 + lean;
        if (robot != null) {
            box.set(left, top + sway, left + w, top + h + sway * .2f);
            paint.setAlpha(255);
            c.drawBitmap(robot, null, box, paint);
            // Gözler ve göğüsteki yıldız durumla ve sesle parlar
            float eye = w * (.07f + .05f * loud), pulse = 110 + 60 * FxDraw.sin(t * 2.4f) + 85 * loud;
            int glow = FxState.state == FxState.SPEAKING ? 3 : 0;
            FxDraw.light(c, add, glow, left + w * .438f, top + sway + h * .077f, eye * 1.4f, eye * .7f, pulse);
            FxDraw.light(c, add, glow, left + w * .528f, top + sway + h * .0765f, eye * 1.4f, eye * .7f, pulse);
            float heart = w * (.13f + .05f * energy + .08f * loud);
            FxDraw.light(c, add, glow, left + w * .444f, top + sway + h * .218f, heart, heart, 120 + 60 * FxDraw.sin(t * 1.9f) + 75 * loud);
        }
        // Yükselen ışık zerreleri
        int n = FxLevel.level == 0 ? 6 : FxLevel.level == 1 ? 16 : 28;
        for (int i = 0; i < n && !Access.still; i++) {
            float k = FxDraw.frac(FxState.phase * (.08f + i % 5 * .018f) + i * .618034f), s = (1.2f + i % 3) * d;
            FxDraw.light(c, add, i % 2, cx + (FxDraw.frac(i * .7548f) - .5f) * pr * 2, base - k * h * .9f, s, s, 230 * (1 - k));
        }

        if (label) sign(c, add, cx, room.bottom - plinth, Math.min(room.width() * .96f, 190 * d), plinth - 2 * d, tone);
        if (orb.height() > 60 * d) hologram(c, add, t, turn);
    }

    /** Kaidenin önündeki tabela. */
    private void sign(Canvas c, Paint add, float cx, float y, float w, float h, int tone) {
        float l = cx - w / 2, r = cx + w / 2, cut = h * .38f;
        path.rewind();
        path.moveTo(l + cut, y);
        path.lineTo(r - cut, y);
        path.lineTo(r, y + h * .5f);
        path.lineTo(r - cut, y + h);
        path.lineTo(l + cut, y + h);
        path.lineTo(l, y + h * .5f);
        path.close();
        paint.setStyle(Paint.Style.FILL);
        paint.setColor(0xE0031026);
        c.drawPath(path, paint);
        add.setStyle(Paint.Style.STROKE);
        add.setStrokeWidth(1.4f * d);
        add.setColor(FxDraw.argb(230, tone));
        c.drawPath(path, add);
        paint.setTextAlign(Paint.Align.CENTER);
        paint.setTypeface(FxDraw.SANS_BOLD);
        paint.setColor(0xFF000000 | FxDraw.TEAL);
        paint.setTextSize(Math.min(h * .38f, w * .085f));
        c.drawText("SESLİ ASİSTAN", cx, y + h * .46f, paint);
        paint.setTypeface(Typeface.DEFAULT);
        paint.setColor(FxSkin.dim);
        paint.setTextSize(Math.min(h * .28f, w * .066f));
        c.drawText(FxState.state == FxState.LISTENING ? "Sizi dinliyorum" : "Dokun ve konuş", cx, y + h * .82f, paint);
    }

    private void hologram(Canvas c, Paint add, float t, float turn) {
        float r = Math.min(orb.width() * .4f, orb.height() * .38f), cx = orb.centerX(), cy = orb.top + r * 1.12f, foot = cy + r * 1.28f;
        FxDraw.light(c, add, 1, cx, cy, r * 1.5f, r * 1.5f, 120);
        world.globe(c, add, box, cx, cy, r, -t * .25f + turn, .95f, FxDraw.TEAL);
        FxDraw.light(c, add, 0, cx, foot, r * 1.1f, r * .3f, 210);
        add.setStyle(Paint.Style.STROKE);
        for (int i = 0; i < 3; i++) {
            float q = r * (.5f + i * .22f);
            add.setStrokeWidth((i == 1 ? 2 : 1) * d);
            add.setColor(FxDraw.argb(210 - i * 45, i == 1 ? FxDraw.BLUE : FxDraw.TEAL));
            box.set(cx - q, foot - q * .2f, cx + q, foot + q * .2f);
            c.drawOval(box, add);
        }
    }
}
