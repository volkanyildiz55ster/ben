package com.volkanyildiz.asistan;

/** Efekt kaydı: her efekt ayrı kapatılır; sürekli çalışanlardan aynı anda en fazla 4'ü açık olabilir. */
public final class Fx {
    public static final int STARS = 0, NEBULA = 1, WEATHER = 2, RING = 3, AURORA = 4, SCAN = 5, DISTORT = 6, TILT = 7, BLUR = 8,
            NEON = 9, LIQUID = 10, ARC = 11, ORBIT = 12, SKELETON = 13, TOUCH = 14, DUST = 15, TRANSITION = 16, WAVE = 17,
            SPECTRUM = 18, MATRIX = 19, RESULT = 20, HAPTIC = 21, DAYTIME = 22, COUNTER = 23, CLOCK = 24, BUBBLE = 25,
            FIREWORKS = 26, BOOT = 27;
    /** İlk CONTINUOUS efekt sürekli çalışır. */
    public static final int CONTINUOUS = 5, LIMIT = 4;
    public static final String[] NAMES = {"Yıldız alanı (sürekli)", "Bulutsu (sürekli)", "Hava durumu arka planı (sürekli)",
            "Komut halkası (sürekli)", "Aurora perdesi (sürekli)", "Holografik tarama", "Hologram bozulması", "3D kart eğilmesi",
            "Derinlik bulanıklığı", "Neon çerçeve akışı", "Sıvı buton", "Elektrik arkı", "Yörünge menüsü (mikrofona basılı tut)",
            "Yükleniyor iskeleti", "Dokunma parlaması", "Kozmik toz izi", "Glitch, portal, kara delik geçişleri", "Enerji dalgası",
            "Ses spektrumu", "Matrix yazıları", "Başarı ve hata efekti", "Dokunma titreşimi", "Günün saatine göre renk (Nexus)",
            "Sayı sayacı", "Saat animasyonu", "Bildirim baloncukları", "Logo sürprizi: havai fişek", "Açılışta tarama"};
    private static final boolean[] on = new boolean[28];
    static { load(defaults()); }

    public static boolean[] defaults() {
        boolean[] d = new boolean[NAMES.length];
        for (int i = 0; i < d.length; i++) d[i] = i != AURORA;
        return d;
    }

    /** Sınırı aşan sürekli efektler sırayla kapalı sayılır. */
    public static void load(boolean[] wanted) {
        int running = 0;
        for (int i = 0; i < on.length; i++) {
            on[i] = wanted[i];
            if (i < CONTINUOUS && on[i] && ++running > LIMIT) on[i] = false;
        }
    }

    public static boolean on(int effect) { return on[effect]; }

    public static boolean mayEnable(boolean[] wanted, int effect) {
        if (effect >= CONTINUOUS) return true;
        int running = 0;
        for (int i = 0; i < CONTINUOUS; i++) if (i != effect && wanted[i]) running++;
        return running < LIMIT;
    }

    /** Uygulama iletisinin sonucu: 1 başarı, -1 hata, 0 belirsiz. */
    public static int outcome(String said) {
        if (said.length() > 120) return 0;
        String s = said.toLowerCase(new java.util.Locale("tr", "TR"));
        if (s.matches("(?s).*(alınamadı|okunamadı|ulaşılamadı|açılamadı|bulunamadı|kurulamadı|başarısız|reddetti|yapamadı|hazırlanamadı).*")) return -1;
        if (s.matches("(?s).*(alındı|eklendi|kopyalandı|açıldı|kuruldu|bağlantısı çalışıyor|silindi|temizlendi|kilitleniyor).*")) return 1;
        return 0;
    }
}
