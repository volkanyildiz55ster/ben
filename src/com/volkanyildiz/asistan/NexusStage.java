package com.volkanyildiz.asistan;

import android.content.Context;
import android.view.View;
import android.view.ViewGroup;

/**
 * Orta alan. Karşılama, sohbet, ses ve keşfet görünümlerini aynı parçalarla kurar: küre yer değiştirir, diğerleri
 * yumuşakça açılıp kapanır. Dikeyde selam kürenin altında, geniş alanda sağındadır.
 */
final class NexusStage extends ViewGroup {
    static final int WELCOME = 0, CHAT = 1, VOICE = 2, EXPLORE = 3;
    final OrbView orb;
    View top, alerts, rates, greet, status, cards, chips, chat, explore, composer, voiceBar, caption, down;
    private int mode = WELCOME;
    private boolean settled;

    NexusStage(Context c) {
        super(c);
        Nexus.open(this);
        orb = new OrbView(c);
    }

    int mode() { return mode; }

    /** Parçalar atandıktan sonra bir kez çağrılır; sıra çizim sırasıdır. */
    void build() {
        for (View v : new View[]{orb, explore, chat, greet, status, caption, cards, chips, rates, down, composer, voiceBar, alerts, top}) addView(v);
        apply(0);
    }

    void mode(int next) {
        if (next == mode) return;
        mode = next;
        orb.voice = next == VOICE;
        FxState.calmTo = next == WELCOME || next == VOICE ? 0 : 1;
        apply(260);
        requestLayout();
    }

    private void apply(long time) {
        boolean welcome = mode == WELCOME, talk = mode == CHAT, voice = mode == VOICE, tools = mode == EXPLORE;
        Nexus.fade(greet, welcome, time);
        Nexus.fade(cards, welcome, time);
        Nexus.fade(status, welcome || voice, time);
        Nexus.fade(caption, voice, time);
        Nexus.fade(chat, talk, time);
        Nexus.fade(explore, tools, time);
        Nexus.fade(chips, welcome || talk, time);
        Nexus.fade(composer, welcome || talk, time);
        Nexus.fade(voiceBar, voice, time);
        if (!talk) Nexus.fade(down, false, 0);
    }

    /** Selamın kürenin yanına geçtiği geniş ekran. */
    static boolean wide(float w, float h, float dp) { return w >= 700 * dp && w > h * .8f || w > h * 1.25f && w >= 480 * dp; }

    private static boolean wide(int w, int h) { return wide(w, h, Nexus.dp(1000) / 1000f); }

    private void compact(boolean on) {
        ViewGroup grid = (ViewGroup) ((ViewGroup) cards).getChildAt(0);
        for (int i = 0; i < grid.getChildCount(); i++) ((NexusCard) grid.getChildAt(i)).compact(on);
    }

    private static void size(View v, int w) {
        v.measure(MeasureSpec.makeMeasureSpec(Math.max(0, w), MeasureSpec.EXACTLY), MeasureSpec.makeMeasureSpec(0, MeasureSpec.UNSPECIFIED));
    }

    private static void wrap(View v, int w) {
        v.measure(MeasureSpec.makeMeasureSpec(Math.max(0, w), MeasureSpec.AT_MOST), MeasureSpec.makeMeasureSpec(0, MeasureSpec.UNSPECIFIED));
    }

    private static void exact(View v, int w, int h) {
        v.measure(MeasureSpec.makeMeasureSpec(Math.max(0, w), MeasureSpec.EXACTLY), MeasureSpec.makeMeasureSpec(Math.max(0, h), MeasureSpec.EXACTLY));
    }

    private static void put(View v, int x, int y) { v.layout(x, y, x + v.getMeasuredWidth(), y + v.getMeasuredHeight()); }

    private static int tall(View v) { return v.getVisibility() == GONE ? 0 : v.getMeasuredHeight(); }

    private int side(int w) { return Nexus.dp(w < Nexus.dp(600) ? 14 : 24); }

    @Override protected void onMeasure(int ws, int hs) {
        int w = MeasureSpec.getSize(ws), h = MeasureSpec.getSize(hs), side = side(w), col = Math.min(w - 2 * side, Nexus.dp(860));
        exact(orb, w, h);
        exact(top, w, Nexus.dp(h < Nexus.dp(430) ? 50 : 58));
        size(alerts, w);
        size(rates, Math.min(col, Nexus.dp(620)));
        size(composer, col);
        size(chips, w);
        size(voiceBar, Math.min(col, Nexus.dp(460)));
        boolean split = wide(w, h);
        wrap(greet, split ? col / 2 : col);
        wrap(status, col);
        size(caption, Math.min(col, Nexus.dp(640)));
        compact(false);
        size(cards, col);
        setMeasuredDimension(w, h);
    }

    @Override protected void onLayout(boolean changed, int l, int t, int r, int b) {
        int w = r - l, h = b - t, side = side(w), col = Math.min(w - 2 * side, Nexus.dp(860)), left = (w - col) / 2, gap = Nexus.dp(10);
        boolean split = wide(w, h), animate = settled;
        put(orb, 0, 0);
        put(top, 0, 0);
        int y = top.getMeasuredHeight();
        put(alerts, 0, y);
        y += tall(alerts);
        put(rates, (w - rates.getMeasuredWidth()) / 2, y + gap / 2);
        y += rates.getVisibility() == GONE ? 0 : rates.getMeasuredHeight() + gap;
        int floor = h - Nexus.dp(h < Nexus.dp(430) ? 6 : 12);
        put(composer, left, floor - composer.getMeasuredHeight());
        int over = composer.getTop();
        if (chips.getMeasuredHeight() > 0 && over - y > Nexus.dp(150)) over -= chips.getMeasuredHeight() + Nexus.dp(4);
        put(chips, 0, over);
        put(voiceBar, (w - voiceBar.getMeasuredWidth()) / 2, floor - voiceBar.getMeasuredHeight());

        if (mode == CHAT) {
            int dock = Nexus.dp(h < Nexus.dp(480) ? 0 : 74);
            exact(chat, col + Nexus.dp(24), over - y - dock);
            put(chat, left - Nexus.dp(12), y + dock);
            orb.place(w / 2f, y + dock * .5f, dock == 0 ? 1 : Nexus.dp(25), animate);
        } else if (chat.getMeasuredWidth() == 0) exact(chat, col, Nexus.dp(100));
        exact(down, Nexus.dp(44), Nexus.dp(44));
        put(down, w / 2 - Nexus.dp(22), over - Nexus.dp(52));

        if (mode == EXPLORE) {
            exact(explore, Math.min(w - 2 * side, Nexus.dp(1000)), h - y);
            put(explore, (w - explore.getMeasuredWidth()) / 2, y);
            orb.place(w / 2f, y, 1, animate);
        }
        if (mode == VOICE) {
            int end = voiceBar.getTop() - gap, room = end - y, words = Math.min(caption.getMeasuredHeight(), room / 3);
            float radius = Math.min(w * .25f, (room - words - status.getMeasuredHeight() - 2 * gap) / 3.75f);
            float cy = y + radius * 1.5f + Math.max(0, (room - words - status.getMeasuredHeight() - radius * 3.75f) * .4f);
            orb.place(w / 2f, cy, Math.max(Nexus.dp(20), radius), animate);
            int under = (int) (cy + radius * 2.2f);
            put(status, (w - status.getMeasuredWidth()) / 2, Math.min(end - words - status.getMeasuredHeight() - gap, under));
            put(caption, (w - caption.getMeasuredWidth()) / 2, status.getBottom() + gap);
        }
        if (mode == WELCOME) welcome(w, y, over - gap, left, col, split, animate);
        settled = w > 0;
    }

    /** Yer daraldıkça önce kart açıklamaları, sonra kartlar çekilir; küre her zaman kalır. */
    private void welcome(int w, int from, int to, int left, int col, boolean split, boolean animate) {
        int room = to - from, gap = Nexus.dp(12), words = greet.getMeasuredHeight(), chip = status.getMeasuredHeight(), deck = cards.getMeasuredHeight();
        int need = split ? Math.max(words + chip + gap, Nexus.dp(150)) : words + chip + Nexus.dp(190);
        if (room - deck - gap < need) {
            compact(true);
            size(cards, col);
            deck = cards.getMeasuredHeight();
        }
        boolean shown = room - deck - gap >= need * .76f;
        ((ViewGroup) cards).getChildAt(0).setVisibility(shown ? VISIBLE : INVISIBLE);
        int end = shown ? to - deck - gap : to;
        put(cards, left, to - deck);
        room = end - from;
        if (split) {
            float radius = Math.min(room / 3.15f, col * .5f / 3.3f);
            float cx = left + col * .29f, cy = from + room / 2f - radius * .2f;
            orb.place(cx, cy, Math.max(Nexus.dp(24), radius), animate);
            int x = (int) (left + col * .56f), y = from + (room - words - chip - gap) / 2;
            put(greet, x, y);
            put(status, x, y + words + gap);
            return;
        }
        int text = words + chip + gap;
        float radius = Math.min((room - text) / 3.05f, w * .29f), spare = Math.max(0, room - text - radius * 3.05f);
        boolean tight = radius < Nexus.dp(26);
        orb.place(w / 2f, from + spare * .45f + radius * 1.22f, tight ? 1 : radius, animate);
        int y = tight ? from + Math.max(0, (room - text) / 2) : (int) (from + spare * .6f + radius * 3.05f);
        put(greet, (w - greet.getMeasuredWidth()) / 2, y);
        put(status, (w - status.getMeasuredWidth()) / 2, y + words + gap);
    }
}
