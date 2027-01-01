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
    NexusHome cards;
    View top, alerts, rates, greet, status, chips, chat, explore, composer, voiceBar, caption, down;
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
        orb.robot(true);
        for (View v : new View[]{orb, explore, chat, greet, status, caption, cards, chips, rates, down, composer, voiceBar, alerts, top}) addView(v);
        apply(0);
    }

    /** Telefonda ve dik tablette durum kartları açılır; asistanın durumu o zaman sesli asistan kartında yazar. */
    void full(boolean on) {
        cards.full(on);
        if (getChildCount() > 0) apply(0);
        requestLayout();
    }

    void mode(int next) {
        if (next == mode) return;
        mode = next;
        orb.voice = next == VOICE;
        orb.robot(next == WELCOME);
        FxState.calmTo = next == WELCOME || next == VOICE ? 0 : 1;
        apply(260);
        requestLayout();
    }

    private void apply(long time) {
        boolean welcome = mode == WELCOME, talk = mode == CHAT, voice = mode == VOICE, tools = mode == EXPLORE;
        Nexus.fade(greet, welcome, time);
        Nexus.fade(cards, welcome, time);
        Nexus.fade(status, welcome && !cards.full() || voice, time);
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
        for (int i = 0; i < cards.grid.getChildCount(); i++) ((NexusCard) cards.grid.getChildAt(i)).compact(on);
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

        if (mode != WELCOME && chips.getVisibility() == INVISIBLE) chips.setVisibility(VISIBLE);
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
        if (mode == WELCOME) welcome(w, y, over - gap, composer.getTop() - gap, left, col, split, animate);
        settled = w > 0;
    }

    /** to: hızlı düğmelerin üstü, low: mesaj alanının üstü. Kartlar sığmazsa kendi içinde kayar, kahraman görsel hep kalır. */
    private void welcome(int w, int from, int to, int low, int left, int col, boolean split, boolean animate) {
        int gap = Nexus.dp(12), words = greet.getMeasuredHeight(), chip = cards.full() ? 0 : status.getMeasuredHeight() + gap, deck = cards.getMeasuredHeight();
        boolean robot = orb.scene != null;
        if (split) {
            int need = Math.max(words + chip, Nexus.dp(150)), room = to - from;
            if (room - deck - gap < need) {
                compact(true);
                size(cards, col);
                deck = cards.getMeasuredHeight();
            }
            boolean shown = room - deck - gap >= need * .76f;
            cards.grid.setVisibility(shown ? VISIBLE : INVISIBLE);
            put(cards, left, to - deck);
            room = (shown ? to - deck - gap : to) - from;
            if (robot) {
                float tall = Math.min(room + Nexus.dp(26), col * .8f / RobotScene.W * RobotScene.H), u = tall / RobotScene.H;
                orb.place(left + col * .3f, from - Nexus.dp(14) + (room + Nexus.dp(26) - tall) / 2 + RobotScene.CY * u, RobotScene.REACH * u, animate);
            } else {
                float radius = Math.min(room / 3.15f, col * .5f / 3.3f);
                orb.place(left + col * .29f, from + room / 2f - radius * .2f, Math.max(Nexus.dp(24), radius), animate);
            }
            int x = (int) (left + col * .56f), y = from + (room - words - chip) / 2;
            put(greet, x, y);
            put(status, x, y + words + gap);
            return;
        }
        // Robot sahnesi üstte başlığın, altta selamın arkasına taşar
        float wide = Math.min(w * 1.3f, Nexus.dp(900)), best = robot ? wide / RobotScene.W * RobotScene.H * .82f : w * .29f * 3.05f;
        int least = Nexus.dp(robot ? 132 : 150), text = words + chip;
        boolean rail = to - from - text - gap - deck >= best * .78f; // hızlı düğmelere yer var mı
        if (!cards.full()) rail = true;
        chips.setVisibility(rail ? VISIBLE : INVISIBLE);
        int end = rail ? to : low, room = end - from;
        int hero = (int) Math.max(Math.min(least, room - text), Math.min(best, room - text - gap - deck));
        deck = Math.min(deck, room - hero - text - gap);
        boolean shown = deck >= Nexus.dp(56);
        cards.grid.setVisibility(shown ? VISIBLE : INVISIBLE);
        int spare = Math.max(0, room - hero - text - (shown ? deck + gap : 0));
        exact(cards, col, shown ? deck : 0);
        put(cards, left, end - (shown ? deck : 0));
        from += spare * .6f;
        boolean tight = hero < Nexus.dp(70);
        if (robot) {
            float u = hero / .82f / RobotScene.H;
            orb.place(w / 2f, from - hero * .1f + RobotScene.CY * u, tight ? 1 : RobotScene.REACH * u, animate);
        } else orb.place(w / 2f, from + hero * .4f, tight ? 1 : hero / 3.05f, animate);
        int y = tight ? from + hero / 2 : from + hero;
        put(greet, (w - greet.getMeasuredWidth()) / 2, y);
        put(status, (w - status.getMeasuredWidth()) / 2, y + words + gap);
    }
}
