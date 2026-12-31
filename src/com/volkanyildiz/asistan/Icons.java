package com.volkanyildiz.asistan;

import android.graphics.Canvas;
import android.graphics.LinearGradient;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.RadialGradient;
import android.graphics.RectF;
import android.graphics.Shader;

/** Kategori simgeleri: gölgeli, parlak ve hareketli nesneler. r: yarı boyut, t: saniye. */
final class Icons {
    private final Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Path path = new Path();
    private final RectF box = new RectF();
    private Canvas c;

    private static final int[] TINT = {0xFF3DA9FF, 0xFFFF5A52, 0xFF35D07F, 0xFF8E6BFF, 0xFFFF9F2E,
            0xFF23C7D9, 0xFFFF5FA8, 0xFFFFC53D, 0xFF8FA3BF, 0xFF5C7CFA,
            0xFFF2B632, 0xFF2FBF8F, 0xFFE8556D, 0xFF7BC043, 0xFF4FB6FF, 0xFFFF6B4A, 0xFFB08CFF, 0xFF22B8CF, 0xFF7C5CFF};

    static int tint(int kind) { return TINT[kind]; }

    void draw(Canvas canvas, int kind, float x, float y, float r, float t) {
        c = canvas;
        p.setStrokeCap(Paint.Cap.ROUND);
        p.setStyle(Paint.Style.FILL);
        float wave = (float) Math.sin(t * 2.2f + kind);
        // Zemindeki yumuşak gölge: nesne yükseldikçe küçülür
        glow(x, y + r * 1.25f, r * (1.05f - .12f * wave), r * .26f, 0x99000000);
        // Simgenin rengiyle hale
        glow(x, y, r * 1.55f, r * 1.55f, (TINT[kind] & 0x00FFFFFF) | 0x50000000);
        float cy = y - r * .09f * wave;
        switch (kind) {
            case TileView.WEATHER: weather(x, cy, r, t); break;
            case TileView.LOCATION: pin(x, y, r, t); break;
            case TileView.SHARE: share(x, cy, r, t); break;
            case TileView.SIM: atom(x, cy, r, t); break;
            case TileView.IMAGE: photo(x, cy, r, t); break;
            case TileView.VOICE: microphone(x, cy, r, t); break;
            case TileView.THEME: palette(x, cy, r, t); break;
            case TileView.NOTES: notes(x, cy, r, t); break;
            case TileView.CAMERA: camera(x, cy, r, t); break;
            case TileView.MONEY: coin(x, cy, r, t); break;
            case TileView.PRAYER: mosque(x, cy, r, t); break;
            case TileView.NEWS: newspaper(x, cy, r, t); break;
            case TileView.SHOP: basket(x, cy, r, t); break;
            case TileView.TALK: bubbles(x, cy, r, t); break;
            case TileView.RECORD: recorder(x, cy, r, t); break;
            case TileView.SCAN: document(x, cy, r, t); break;
            case TileView.WALL: phone(x, cy, r, t); break;
            case TileView.MODELS: people(x, cy, r, t); break;
            default: gear(x, y, r, t);
        }
    }

    private void weather(float x, float y, float r, float t) {
        float sx = x + r * .35f, sy = y - r * .35f;
        p.setStrokeWidth(r * .11f);
        p.setColor(0xFFFFC23C);
        for (int i = 0; i < 10; i++) {
            double a = i * Math.PI / 5 + t * .6f;
            c.drawLine(sx + (float) Math.cos(a) * r * .7f, sy + (float) Math.sin(a) * r * .7f,
                    sx + (float) Math.cos(a) * r * .95f, sy + (float) Math.sin(a) * r * .95f, p);
        }
        ball(sx, sy, r * .56f, 0xFFFFF4A8, 0xFFFFB020, 0xFFE8720C);
        float dx = (float) Math.sin(t * 1.1f) * r * .12f;
        p.setShader(new LinearGradient(x, y - r * .3f, x, y + r * .95f,
                new int[]{0xFFFFFFFF, 0xFFD7E6FA, 0xFF7E9CC8}, null, Shader.TileMode.CLAMP));
        path.reset();
        path.moveTo(x - r * .75f + dx, y + r * .85f);
        path.cubicTo(x - r * 1.35f + dx, y + r * .85f, x - r * 1.3f + dx, y + r * .05f, x - r * .65f + dx, y + r * .15f);
        path.cubicTo(x - r * .55f + dx, y - r * .5f, x + r * .35f + dx, y - r * .5f, x + r * .45f + dx, y + r * .1f);
        path.cubicTo(x + r * 1.15f + dx, y, x + r * 1.15f + dx, y + r * .85f, x + r * .55f + dx, y + r * .85f);
        path.close();
        c.drawPath(path, p);
        p.setShader(null);
    }

    private void pin(float x, float y, float r, float t) {
        float jump = Math.abs((float) Math.sin(t * 2.6f)) * r * .28f;
        float yy = y - jump;
        for (int i = 0; i < 2; i++) {
            float k = (t * .7f + i * .5f) % 1;
            p.setStyle(Paint.Style.STROKE);
            p.setStrokeWidth(r * .07f);
            p.setColor(((int) (200 * (1 - k)) << 24) | 0xFF6B5E);
            box.set(x - r * 1.1f * k, y + r * 1.12f - r * .3f * k, x + r * 1.1f * k, y + r * 1.12f + r * .3f * k);
            c.drawOval(box, p);
        }
        p.setStyle(Paint.Style.FILL);
        path.reset();
        path.moveTo(x, yy + r * 1.1f);
        path.cubicTo(x - r * .3f, yy + r * .45f, x - r * .9f, yy + r * .1f, x - r * .9f, yy - r * .35f);
        path.cubicTo(x - r * .9f, yy - r * 1.55f, x + r * .9f, yy - r * 1.55f, x + r * .9f, yy - r * .35f);
        path.cubicTo(x + r * .9f, yy + r * .1f, x + r * .3f, yy + r * .45f, x, yy + r * 1.1f);
        path.close();
        p.setShader(new RadialGradient(x - r * .35f, yy - r * .7f, r * 1.9f,
                new int[]{0xFFFF9A8A, 0xFFE8342C, 0xFF7E0F14}, null, Shader.TileMode.CLAMP));
        c.drawPath(path, p);
        p.setShader(null);
        ball(x, yy - r * .35f, r * .36f, 0xFFFFFFFF, 0xFFE8EEF6, 0xFFA9B6C9);
        shine(x - r * .45f, yy - r * .8f, r * .22f);
    }

    private void share(float x, float y, float r, float t) {
        float ax = x - r * .75f, ay = y, bx = x + r * .7f, by = y - r * .72f, dy = y + r * .72f;
        p.setStrokeWidth(r * .2f);
        p.setColor(0xFF6E7F93);
        c.drawLine(ax, ay, bx, by, p);
        c.drawLine(ax, ay, bx, dy, p);
        p.setStrokeWidth(r * .07f);
        p.setColor(0xFFE4EDF7);
        c.drawLine(ax, ay - r * .04f, bx, by - r * .04f, p);
        c.drawLine(ax, ay - r * .04f, bx, dy - r * .04f, p);
        float k = (t * .9f) % 1;
        for (int i = 0; i < 2; i++) {
            float ey = i == 0 ? by : dy;
            glow(ax + (bx - ax) * k, ay + (ey - ay) * k, r * .3f, r * .3f, 0xFFB9FFD8);
        }
        ball(ax, ay, r * .42f, 0xFFC9FFE0, 0xFF2EC774, 0xFF0B6B3A);
        ball(bx, by, r * .36f, 0xFFC9FFE0, 0xFF2EC774, 0xFF0B6B3A);
        ball(bx, dy, r * .36f, 0xFFC9FFE0, 0xFF2EC774, 0xFF0B6B3A);
    }

    private void atom(float x, float y, float r, float t) {
        for (int i = 0; i < 3; i++) {
            c.save();
            c.rotate(i * 60 + t * 12, x, y);
            p.setStyle(Paint.Style.STROKE);
            p.setStrokeWidth(r * .08f);
            p.setColor(0xFFB7A2FF);
            box.set(x - r * 1.2f, y - r * .42f, x + r * 1.2f, y + r * .42f);
            c.drawOval(box, p);
            p.setStyle(Paint.Style.FILL);
            double a = t * (2.2f + i * .5f) + i * 2;
            ball(x + (float) Math.cos(a) * r * 1.2f, y + (float) Math.sin(a) * r * .42f, r * .17f, 0xFFFFFFFF, 0xFF7FE9FF, 0xFF1C86B5);
            c.restore();
        }
        ball(x, y, r * (.4f + .03f * (float) Math.sin(t * 5)), 0xFFEFE6FF, 0xFF8E5CFF, 0xFF3A1696);
    }

    private void photo(float x, float y, float r, float t) {
        c.save();
        c.rotate((float) Math.sin(t * 1.3f) * 5, x, y);
        p.setShader(new LinearGradient(x, y - r, x, y + r, 0xFFFFFFFF, 0xFFB9C3D1, Shader.TileMode.CLAMP));
        box.set(x - r * 1.18f, y - r * .98f, x + r * 1.18f, y + r * .98f);
        c.drawRoundRect(box, r * .18f, r * .18f, p);
        p.setShader(new LinearGradient(x, y - r * .8f, x, y + r * .8f, 0xFF2F8BFF, 0xFFFFC27A, Shader.TileMode.CLAMP));
        box.set(x - r, y - r * .8f, x + r, y + r * .8f);
        c.drawRect(box, p);
        p.setShader(null);
        ball(x + r * .45f, y - r * .35f + r * .06f * (float) Math.sin(t), r * .22f, 0xFFFFFFE0, 0xFFFFD23C, 0xFFFF9A1F);
        mountain(x - r, x - r * .3f, x + r * .45f, y + r * .8f, y - r * .25f, 0xFF4C8C6B, 0xFF173F33);
        mountain(x - r * .25f, x + r * .45f, x + r, y + r * .8f, y + r * .05f, 0xFF2F6B52, 0xFF0D2A22);
        c.restore();
    }

    private void mountain(float left, float peak, float right, float base, float top, int light, int dark) {
        path.reset();
        path.moveTo(left, base);
        path.lineTo(peak, top);
        path.lineTo(right, base);
        path.close();
        p.setShader(new LinearGradient(left, top, right, base, light, dark, Shader.TileMode.CLAMP));
        c.drawPath(path, p);
        p.setShader(null);
    }

    private void microphone(float x, float y, float r, float t) {
        p.setStyle(Paint.Style.STROKE);
        p.setStrokeWidth(r * .1f);
        for (int i = 0; i < 2; i++) {
            float k = (t * 1.1f + i * .5f) % 1, s = r * (.75f + .65f * k);
            p.setColor(((int) (230 * (1 - k)) << 24) | 0x5FE7F5);
            box.set(x - s, y - r * .35f - s, x + s, y - r * .35f + s);
            c.drawArc(box, -35, 70, false, p);
            c.drawArc(box, 145, 70, false, p);
        }
        p.setColor(0xFF9DADC0);
        box.set(x - r * .7f, y - r * .75f, x + r * .7f, y + r * .65f);
        c.drawArc(box, 0, 180, false, p);
        c.drawLine(x, y + r * .65f, x, y + r * 1.05f, p);
        c.drawLine(x - r * .45f, y + r * 1.05f, x + r * .45f, y + r * 1.05f, p);
        p.setStyle(Paint.Style.FILL);
        metal(x - r * .45f, x + r * .45f, y);
        box.set(x - r * .45f, y - r * 1.15f, x + r * .45f, y + r * .35f);
        c.drawRoundRect(box, r * .45f, r * .45f, p);
        p.setShader(null);
        p.setStrokeWidth(r * .045f);
        p.setColor(0x99243446);
        for (int i = 0; i < 5; i++) {
            float yy = y - r * .85f + i * r * .2f;
            c.drawLine(x - r * .41f, yy, x + r * .41f, yy, p);
        }
        p.setColor(0xFF23C7D9);
        box.set(x - r * .45f, y + r * .02f, x + r * .45f, y + r * .16f);
        c.drawRect(box, p);
        shine(x - r * .2f, y - r * .85f, r * .13f);
    }

    private void palette(float x, float y, float r, float t) {
        c.save();
        c.rotate((float) Math.sin(t * 1.5f) * 9, x, y);
        p.setShader(new LinearGradient(x - r, y - r, x + r, y + r,
                new int[]{0xFFF2CB93, 0xFFC98D52, 0xFF7A4A22}, null, Shader.TileMode.CLAMP));
        path.reset();
        path.moveTo(x, y - r * 1.05f);
        path.cubicTo(x + r * 1.5f, y - r * 1.05f, x + r * 1.45f, y + r * .5f, x + r * .6f, y + r * .35f);
        path.cubicTo(x + r * .1f, y + r * .28f, x + r * .55f, y + r * 1.15f, x - r * .15f, y + r * 1.05f);
        path.cubicTo(x - r * 1.55f, y + r * .8f, x - r * 1.45f, y - r * 1.05f, x, y - r * 1.05f);
        path.close();
        c.drawPath(path, p);
        p.setShader(null);
        int[][] paints = {{0xFFFF9C9C, 0xFFE53950}, {0xFFFFF0A0, 0xFFF5B400}, {0xFFA8F0B4, 0xFF1FA855}, {0xFFA9D2FF, 0xFF2374E1}, {0xFFE3BBFF, 0xFF8B3FD9}};
        float[][] at = {{-.65f, -.2f}, {-.3f, -.62f}, {.25f, -.68f}, {.72f, -.3f}, {-.5f, .4f}};
        for (int i = 0; i < 5; i++)
            ball(x + at[i][0] * r, y + at[i][1] * r, r * (.2f + .035f * (float) Math.sin(t * 3 + i * 1.3f)),
                    0xFFFFFFFF, paints[i][0], paints[i][1]);
        c.restore();
    }

    private void notes(float x, float y, float r, float t) {
        p.setColor(0x66000000);
        box.set(x - r * .78f, y - r * .92f, x + r * 1.02f, y + r * 1.22f);
        c.drawRoundRect(box, r * .14f, r * .14f, p);
        p.setShader(new LinearGradient(x - r, y - r, x + r, y + r, 0xFFFFFFFF, 0xFFD5DCE8, Shader.TileMode.CLAMP));
        box.set(x - r * .9f, y - r * 1.05f, x + r * .9f, y + r * 1.1f);
        c.drawRoundRect(box, r * .14f, r * .14f, p);
        p.setShader(new LinearGradient(x, y - r * 1.05f, x, y - r * .55f, 0xFFFFE27A, 0xFFF2A900, Shader.TileMode.CLAMP));
        box.set(x - r * .9f, y - r * 1.05f, x + r * .9f, y - r * .6f);
        c.drawRect(box, p);
        p.setShader(null);
        // Satırlar sırayla yazılır
        float done = (t * .8f) % 4;
        p.setStrokeWidth(r * .1f);
        for (int i = 0; i < 3; i++) {
            float yy = y - r * .18f + i * r * .43f, part = Math.max(0, Math.min(1, done - i));
            p.setColor(0xFFC3CCDA);
            c.drawLine(x - r * .6f, yy, x + r * .6f, yy, p);
            p.setColor(0xFF3B5BA9);
            if (part > 0) c.drawLine(x - r * .6f, yy, x - r * .6f + r * 1.2f * part, yy, p);
        }
        int line = Math.min(2, (int) done);
        float px = x - r * .6f + r * 1.2f * Math.min(1, done - line), py = y - r * .18f + line * r * .43f;
        c.save();
        c.rotate(40, px, py);
        metal(px - r * .14f, px + r * .14f, py);
        box.set(px - r * .14f, py - r * 1.15f, px + r * .14f, py - r * .28f);
        c.drawRect(box, p);
        p.setShader(new LinearGradient(px - r * .14f, py, px + r * .14f, py, 0xFFFFD85C, 0xFFD98200, Shader.TileMode.CLAMP));
        box.set(px - r * .14f, py - r * .95f, px + r * .14f, py - r * .28f);
        c.drawRect(box, p);
        p.setShader(null);
        path.reset();
        path.moveTo(px - r * .14f, py - r * .28f);
        path.lineTo(px + r * .14f, py - r * .28f);
        path.lineTo(px, py);
        path.close();
        p.setColor(0xFF5A4632);
        c.drawPath(path, p);
        c.restore();
    }

    private void camera(float x, float y, float r, float t) {
        metal(x - r * .5f, x + r * .5f, y);
        box.set(x - r * .5f, y - r * 1.0f, x + r * .35f, y - r * .4f);
        c.drawRoundRect(box, r * .14f, r * .14f, p);
        p.setShader(new LinearGradient(x, y - r * .7f, x, y + r,
                new int[]{0xFF8794A8, 0xFF39455A, 0xFF121927}, null, Shader.TileMode.CLAMP));
        box.set(x - r * 1.25f, y - r * .68f, x + r * 1.25f, y + r);
        c.drawRoundRect(box, r * .26f, r * .26f, p);
        p.setShader(null);
        float ly = y + r * .16f;
        ball(x, ly, r * .74f, 0xFFFFFFFF, 0xFFAAB6C8, 0xFF3B4658);
        ball(x, ly, r * .56f, 0xFF232C3D, 0xFF0B101B, 0xFF000000);
        ball(x, ly, r * .4f, 0xFF9FD8FF, 0xFF2557C9, 0xFF06102E);
        double a = t * .9f;
        shine(x + (float) Math.cos(a) * r * .18f, ly + (float) Math.sin(a) * r * .18f, r * .13f);
        boolean flash = t % 3 < .16f;
        if (flash) glow(x + r * .82f, y - r * .38f, r * .75f, r * .75f, 0xFFFFFFFF);
        p.setColor(flash ? 0xFFFFFFFF : 0xFFFFD36B);
        c.drawCircle(x + r * .82f, y - r * .38f, r * .14f, p);
    }

    private void gear(float x, float y, float r, float t) {
        c.save();
        c.rotate(t * 40 % 360, x, y);
        path.reset();
        for (int i = 0; i < 32; i++) {
            double a = i * Math.PI * 2 / 32;
            float s = r * (i % 4 < 2 ? 1.18f : .88f);
            float px = x + (float) Math.cos(a) * s, py = y + (float) Math.sin(a) * s;
            if (i == 0) path.moveTo(px, py); else path.lineTo(px, py);
        }
        path.close();
        metal(x - r, x + r, y);
        c.drawPath(path, p);
        p.setShader(null);
        c.restore();
        ball(x, y, r * .62f, 0xFFF4F8FF, 0xFF9AA9BE, 0xFF4A566A);
        ball(x, y, r * .3f, 0xFF39465B, 0xFF151D2B, 0xFF05080F);
    }

    /** Sol üstten ışık alan küre. */
    private void card(float l, float t, float rr, float b, float round, int top, int bottom) {
        p.setStyle(Paint.Style.FILL);
        p.setShader(new LinearGradient(l, t, rr, b, top, bottom, Shader.TileMode.CLAMP));
        box.set(l, t, rr, b);
        c.drawRoundRect(box, round, round, p);
        p.setShader(null);
    }

    private void line(float x1, float y1, float x2, float y2, float width, int color) {
        p.setStrokeWidth(width);
        p.setColor(color);
        c.drawLine(x1, y1, x2, y2, p);
    }

    private void coin(float x, float y, float r, float t) {
        float turn = Math.max(.15f, Math.abs((float) Math.cos(t * 1.6f)));
        p.setShader(null);
        p.setColor(0xFF9A6A08);
        box.set(x - r * turn + r * .12f, y - r, x + r * turn + r * .12f, y + r);
        c.drawOval(box, p);
        p.setShader(new LinearGradient(x - r, y - r, x + r, y + r,
                new int[]{0xFFFFF3B0, 0xFFF2B632, 0xFFB77A10}, null, Shader.TileMode.CLAMP));
        box.set(x - r * turn, y - r, x + r * turn, y + r);
        c.drawOval(box, p);
        p.setShader(null);
        p.setTextAlign(Paint.Align.CENTER);
        p.setTextSize(r * 1.2f);
        p.setFakeBoldText(true);
        p.setColor(0xFF7A5200);
        c.save();
        c.scale(turn, 1, x, y);
        c.drawText("₺", x, y + r * .42f, p);
        c.restore();
        p.setFakeBoldText(false);
    }

    private void mosque(float x, float y, float r, float t) {
        card(x - r * .75f, y, x + r * .75f, y + r * .9f, r * .08f, 0xFFBFF3E0, 0xFF1E8A66);
        p.setShader(new LinearGradient(x - r * .6f, y - r * .7f, x + r * .6f, y, 0xFF8FF0CE, 0xFF167554, Shader.TileMode.CLAMP));
        box.set(x - r * .6f, y - r * .6f, x + r * .6f, y + r * .6f);
        c.drawArc(box, 180, 180, true, p);
        p.setShader(null);
        line(x, y - r * .6f, x, y - r * .9f, r * .08f, 0xFFFFD76A);
        line(x + r * .98f, y - r * .55f, x + r * .98f, y + r * .85f, r * .2f, 0xFFD8FFF0);
        line(x - r * .98f, y - r * .55f, x - r * .98f, y + r * .85f, r * .2f, 0xFFD8FFF0);
        p.setColor(0xFF0B3D2C);
        box.set(x - r * .22f, y + r * .35f, x + r * .22f, y + r * 1.0f);
        c.drawArc(box, 180, 180, true, p);
        float a = .6f + .4f * (float) Math.sin(t * 3);
        ball(x, y - r * 1.0f, r * .13f * (1 + .2f * a), 0xFFFFFFFF, 0xFFFFD76A, 0xFFE09A20);
    }

    private void newspaper(float x, float y, float r, float t) {
        card(x - r * .9f, y - r * .85f, x + r * .9f, y + r * .85f, r * .15f, 0xFFFFFFFF, 0xFFC9D2E0);
        card(x - r * .68f, y - r * .62f, x + r * .68f, y - r * .25f, r * .06f, 0xFFFF7A8C, 0xFFB3203A);
        for (int i = 0; i < 4; i++) {
            float k = .55f + .45f * Math.abs((float) Math.sin(t * 1.4f + i));
            float yy = y - r * .02f + i * r * .22f;
            line(x - r * .66f, yy, x - r * .66f + r * 1.32f * k, yy, r * .08f, 0xFF5B6880);
        }
    }

    private void basket(float x, float y, float r, float t) {
        float bob = (float) Math.sin(t * 3) * r * .1f;
        ball(x - r * .3f, y - r * .25f + bob, r * .32f, 0xFFFFB3A8, 0xFFE8402F, 0xFF8E1A10);
        ball(x + r * .32f, y - r * .25f - bob, r * .34f, 0xFFFFE6A0, 0xFFFFA21A, 0xFFB86200);
        card(x - r, y - r * .05f, x + r, y + r * .85f, r * .25f, 0xFFB9E87A, 0xFF4C8A1C);
        for (int i = -2; i <= 2; i++) line(x + i * r * .32f, y + r * .15f, x + i * r * .28f, y + r * .65f, r * .09f, 0x88FFFFFF);
    }

    private void bubbles(float x, float y, float r, float t) {
        float a = (float) Math.sin(t * 2.4f) * r * .1f;
        card(x - r, y - r * .85f + a, x + r * .4f, y + r * .15f + a, r * .4f, 0xFFD6F0FF, 0xFF2E86E0);
        card(x - r * .35f, y - r * .1f - a, x + r, y + r * .85f - a, r * .4f, 0xFFFFFFFF, 0xFFA9C4E8);
        for (int i = 0; i < 3; i++) {
            float k = Math.max(0, (float) Math.sin(t * 6 - i));
            ball(x + r * (-.02f + i * .34f), y + r * .38f - a - k * r * .14f, r * .11f, 0xFF9CC8FF, 0xFF2E6FD0, 0xFF174080);
        }
    }

    private void recorder(float x, float y, float r, float t) {
        ball(x, y, r * .9f, 0xFFFFFFFF, 0xFFB9C2D2, 0xFF4B566B);
        ball(x, y, r * .45f * (1 + .1f * (float) Math.sin(t * 4)), 0xFFFFC0B0, 0xFFFF4A2E, 0xFF8E1400);
        p.setStyle(Paint.Style.STROKE);
        float k = (t * .9f) % 1;
        p.setStrokeWidth(r * .08f);
        p.setColor(((int) (220 * (1 - k)) << 24) | 0xFF6B4A);
        c.drawCircle(x, y, r * (.9f + .45f * k), p);
        p.setStyle(Paint.Style.FILL);
    }

    private void document(float x, float y, float r, float t) {
        card(x - r * .7f, y - r * .95f, x + r * .7f, y + r * .95f, r * .14f, 0xFFFFFFFF, 0xFFCFC6EC);
        for (int i = 0; i < 5; i++)
            line(x - r * .45f, y - r * .6f + i * r * .3f, x + r * (i == 4 ? .1f : .45f), y - r * .6f + i * r * .3f, r * .09f, 0xFF6A5A9C);
        float scan = y + (float) Math.sin(t * 2.2f) * r * .8f;
        line(x - r, scan, x + r, scan, r * .2f, 0x55B08CFF);
        line(x - r, scan, x + r, scan, r * .07f, 0xFF8A4DFF);
    }

    private void phone(float x, float y, float r, float t) {
        card(x - r * .62f, y - r, x + r * .62f, y + r, r * .22f, 0xFFE8EEF8, 0xFF59647A);
        card(x - r * .5f, y - r * .84f, x + r * .5f, y + r * .84f, r * .12f, 0xFF12243C, 0xFF050A14);
        p.setStyle(Paint.Style.STROKE);
        p.setStrokeWidth(r * .08f);
        p.setColor(0xFF4FE3FF);
        float tilt = Math.abs((float) Math.sin(t * 1.5f));
        box.set(x - r * .4f, y - r * .4f * tilt - r * .02f, x + r * .4f, y + r * .4f * tilt + r * .02f);
        c.drawOval(box, p);
        p.setStyle(Paint.Style.FILL);
        ball(x, y, r * .18f, 0xFFFFFFFF, 0xFF4FE3FF, 0xFF0A6E88);
    }

    private void people(float x, float y, float r, float t) {
        int[][] shade = {{0xFFFFD0A0, 0xFFFF9F2E, 0xFF9A5200}, {0xFFB8FFD0, 0xFF35D07F, 0xFF0E6A38}, {0xFFE8D0FF, 0xFFA66BFF, 0xFF44208A}};
        // Üç modelin başı dönerek öne gelir; öndeki en son çizilir
        for (int layer = 0; layer < 2; layer++)
            for (int i = 0; i < 3; i++) {
                double a = t * 1.1 + i * Math.PI * 2 / 3;
                float depth = (float) Math.sin(a);
                if ((depth >= 0) != (layer == 1)) continue;
                float size = r * (.42f + .12f * depth), px = x + (float) Math.cos(a) * r * .65f, py = y + depth * r * .2f;
                card(px - size, py + size * .5f, px + size, py + size * 1.7f, size * .7f, shade[i][1], shade[i][2]);
                ball(px, py - size * .2f, size * .7f, shade[i][0], shade[i][1], shade[i][2]);
            }
    }

    private void ball(float x, float y, float r, int light, int mid, int dark) {
        p.setStyle(Paint.Style.FILL);
        p.setShader(new RadialGradient(x - r * .35f, y - r * .4f, r * 1.5f,
                new int[]{light, mid, dark}, new float[]{0, .45f, 1}, Shader.TileMode.CLAMP));
        c.drawCircle(x, y, r, p);
        p.setShader(null);
    }

    private void metal(float left, float right, float y) {
        p.setStyle(Paint.Style.FILL);
        p.setShader(new LinearGradient(left, y, right, y,
                new int[]{0xFF5B677A, 0xFFF5F9FF, 0xFF8D9BB0, 0xFF3E495C}, new float[]{0, .32f, .62f, 1}, Shader.TileMode.CLAMP));
    }

    private void glow(float x, float y, float rx, float ry, int color) {
        c.save();
        c.translate(x, y);
        c.scale(1, ry / rx);
        p.setStyle(Paint.Style.FILL);
        p.setShader(new RadialGradient(0, 0, rx, color, color & 0x00FFFFFF, Shader.TileMode.CLAMP));
        c.drawCircle(0, 0, rx, p);
        p.setShader(null);
        c.restore();
    }

    private void shine(float x, float y, float r) {
        glow(x, y, r * 1.6f, r * 1.6f, 0xEEFFFFFF);
    }
}
