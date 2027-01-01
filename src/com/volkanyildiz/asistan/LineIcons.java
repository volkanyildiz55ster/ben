package com.volkanyildiz.asistan;

import android.graphics.*;

/** "Robot" temasının ince çizgili simgeleri. Türler TileView ile aynıdır; menüye özgü olanlar 100'den başlar. */
final class LineIcons {
    static final int HOME = 100, REMINDER = 101, HISTORY = 102, GRID = 103, SEND = 104;
    private final Path path = new Path();
    private final RectF box = new RectF();
    private Canvas c;
    private Paint p;
    private float x, y, r;

    private void line(float... v) {
        path.rewind();
        path.moveTo(x + v[0] * r, y + v[1] * r);
        for (int i = 2; i < v.length; i += 2) path.lineTo(x + v[i] * r, y + v[i + 1] * r);
        c.drawPath(path, p);
    }

    private void ring(float cx, float cy, float s) { c.drawCircle(x + cx * r, y + cy * r, s * r, p); }

    private void rect(float l, float t, float rr, float b, float round) {
        box.set(x + l * r, y + t * r, x + rr * r, y + b * r);
        c.drawRoundRect(box, round * r, round * r, p);
    }

    private void arc(float l, float t, float rr, float b, float from, float sweep) {
        box.set(x + l * r, y + t * r, x + rr * r, y + b * r);
        c.drawArc(box, from, sweep, false, p);
    }

    /** (x, y) merkez, r yarı boyut. */
    void draw(Canvas canvas, Paint paint, int kind, float cx, float cy, float size, int color) {
        c = canvas;
        p = paint;
        x = cx;
        y = cy;
        r = size;
        p.setShader(null);
        p.setStyle(Paint.Style.STROKE);
        p.setStrokeWidth(r * .15f);
        p.setStrokeCap(Paint.Cap.ROUND);
        p.setStrokeJoin(Paint.Join.ROUND);
        p.setColor(color);
        switch (kind) {
            case HOME: line(-.95f, -.05f, 0, -.9f, .95f, -.05f); line(-.68f, -.2f, -.68f, .85f, .68f, .85f, .68f, -.2f); line(-.2f, .85f, -.2f, .25f, .2f, .25f, .2f, .85f); break;
            case REMINDER: ring(0, .1f, .72f); line(0, -.3f, 0, .12f, .3f, .3f); line(-.95f, -.5f, -.55f, -.88f); line(.95f, -.5f, .55f, -.88f); break;
            case HISTORY: arc(-.8f, -.8f, .8f, .8f, -150, 300); line(-.95f, -.75f, -.72f, -.32f, -.28f, -.5f); line(0, -.4f, 0, .05f, .35f, .25f); break;
            case GRID: rect(-.85f, -.85f, -.15f, -.15f, .15f); rect(.15f, -.85f, .85f, -.15f, .15f); rect(-.85f, .15f, -.15f, .85f, .15f); rect(.15f, .15f, .85f, .85f, .15f); break;
            case SEND: line(-.85f, -.8f, .95f, 0, -.85f, .8f, -.55f, 0, -.85f, -.8f); line(-.55f, 0, .3f, 0); break;
            case TileView.WEATHER: ring(-.25f, -.35f, .38f); arc(-.95f, 0, -.25f, .75f, 90, 180); arc(-.5f, -.35f, .45f, .6f, 190, 160); arc(.15f, .05f, .9f, .75f, -90, 180); line(-.6f, .75f, .52f, .75f); break;
            case TileView.LOCATION: arc(-.65f, -.95f, .65f, .35f, 155, 230); line(-.6f, -.05f, 0, .95f, .6f, -.05f); ring(0, -.3f, .22f); break;
            case TileView.SHARE: ring(-.6f, 0, .25f); ring(.6f, -.6f, .25f); ring(.6f, .6f, .25f); line(-.38f, -.12f, .38f, -.48f); line(-.38f, .12f, .38f, .48f); break;
            case TileView.SIM: ring(0, 0, .18f); arc(-.95f, -.38f, .95f, .38f, 0, 360); arc(-.38f, -.95f, .38f, .95f, 0, 360); break;
            case TileView.IMAGE: rect(-.9f, -.75f, .9f, .75f, .18f); ring(-.4f, -.28f, .17f); line(-.85f, .5f, -.2f, .05f, .15f, .35f, .45f, .05f, .85f, .4f); break;
            case TileView.VOICE: rect(-.3f, -.95f, .3f, .2f, .3f); arc(-.62f, -.6f, .62f, .5f, 0, 180); line(0, .5f, 0, .9f); line(-.35f, .9f, .35f, .9f); break;
            case TileView.THEME: arc(-.9f, -.9f, .9f, .9f, 60, 300); arc(.02f, .3f, .9f, 1.05f, 170, 130); ring(-.45f, -.1f, .1f); ring(-.1f, -.5f, .1f); ring(.38f, -.35f, .1f); break;
            case TileView.NOTES: rect(-.7f, -.9f, .7f, .9f, .16f); line(-.38f, -.42f, .38f, -.42f); line(-.38f, 0, .38f, 0); line(-.38f, .42f, .1f, .42f); break;
            case TileView.CAMERA: rect(-.95f, -.5f, .95f, .75f, .2f); line(-.45f, -.5f, -.25f, -.82f, .25f, -.82f, .45f, -.5f); ring(0, .12f, .36f); break;
            case TileView.MONEY: ring(0, 0, .88f); line(-.12f, .5f, -.12f, -.5f); line(-.4f, 0, .2f, -.3f); line(-.4f, .25f, .2f, -.05f); arc(-.55f, -.45f, .42f, .5f, 0, 90); break;
            case TileView.PRAYER: arc(-.5f, -.45f, .5f, .55f, 180, 180); rect(-.5f, .05f, .5f, .85f, .02f); line(0, -.45f, 0, -.75f); line(-.85f, .85f, -.85f, -.45f, -.85f, -.6f); line(.85f, .85f, .85f, -.45f, .85f, -.6f); arc(-.18f, .4f, .18f, .85f, 180, 180); break;
            case TileView.NEWS: rect(-.9f, -.75f, .9f, .75f, .14f); rect(-.6f, -.42f, -.05f, .08f, .04f); line(.25f, -.38f, .6f, -.38f); line(.25f, -.02f, .6f, -.02f); line(-.6f, .4f, .6f, .4f); break;
            case TileView.SHOP: line(-.95f, -.75f, -.62f, -.75f, -.32f, .35f, .62f, .35f, .88f, -.42f, -.52f, -.42f); ring(-.2f, .72f, .13f); ring(.5f, .72f, .13f); break;
            case TileView.TALK: rect(-.9f, -.78f, .9f, .48f, .36f); line(-.45f, .48f, -.55f, .9f, -.02f, .48f); for (int i = -1; i < 2; i++) ring(i * .4f, -.15f, .04f); break;
            case TileView.RECORD: ring(0, 0, .88f); ring(0, 0, .36f); break;
            case TileView.SCAN: line(-.9f, -.4f, -.9f, -.9f, -.4f, -.9f); line(.4f, -.9f, .9f, -.9f, .9f, -.4f); line(.9f, .4f, .9f, .9f, .4f, .9f); line(-.4f, .9f, -.9f, .9f, -.9f, .4f); line(-.65f, 0, .65f, 0); break;
            case TileView.WALL: rect(-.55f, -.95f, .55f, .95f, .2f); line(-.15f, .68f, .15f, .68f); break;
            case TileView.MODELS: ring(-.3f, -.4f, .3f); arc(-.9f, .05f, .3f, 1.25f, 180, 180); arc(.1f, -.68f, .65f, -.13f, -110, 220); arc(0, .08f, .95f, 1.2f, -80, 80); break;
            default:
                ring(0, 0, .32f);
                ring(0, 0, .66f);
                for (int i = 0; i < 8; i++) {
                    float a = i * .785398f, ca = FxDraw.cos(a), sa = FxDraw.sin(a);
                    line(ca * .68f, sa * .68f, ca * .95f, sa * .95f);
                }
        }
    }
}
