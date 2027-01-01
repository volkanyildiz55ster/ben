package com.volkanyildiz.asistan;

import android.content.Context;
import android.view.View;
import android.view.ViewGroup;

/** Robot arkada; solda menü, üstte karşılama, sağda durum kartları. */
final class StageLayout extends ViewGroup {
    final CrystalView crystal;
    final HoloPanel[] panels;
    final EnergyBar energy;
    final HudButton[] rail = new HudButton[7];
    private static final String[] RAIL = {"Ana sayfa", "Tara", "Haberler", "Sohbet", "Hatırlatıcı", "Notlar", "Ayarlar"};
    private static final int[] ICON = {Hud.HOME, Hud.SCAN, Hud.NEWS, Hud.CHAT, Hud.BELL, Hud.NOTE, Hud.GEAR};
    /** Menü satırına dokunulduğunda sıra numarasıyla çağrılır. */
    interface Menu { void pick(int item); }
    Menu menu;

    StageLayout(Context c) {
        super(c);
        setClipChildren(false);
        HoloPanel.open = null; // ekran yeniden kurulunca eski panel başvurusu kalmasın
        crystal = new CrystalView(c);
        energy = new EnergyBar(c);
        energy.setVisibility(GONE);
        panels = new HoloPanel[]{new GreetCard(c), new SystemCard(c), new SkyCard(c), new ActivityCard(c)};
        addView(crystal);
        addView(energy);
        for (int i = 0; i < rail.length; i++) {
            final int item = i;
            rail[i] = new HudButton(c, HudButton.RAIL, ICON[i], RAIL[i], "", Hud.EDGE, new OnClickListener() {
                public void onClick(View v) { FxSound.key(); if (menu != null) menu.pick(item); }
            });
            addView(rail[i]);
        }
        rail[0].setSelected(true);
        for (HoloPanel p : panels) addView(p);
    }

    void arrive(long start) {
        for (int i = 0; i < panels.length; i++) panels[i].arrive(start + i * 130);
    }

    @Override protected void onMeasure(int wm, int hm) {
        setMeasuredDimension(MeasureSpec.getSize(wm), MeasureSpec.getSize(hm));
    }

    private static void place(View v, float x, float y, float w, float h) {
        v.measure(MeasureSpec.makeMeasureSpec((int) w, MeasureSpec.EXACTLY), MeasureSpec.makeMeasureSpec((int) h, MeasureSpec.EXACTLY));
        v.layout((int) x, (int) y, (int) x + (int) w, (int) y + (int) h);
    }

    @Override protected void onLayout(boolean changed, int l, int t, int r, int b) {
        float w = r - l, h = b - t, d = getResources().getDisplayMetrics().density;
        boolean room = h > 220 * d;
        place(crystal, 0, 0, w, h);
        for (HoloPanel p : panels) p.setVisibility(room ? VISIBLE : GONE);
        for (View v : rail) v.setVisibility(room ? VISIBLE : GONE);
        if (!room) { HoloPanel.closeOpen(); return; }
        float railW = Math.min(w * .29f, 132 * d), row = Math.min(h * .098f, 42 * d);
        for (int i = 0; i < rail.length; i++) place(rail[i], 2 * d, 4 * d + i * row, railW, row);
        // Sağ sütun: üç kart toplam 240 birim + iki boşluk
        float pw = Math.min(w * .36f, (h - 16 * d) / 2.4f), u = pw / 100, x = w - pw - 4 * d, y = 4 * d;
        for (int i = 1; i < panels.length; i++) {
            place(panels[i], x, y, pw, panels[i].units() * u);
            y += panels[i].units() * u + 6 * d;
        }
        float gx = railW + 6 * d, gw = Math.min(x - gx - 6 * d, w * .36f);
        place(panels[0], gx, 4 * d, gw, panels[0].units() * gw / 100);
        crystal.headroom = 8 * d + panels[0].units() * gw / 100;
    }
}
