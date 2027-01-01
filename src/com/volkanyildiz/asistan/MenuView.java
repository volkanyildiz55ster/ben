package com.volkanyildiz.asistan;

import android.content.Context;
import android.view.Gravity;
import android.view.View;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;

/** Menü: önce altı kategori, kategoriye dokununca içindekiler. Bütün özellikler buradan açılır. */
final class MenuView extends ScrollView {
    interface Pick {
        void open(String item);
        /** Açılan kategori; ana menüye dönünce -1. */
        void category(int index);
    }

    static final int INFO = 1;
    /** Kategori: ad, ikon; ardından özellikler: ad, ikon. İkon adı aynı zamanda özelliğin kimliğidir. */
    static final String[][] ALL = {
        {"İletişim", "k_iletisim", "Sohbet", "sohbet", "Telefon", "telefon", "Çeviri", "ceviri", "Konum paylaş", "konum_paylas"},
        {"Bilgi", "k_bilgi", "Özet", "ozet", "Hava", "hava", "Haberler", "haber", "Döviz", "doviz", "Namaz", "namaz", "Depremler", "deprem"},
        {"Planlama", "k_plan", "Hatırlatıcı", "hatirlatici", "Notlar", "notlar", "Liste", "liste", "Takip", "takip", "Harcama", "harcama", "Odak", "odak", "Ses kaydı", "kayit", "Geçmiş", "gecmis"},
        {"Görüntü", "k_goruntu", "Kamera", "kamera", "Belge tara", "belge", "Görsel sor", "gorsel", "Duvar kâğıdı", "duvar"},
        {"Ev ve konum", "k_ev", "Akıllı ev", "akilli_ev", "Konum", "konum", "Nöbetçi eczane", "eczane", "Simülasyon", "simulasyon"},
        {"Asistan", "k_asistan", "Rutinler", "rutin", "Modeller", "modeller", "Ses", "ses", "Tema", "tema", "Ayarlar", "ayarlar"}};

    private final LinearLayout box;
    private final Pick pick;
    private final View footer;
    private final float d;
    private int shown = -1;

    /** footer: kategorilerin altında duran asistan kısayolları. */
    MenuView(Context c, View footer, Pick pick) {
        super(c);
        this.pick = pick;
        this.footer = footer;
        d = c.getResources().getDisplayMetrics().density;
        box = new LinearLayout(c);
        box.setOrientation(LinearLayout.VERTICAL);
        box.setPadding((int) (12 * d), 0, (int) (12 * d), (int) (4 * d));
        addView(box);
    }

    /** -1 kategorileri, diğerleri o kategorinin içini gösterir. */
    void show(int category) {
        shown = category;
        box.removeAllViews();
        scrollTo(0, 0);
        if (category < 0) {
            for (int i = 0; i < ALL.length; i++) {
                final int index = i;
                add(i, 3, 92, new IconView(getContext(), ALL[i][1], ALL[i][0], true, 48, new OnClickListener() {
                    public void onClick(View v) { FxTouch.tick(v); show(index); }
                }));
            }
            box.addView(footer);
        } else {
            box.addView(title(ALL[category][0]), new LinearLayout.LayoutParams(-2, (int) (48 * d)));
            for (int i = 2; i < ALL[category].length; i += 2) {
                final String item = ALL[category][i + 1];
                IconView v = new IconView(getContext(), item, ALL[category][i], true, 44, new OnClickListener() {
                    public void onClick(View v) { FxTouch.tick(v); pick.open(item); }
                });
                if (item.equals("sohbet")) v.setOnLongClickListener(new OnLongClickListener() { // uzun basınca geçmiş
                    public boolean onLongClick(View v) { pick.open("gecmis"); return true; }
                });
                add(i / 2 - 1, 3, 88, v);
            }
            fill(3);
        }
        pick.category(category);
    }

    /** Kategori açıksa kategorilere döner. */
    boolean back() {
        if (shown < 0) return false;
        show(-1);
        return true;
    }

    private void add(int i, int columns, int height, IconView v) {
        if (i % columns == 0) box.addView(new LinearLayout(getContext()), new LinearLayout.LayoutParams(-1, (int) (height * d + 14 * d * (Access.text - 1))));
        FxLiquid.attach(v);
        ((LinearLayout) box.getChildAt(box.getChildCount() - 1)).addView(v, new LinearLayout.LayoutParams(0, -1, 1));
        v.arrive(i);
    }

    /** Eksik son satırdaki ikonlar sütununda kalsın. */
    private void fill(int columns) {
        LinearLayout row = (LinearLayout) box.getChildAt(box.getChildCount() - 1);
        while (row.getChildCount() < columns) row.addView(new View(getContext()), new LinearLayout.LayoutParams(0, -1, 1));
    }

    private TextView title(String name) {
        TextView t = new TextView(getContext());
        t.setText("‹  " + name);
        t.setContentDescription(name + ", kategorilere dön");
        t.setTypeface(FxDraw.SANS_BOLD);
        t.setTextSize(20);
        t.setTextColor(0xFF000000 | FxDraw.ICE);
        t.setGravity(Gravity.CENTER_VERTICAL);
        t.setPadding((int) (12 * d), 0, (int) (24 * d), 0);
        t.setOnClickListener(new OnClickListener() {
            public void onClick(View v) { FxTouch.tick(v); back(); }
        });
        return t;
    }
}
