package com.volkanyildiz.asistan;

import android.content.Context;
import android.graphics.*;
import android.view.View;
import android.view.ViewGroup;
import android.view.animation.DecelerateInterpolator;

/**
 * Yarı saydam cam panel. Çizim 100 birim genişliğe göre yapılır. Açılışta süzülerek gelir;
 * dokununca ekranın ortasında büyüyüp ayrıntı satırlarını gösterir, tekrar dokununca döner.
 */
abstract class HoloPanel extends View {
    /** Aynı anda yalnızca bir panel büyür. */
    static HoloPanel open;
    /** Büyüyen panelin arkasını koyulaştıran efekt. */
    static FxScrim scrim;
    protected final Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
    protected final Paint add = FxDraw.additive();
    private final Path path = new Path();
    private final String title;
    protected final int color;
    private boolean expanded;
    private final FxNeonFrame neon = new FxNeonFrame();
    private float fingerX, fingerY, settled;
    private String[][] rows;
    private float rowsAt;

    HoloPanel(Context c, String title, int color) {
        super(c);
        this.title = title;
        this.color = color;
        p.setFlags(p.getFlags() | Paint.SUBPIXEL_TEXT_FLAG | Paint.LINEAR_TEXT_FLAG); // küçük birimde harf araları bozulmasın
        setContentDescription(title);
        setOnClickListener(new OnClickListener() {
            public void onClick(View v) { FxSound.key(); toggle(); }
        });
    }

    /** Panel yüksekliği (birim). */
    abstract float units();
    /** Küçük görünümün içeriği. */
    abstract void body(Canvas c);
    /** Büyümüş görünümde gösterilecek en fazla 5 satır: etiket, değer. */
    abstract String[][] detail();

    void arrive(long delay) {
        setAlpha(0);
        setTranslationX(300);
        animate().alpha(1).translationX(0).setStartDelay(delay).setDuration(550).setInterpolator(new DecelerateInterpolator());
    }

    static boolean closeOpen() {
        if (open == null) return false;
        open.toggle();
        return true;
    }

    private void toggle() {
        if (!expanded && open != null) open.toggle();
        expanded = !expanded;
        rows = null;
        settled = FxState.t + .7f;
        setRotationX(0);
        open = expanded ? this : null;
        ViewGroup parent = (ViewGroup) getParent();
        float scale = expanded ? Math.min(parent.getWidth() * .84f / getWidth(), parent.getHeight() * .96f / getHeight()) : 1;
        float x = expanded ? parent.getWidth() / 2f - (getLeft() + getWidth() / 2f) : 0;
        float y = expanded ? parent.getHeight() / 2f - (getTop() + getHeight() / 2f) : 0;
        if (expanded) bringToFront();
        animate().scaleX(scale).scaleY(scale).translationX(x).translationY(y).rotationY(0)
                .setStartDelay(0).setDuration(300).setInterpolator(new DecelerateInterpolator());
        if (scrim != null) scrim.set(this, expanded, true);
        invalidate();
    }

    /** 3D kart eğilmesi: parmağın bastığı yere ve telefon eğimine göre hafifçe döner. */
    @Override public boolean onTouchEvent(android.view.MotionEvent e) {
        int action = e.getActionMasked();
        boolean down = action == android.view.MotionEvent.ACTION_DOWN || action == android.view.MotionEvent.ACTION_MOVE;
        fingerX = down ? (e.getX() / Math.max(1, getWidth()) - .5f) * 24 : 0;
        fingerY = down ? (.5f - e.getY() / Math.max(1, getHeight())) * 24 : 0;
        return super.onTouchEvent(e);
    }

    private void tilt() {
        if (expanded || getAlpha() < 1 || Math.abs(FxState.t - settled) < .7f) return;
        boolean on = Fx.on(Fx.TILT) && FxLevel.level > 0 && !Access.still;
        float y = (on ? Math.max(-1, Math.min(1, FxState.tiltX)) * 7 + fingerX : 0);
        float x = on ? fingerY - Math.max(-1, Math.min(1, FxState.tiltY)) * 7 : 0;
        if (Math.abs(getRotationY() - y) > .4f) setRotationY(y);
        if (Math.abs(getRotationX() - x) > .4f) setRotationX(x);
    }

    private void outline(float h) {
        path.rewind();
        path.moveTo(1, 1);
        path.lineTo(93, 1);
        path.lineTo(99, 7);
        path.lineTo(99, h - 1);
        path.lineTo(7, h - 1);
        path.lineTo(1, h - 7);
        path.close();
    }

    private void face(boolean bold) { p.setTypeface(bold ? FxDraw.SANS_BOLD : Typeface.DEFAULT); }

    /** Sığmayan yazıyı üç noktayla kısaltır. */
    protected String fit(String s, float size, float room, boolean bold) {
        face(bold);
        p.setTextSize(size);
        if (p.measureText(s) <= room) return s;
        return s.substring(0, p.breakText(s, true, room - p.measureText("…"), null)).trim() + "…";
    }

    protected void text(Canvas c, String s, float x, float y, float size, int argb, boolean bold) {
        p.setStyle(Paint.Style.FILL);
        face(bold);
        p.setTextSize(size);
        p.setColor(argb);
        c.drawText(s, x, y, p);
    }

    @Override protected void onDraw(Canvas c) {
        float unit = getWidth() / 100f, h = units();
        tilt();
        // Hologram bozulması: seyrek ve anlık yatay kayma
        boolean broken = !expanded && Fx.on(Fx.DISTORT) && FxLevel.level > 0 && !Access.still && (FxState.t + color % 13) % 17 < .14f;
        c.save();
        c.scale(unit, unit);
        if (broken) c.translate(FxDraw.sin(FxState.t * 140) * 2.5f, 0);
        outline(h);
        p.setStyle(Paint.Style.FILL);
        p.setColor(expanded ? 0xF2000000 | (FxSkin.panel & 0x00FFFFFF) : FxSkin.panel);
        c.drawPath(path, p);
        add.setStyle(Paint.Style.STROKE);
        if (FxLevel.softGlow()) {
            add.setStrokeWidth(2.6f);
            add.setColor(FxDraw.argb(45, color));
            c.drawPath(path, add);
        }
        add.setStrokeWidth(.8f);
        add.setColor(FxDraw.argb(210, color));
        c.drawPath(path, add);
        if (title.isEmpty()) { /* başlıksız panel */ }
        else if (FxSkin.skin == FxSkin.RETRO) {
            p.setColor(0xFF000000 | color);
            float pixel = Math.min(1.1f, 88f / (title.length() * 6));
            FxRetro.text(c, p, title, 7, 14, pixel);
        } else text(c, title, 7, 13.5f, 7.4f, 0xFF000000 | color, true);
        float line = 18;
        if (!title.isEmpty()) FxDraw.line(c, add, 7, line, 93, line, .5f, FxDraw.argb(90, color));
        if (expanded) {
            // Ayrıntılar saniyede bir yenilenir
            if (rows == null || Math.abs(FxState.t - rowsAt) > 1) {
                rows = detail();
                for (String[] row : rows) row[1] = fit(row[1], 6, 60, true);
                rowsAt = FxState.t;
            }
            for (int i = 0; i < rows.length && i < 5; i++) {
                text(c, rows[i][0], 7, line + 11 + i * 10.5f, 5.6f, FxSkin.dim, false);
                text(c, rows[i][1], 35, line + 11 + i * 10.5f, 6f, 0xFFF2FAFF, true);
            }
        } else {
            body(c);
            FxScanLine.draw(c, add, h, unit, getTop(), ((View) getParent()).getHeight(), color);
        }
        if (expanded) neon.draw(c, add, path, color);
        if (broken) for (int i = 1; i <= 3; i++)
            FxDraw.line(c, add, 2, h * FxDraw.frac(i * .37f + FxState.t * 9), 98, h * FxDraw.frac(i * .37f + FxState.t * 9), 1.4f,
                    FxDraw.argb(150, i == 2 ? 0xFF3FC8 : color));
        c.restore();
    }
}
