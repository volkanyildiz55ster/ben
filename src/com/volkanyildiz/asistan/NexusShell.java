package com.volkanyildiz.asistan;

import android.animation.ValueAnimator;
import android.content.Context;
import android.view.View;
import android.view.ViewGroup;

/**
 * Üç bölümlü kabuk. 1000 dp ve üstü: menü, orta alan ve bilgi yan yana. 600-1000 dp: dar simge menüsü; menü ve bilgi üstten
 * kayarak açılır. 600 dp altı (telefon): yalnızca orta alan, iki yanda çekmeceler.
 */
final class NexusShell extends ViewGroup {
    static final int PHONE = 0, TABLET = 1, DESK = 2;
    private final NexusSidebar side;
    private final NexusStage stage;
    private final NexusInfo info;
    private final View scrim;
    private ValueAnimator sideMove, infoMove;
    /** Açıklık: 0 kapalı, 1 açık. */
    private float sideOpen, infoOpen;
    private boolean sideWanted, infoWanted;
    private int kind = -1;
    Runnable changed;

    NexusShell(Context c, NexusSidebar side, NexusStage stage, NexusInfo info) {
        super(c);
        Nexus.open(this);
        this.side = side;
        this.stage = stage;
        this.info = info;
        scrim = new View(c);
        scrim.setBackgroundColor(0xB3020413);
        scrim.setContentDescription("Paneli kapat");
        scrim.setVisibility(GONE);
        scrim.setOnClickListener(new OnClickListener() { public void onClick(View v) { closeDrawers(); } });
        addView(stage);
        addView(scrim);
        addView(info);
        addView(side);
    }

    int kind() { return kind; }

    private static int kind(int w) { return w >= Nexus.dp(1000) ? DESK : w >= Nexus.dp(600) ? TABLET : PHONE; }

    /** Geniş ekranda menü ve bilgi açık başlar; dar ekranda kapalı. */
    void start(int width, boolean sideShown, boolean infoShown) {
        kind = kind(width);
        sideWanted = kind == DESK && sideShown;
        infoWanted = kind == DESK && infoShown;
        sideOpen = sideWanted ? 1 : 0;
        infoOpen = infoWanted ? 1 : 0;
        settle();
    }

    boolean sideShown() { return sideWanted; }
    boolean infoShown() { return infoWanted; }

    void side(boolean open) {
        if (open == sideWanted) return;
        sideWanted = open;
        if (open && kind != DESK) info(false);
        if (open) side.load();
        sideMove = move(sideMove, sideOpen, open ? 1 : 0, true);
    }

    void info(boolean open) {
        if (open == infoWanted) return;
        infoWanted = open;
        if (open && kind != DESK) side(false);
        infoMove = move(infoMove, infoOpen, open ? 1 : 0, false);
    }

    /** Geri tuşu ve dışarı dokunma: üstteki çekmeceyi kapatır. */
    boolean closeDrawers() {
        if (kind == DESK || !sideWanted && !infoWanted) return false;
        side(false);
        info(false);
        return true;
    }

    private ValueAnimator move(ValueAnimator old, float from, float to, final boolean left) {
        if (old != null) old.cancel();
        if (changed != null) changed.run();
        if (Access.still) { step(left, to); return null; }
        ValueAnimator a = ValueAnimator.ofFloat(from, to);
        a.setDuration(320);
        a.setInterpolator(Nexus.EASE);
        a.addUpdateListener(new ValueAnimator.AnimatorUpdateListener() {
            public void onAnimationUpdate(ValueAnimator v) { step(left, (Float) v.getAnimatedValue()); }
        });
        a.start();
        return a;
    }

    private void step(boolean left, float value) {
        if (left) sideOpen = value; else infoOpen = value;
        settle();
    }

    private void settle() {
        if (kind != PHONE) side.rail(sideOpen < .5f); else side.rail(false);
        side.setVisibility(kind == PHONE && sideOpen == 0 ? INVISIBLE : VISIBLE);
        info.setVisibility(infoOpen == 0 ? INVISIBLE : VISIBLE);
        NexusGlass.dense(side, kind != DESK && sideOpen > 0);
        info.dense(kind != DESK);
        float k = kind == DESK ? 0 : Math.max(sideOpen, infoOpen);
        scrim.setVisibility(k == 0 ? GONE : VISIBLE);
        scrim.setAlpha(k);
        stage.setImportantForAccessibility(k > .5f ? IMPORTANT_FOR_ACCESSIBILITY_NO_HIDE_DESCENDANTS : IMPORTANT_FOR_ACCESSIBILITY_AUTO);
        // Derinlik: çekmecenin arkası bulanıklaşır (Android 12+)
        float blur = !Fx.on(Fx.BLUR) || FxLevel.level == 0 ? 0 : k * (FxLevel.level == 1 ? 7 : 12);
        if (k == 0 || k == 1 || FxLevel.level == 2) FxScrim.blur(stage, Nexus.dp(blur));
        info.close.setVisibility(kind == DESK ? GONE : VISIBLE);
        requestLayout();
    }

    private int pad() { return Nexus.dp(kind == PHONE ? 8 : 12); }
    private int full(int w) { return Math.min(Nexus.dp(kind == DESK ? 272 : 304), w - Nexus.dp(56)); }
    private int rail() { return kind == PHONE ? 0 : Nexus.dp(68); }
    private int infoWidth(int w) { return Math.min(Nexus.dp(kind == DESK ? 276 : 304), w - Nexus.dp(56)); }

    @Override protected void onSizeChanged(int w, int h, int ow, int oh) {
        super.onSizeChanged(w, h, ow, oh);
        int now = kind(w);
        if (now == kind) return;
        // Katlanan telefon ya da ekran döndürme: çekmeceler kapanır, geniş ekranda paneller yerleşir
        kind = now;
        // Yarım kalan çekmece hareketi yeni düzenin değerlerini ezmesin
        if (sideMove != null) sideMove.cancel();
        if (infoMove != null) infoMove.cancel();
        sideMove = infoMove = null;
        sideWanted = infoWanted = now == DESK;
        sideOpen = infoOpen = now == DESK ? 1 : 0;
        post(new Runnable() {
            public void run() {
                settle();
                if (changed != null) changed.run();
            }
        });
    }

    private static void exact(View v, int w, int h) {
        v.measure(MeasureSpec.makeMeasureSpec(Math.max(0, w), MeasureSpec.EXACTLY), MeasureSpec.makeMeasureSpec(Math.max(0, h), MeasureSpec.EXACTLY));
    }

    private int sideWidth(int w) { return kind == PHONE ? full(w) : (int) (rail() + (full(w) - rail()) * sideOpen); }

    private int stageLeft(int w) { return kind == PHONE ? 0 : kind == DESK ? sideWidth(w) + pad() : rail() + pad(); }
    private int stageRight(int w) { return kind == DESK ? (int) ((infoWidth(w) + pad()) * infoOpen) : 0; }

    @Override protected void onMeasure(int ws, int hs) {
        int w = MeasureSpec.getSize(ws), h = MeasureSpec.getSize(hs), tall = h - 2 * pad();
        if (kind < 0) kind = kind(w);
        exact(side, sideWidth(w), tall);
        exact(info, infoWidth(w), tall);
        exact(stage, w - stageLeft(w) - stageRight(w), h);
        exact(scrim, w, h);
        setMeasuredDimension(w, h);
    }

    @Override protected void onLayout(boolean c, int l, int t, int r, int b) {
        int w = r - l, pad = pad();
        int x = kind == PHONE ? (int) (pad - (side.getMeasuredWidth() + 2 * pad) * (1 - sideOpen)) : pad;
        side.layout(x, pad, x + side.getMeasuredWidth(), pad + side.getMeasuredHeight());
        int ix = (int) (w - (info.getMeasuredWidth() + pad) * infoOpen);
        info.layout(ix, pad, ix + info.getMeasuredWidth(), pad + info.getMeasuredHeight());
        stage.layout(stageLeft(w), 0, stageLeft(w) + stage.getMeasuredWidth(), stage.getMeasuredHeight());
        scrim.layout(0, 0, w, b - t);
    }

}
