package com.volkanyildiz.asistan;

import android.content.Context;
import android.view.View;
import android.view.ViewGroup;

/** Kristali ortaya, panelleri köşelere, enerji çubuğunu alta yerleştirir; dar alanda panelleri gizler. */
final class StageLayout extends ViewGroup {
    final CrystalView crystal;
    final HoloPanel[] panels;
    final EnergyBar energy;
    /** Robot temasında soldaki menü; diğer temalarda yok. */
    final SideMenu menu;
    private final boolean armor = FxSkin.skin == FxSkin.ARMOR;

    StageLayout(Context c, SideMenu menu) {
        super(c);
        this.menu = menu;
        setClipChildren(false);
        HoloPanel.open = null; // ekran yeniden kurulunca eski panel başvurusu kalmasın
        crystal = new CrystalView(c);
        energy = new EnergyBar(c);
        panels = armor ? ArmorPanels.all(c) : new HoloPanel[]{new StatusPanel(c), new NeuralPanel(c), new DataPanel(c), new LinkPanel(c)};
        addView(crystal);
        addView(energy);
        if (menu != null) addView(menu);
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

    /** Robot teması: solda menü, sağda panel sütunu, ortada selamlama ve robot. Yer azsa harita paneli gizlenir. */
    private void armor(float w, float h, float d) {
        float gap = 5 * d, edge = 8 * d;
        boolean room = h > 190 * d;
        place(crystal, 0, 0, w, h);
        energy.setVisibility(GONE);
        for (HoloPanel p : panels) p.setVisibility(room ? VISIBLE : GONE);
        menu.setVisibility(room ? VISIBLE : GONE);
        ArmorScene scene = crystal.armor;
        scene.orb.setEmpty();
        if (!room) {
            HoloPanel.closeOpen();
            scene.room.set(0, 0, w, h);
            return;
        }
        float status = panels[1].units(), where = panels[2].units(), recent = panels[3].units();
        float most = Math.min(w * .335f, 300 * d), pw = Math.min(most, (h - 2 * gap) / (status + where + recent) * 100);
        boolean map = pw > 112 * d;
        if (!map) {
            pw = Math.min(most, (h - gap) / (status + recent) * 100);
            panels[2].setVisibility(GONE);
            if (HoloPanel.open == panels[2]) HoloPanel.closeOpen();
        }
        float u = pw / 100, x = w - edge - pw, used = u * (status + recent + (map ? where : 0));
        float space = Math.min(14 * d, (h - used) / (map ? 2 : 1)), y = 0;
        place(panels[1], x, y, pw, status * u);
        y += status * u + space;
        if (map) {
            place(panels[2], x, y, pw, where * u);
            y += where * u + space;
        }
        place(panels[3], x, y, pw, recent * u);

        float mw = Math.min(w * .262f, 150 * d) * (1 + (Access.text - 1) * .3f), full = 7 * 46 * d;
        float mh = h - Math.min(full, h - 104 * d) > 100 * d && h - 104 * d > 7 * 34 * d ? Math.min(full, h - 104 * d) : Math.min(full, h);
        place(menu, edge, 0, mw, mh);
        if (h - mh > 90 * d) scene.orb.set(edge, mh + 6 * d, edge + mw, h);
        float left = edge + mw + gap, right = x - gap, gw = Math.min(right - left, 200 * d);
        place(panels[0], (left + right - gw) / 2, 0, gw, panels[0].units() * gw / 100);
        scene.room.set(left, panels[0].units() * gw / 100 + 4 * d, right, h);
    }

    /** Dikeyde paneller köşelerde; yatay ekran ve geniş tablette kristalin iki yanında sütun olur. */
    @Override protected void onLayout(boolean changed, int l, int t, int r, int b) {
        float w = r - l, h = b - t, density = getResources().getDisplayMetrics().density;
        if (armor) { armor(w, h, density); return; }
        boolean tall = h > w * .7f, sides = !tall && h > 170 * density && w > h;
        place(crystal, 0, 0, w, h);
        for (HoloPanel p : panels) p.setVisibility(tall || sides ? VISIBLE : GONE);
        energy.setVisibility(tall || sides ? VISIBLE : GONE);
        if (tall) {
            float pw = Math.min(w * .285f, h * .55f) * (1 + (Access.text - 1) * .5f), u = pw / 100;
            place(panels[0], w * .02f, h * .02f, pw, panels[0].units() * u);
            place(panels[1], w - w * .02f - pw, h * .01f, pw, panels[1].units() * u);
            place(panels[2], w * .015f, h - 84 * u, pw, panels[2].units() * u);
            place(panels[3], w - w * .015f - pw, h - 80 * u, pw, panels[3].units() * u);
            // Büyük yazıda paneller genişlese de enerji çubuğu aralarında kalır
            float ex = Math.max(w * .315f, w * .015f + pw), ew = w - 2 * ex;
            place(energy, ex, h - ew * .25f, ew, ew * .22f);
        } else if (sides) {
            // Sütun yüksekliği 162 birim: iki panel ve aradaki boşluk
            float pw = Math.min(w * .24f, h / 1.66f), u = pw / 100;
            place(panels[0], w * .01f, h * .01f, pw, panels[0].units() * u);
            place(panels[2], w * .01f, h - 84 * u, pw, panels[2].units() * u);
            place(panels[1], w * .99f - pw, h * .01f, pw, panels[1].units() * u);
            place(panels[3], w * .99f - pw, h - 80 * u, pw, panels[3].units() * u);
            float ew = Math.min(w * .4f, w - 2.2f * pw);
            place(energy, (w - ew) / 2, h - ew * .17f, ew, ew * .17f);
        } else HoloPanel.closeOpen();
    }
}
