package com.volkanyildiz.asistan;

import android.content.Context;
import android.view.View;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;

/** Keşfet: uygulamanın bütün araçları tek yerde, konularına göre. */
final class NexusExplore extends ScrollView {
    interface Pick { void pick(String id); }

    /** {konu} ya da {kimlik, simge, ad, açıklama}. */
    private static final String[][] ITEMS = {
            {"Görüntü ve ses"},
            {"kamera", "camera", "Kamera", "Fotoğraf çek, soru sor"}, {"gorsel", "image", "Görsel sor", "Galeriden resim seç"},
            {"belge", "scan", "Belge tara", "Yazıyı metne çevir"}, {"kayit", "wave", "Kayıt özeti", "Toplantıyı kaydet, özetlet"},
            {"ceviri", "translate", "Çeviri", "İki dilli konuşma"}, {"ses", "sound", "Ses ayarları", "Hız, ton ve ses seçimi"},
            {"Bilgi"},
            {"ozet", "sun", "Günlük özet", "Hava, takvim ve notlar"}, {"hava", "cloud", "Hava durumu", "Saatlik ve haftalık tahmin"},
            {"haber", "news", "Haberler", "Son dakika başlıkları"}, {"doviz", "coin", "Döviz", "Kur ve altın fiyatı"},
            {"namaz", "moon", "Namaz vakitleri", "Bulunduğunuz yere göre"}, {"konum", "pin", "Konumum", "Adresi bul, haritada aç"},
            {"konumPaylas", "share", "Konum paylaş", "Bağlantıyı gönder"},
            {"Düzen"},
            {"hatirlatici", "bell", "Hatırlatıcılar", "Zamanı gelince haber ver"}, {"notlar", "note", "Notlar", "Notlar ve yapılacaklar"},
            {"alisveris", "cart", "Alışveriş", "Liste yap, işaretle"}, {"telefon", "phone", "Telefon", "Numara çevir"},
            {"ev", "home", "Akıllı ev", "Cihazları tanımla"},
            {"Görünüm"},
            {"asistanlar", "users", "Asistanlar", "Öğretmen, Şef, Titan…"}, {"tema", "palette", "Temalar", "Renkleri değiştir"},
            {"duvar", "wallpaper", "Duvar kâğıdı", "Canlı çekirdek"}, {"simulasyon", "atom", "Simülasyon", "Güneş sistemi, yerçekimi"},
    };
    private static final int[] TINTS = {0x4FA0FF, 0x8F6BFF, 0x35D6FF, 0xC06BFF, 0x5F7BFF, 0x3FE0C0};

    NexusExplore(Context c, final Pick pick, OnClickListener back) {
        super(c);
        setVerticalScrollBarEnabled(false);
        setVerticalFadingEdgeEnabled(true);
        setFadingEdgeLength(Nexus.dp(20));
        LinearLayout box = Nexus.open(Nexus.column(c));
        box.setPadding(Nexus.dp(4), Nexus.dp(6), Nexus.dp(4), Nexus.dp(24));
        LinearLayout head = Nexus.row(c);
        head.addView(Nexus.button(c, "back", "Sohbete dön", back), Nexus.at(44, 44, 0, 0, 0, 12, 0));
        TextView title = Nexus.text(c, "Keşfet", 26, Nexus.TEXT, 2);
        Nexus.shine(title);
        head.addView(title);
        box.addView(head);
        NexusGrid grid = null;
        int n = 0;
        for (String[] item : ITEMS) {
            if (item.length == 1) {
                TextView t = Nexus.text(c, item[0], 15, 0xFFB9C6F8, 1);
                Nexus.extra(t, "setAccessibilityHeading", boolean.class, true);
                box.addView(t, Nexus.at(-1, -2, 0, 4, 20, 0, 10));
                grid = new NexusGrid(c, 156, 10, 1, 4);
                box.addView(grid, Nexus.at(-1, -2, 0, 0, 0, 0, 0));
                continue;
            }
            final String id = item[0];
            grid.addView(new NexusCard(c, item[1], TINTS[n++ % TINTS.length], item[2], item[3], new OnClickListener() {
                public void onClick(View v) { FxTouch.tick(v); pick.pick(id); }
            }));
        }
        addView(box);
    }

    static boolean known(String id) {
        for (String[] item : ITEMS) if (item.length > 1 && item[0].equals(id)) return true;
        return false;
    }
}
