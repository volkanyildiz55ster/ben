package com.volkanyildiz.asistan;

import java.util.ArrayList;
import java.util.List;

/**
 * Asistan modelleri. Düğme eylemleri: "ask:soru" doğrudan sorar, "fill:metin" yazı kutusunu doldurur,
 * "cmd:komut" komut çalıştırır, "lang:Dil|kod" çeviri dilini seçer, "shop" tarif malzemelerini listeye ekler.
 */
public final class Persona {
    public static final int YILDIZ = 0, TEACHER = 1, CHEF = 2, COACH = 3, TRANSLATOR = 4, STORY = 5, WRITER = 6, ATLAS = 7, BEKCI = 8, TITAN = 9;

    public final String name, icon, about, prompt;
    public final int color;
    public final float pitch, rate;
    public final String[][] actions;

    private Persona(String name, String icon, String about, int color, float pitch, float rate, String prompt, String[][] actions) {
        this.name = name; this.icon = icon; this.about = about; this.color = color;
        this.pitch = pitch; this.rate = rate; this.prompt = prompt; this.actions = actions;
    }

    public static final Persona[] ALL = {
        new Persona("Yıldız", "⭐", "Genel asistan: günlük işler ve sorular.", 0, 1f, 1f, "",
                new String[][]{{"Günlük özet", "cmd:günlük özet"}, {"Hava", "cmd:hava durumu"}, {"Haberler", "cmd:haberler"},
                        {"Döviz", "cmd:döviz"}}),
        new Persona("Öğretmen", "🎓", "Konu anlatır, sınav yapar, fotoğraftaki soruyu adım adım çözdürür.", 0xFF4ADE80, 1f, .9f,
                "Sen sabırlı bir öğretmensin. Konuyu basit dille, adım adım ve örnekle anlat. Ödev sorularında yalnızca sonucu verme, "
                        + "yolu öğret ve sonunda anlaşılıp anlaşılmadığını soran kısa bir soru sor.",
                new String[][]{{"Konu anlat", "fill:Şu konuyu anlat: "}, {"Beni sına", "fill:Şu konudan bana tek tek soru sor: "},
                        {"Ödevi fotoğrafla", "cmd:kamera aç"}, {"Daha basit anlat", "ask:Son anlattığını daha basit anlat."}}),
        new Persona("Şef", "👨‍🍳", "Tarif verir ve malzemeleri alışveriş listene ekler.", 0xFFFF9F2E, 1.05f, 1f,
                "Sen deneyimli bir aşçısın. Tariflerde önce ölçülü malzemeleri, sonra kısa adımları ver. Alerji ve gıda güvenliği "
                        + "açısından önemli noktaları belirt.",
                new String[][]{{"Elimdekilerle", "fill:Evde şunlar var, ne pişirebilirim: "}, {"Hızlı yemek", "ask:30 dakikada yapılacak bir akşam yemeği tarifi ver."},
                        {"Malzemeleri listeye ekle", "shop"}, {"Alışveriş listesi", "cmd:alışveriş listesi"}}),
        new Persona("Koç", "💪", "Kısa antrenman ve motivasyon; set arası zamanlayıcı.", 0xFFFF4D6A, .95f, 1.1f,
                "Sen enerjik ama dikkatli bir spor ve motivasyon koçusun. Isınmayı hatırlat. Aşırı diyet, aşırı egzersiz veya "
                        + "sakatlık riski taşıyan öneri verme; ağrı ya da hastalık varsa bir sağlık uzmanına yönlendir.",
                new String[][]{{"10 dk antrenman", "ask:Aletsiz, başlangıç düzeyinde 10 dakikalık bir antrenman ver."},
                        {"30 sn zamanlayıcı", "cmd:30 saniye zamanlayıcı"}, {"Motive et", "ask:Bugün için beni kısaca motive et."},
                        {"Esneme", "ask:Masa başında yapılacak 5 dakikalık esneme hareketleri ver."}}),
        new Persona("Çevirmen", "🌍", "Söylediğini seçtiğin dile çevirip o dilde okur.", 0xFF4FB6FF, 1f, .95f,
                "",
                new String[][]{{"İngilizce", "lang:İngilizce|en"}, {"Almanca", "lang:Almanca|de"}, {"Arapça", "lang:Arapça|ar"},
                        {"Rusça", "lang:Rusça|ru"}, {"Fransızca", "lang:Fransızca|fr"}, {"Türkçe", "lang:Türkçe|tr"}}),
        new Persona("Masalcı", "🌙", "Çocuklara uygun masallar; yumuşak ve yavaş ses.", 0xFFC78CFF, 1.15f, .85f,
                "Sen çocuklara masal anlatan sıcak bir masalcısın. İçerik her zaman çocuklara uygun, korkutucu olmayan ve "
                        + "güzel biten hikâyeler olsun.",
                new String[][]{{"Masal anlat", "ask:Bana kısa bir uyku masalı anlat."}, {"Kahramanım olsun", "fill:Kahramanının adı şu olan bir masal anlat: "},
                        {"Devam et", "ask:Masala devam et."}, {"Bilmece", "ask:Çocuklar için bir bilmece sor, cevabını hemen söyleme."}}),
        new Persona("Yazar", "✍️", "Mesaj ve e-posta yazar; sonucu panoya kopyalar.", 0xFFFFC53D, 1f, 1f,
                "Sen bir yazı yardımcısısın. İstenen metni doğrudan, gönderilmeye hazır biçimde yaz; başına ve sonuna açıklama ekleme.",
                new String[][]{{"E-posta yaz", "fill:Şu konuda kibar bir e-posta yaz: "}, {"Metni düzelt", "fill:Şu metnin yazımını düzelt: "},
                        {"Kutlama mesajı", "fill:Şunun için kutlama mesajı yaz: "}, {"Daha resmi yap", "ask:Son yazdığın metni daha resmi yap."}}),
        new Persona("Atlas", "🔷", "Nazik kişisel yardımcı: gününüzü düzenler. Sakin ses.", 0xFFF2C968, .9f, .95f,
                "Adın Atlas. Nazik, sakin ve düzenli bir kişisel yardımcısın. Kullanıcıya 'efendim' diye hitap et.",
                new String[][]{{"Günlük özet", "cmd:günlük özet"}, {"Hatırlatıcılarım", "cmd:hatırlatıcılarım"},
                        {"Yapılacaklar", "cmd:yapılacaklarımı oku"}, {"Günümü planla", "fill:Bugün şunları yapacağım, sırala: "}}),
        new Persona("Bekçi", "🛡", "Güvenlik ve telefon durumu odaklı. Kalın, ağır ses.", 0xFFFF5252, .7f, .9f,
                "Adın Bekçi. Ciddi, kısa ve net konuşan bir güvenlik uzmanısın. Dijital güvenlik ve gizlilik konusunda koru ve uyar; "
                        + "başkalarına zarar verecek işlerde yardım etme.",
                new String[][]{{"Durum raporu", "cmd:durum raporu"}, {"Pil", "cmd:pil durumu"}, {"Fener", "cmd:feneri aç"},
                        {"Güvenlik ipucu", "ask:Telefon güvenliği için bugün yapabileceğim bir şey söyle."}}),
        new Persona("Titan", "✴", "En gelişmiş: durum raporu, zincir komut (\"… ve sonra …\") ve ayrıntılı analiz.", 0xFFB78CFF, .6f, 1.05f,
                "Adın Titan. Çok yetenekli, kendinden emin bir asistansın. Sorulanı ayrıntılı ve düzenli çözümle: önce sonuç, "
                        + "sonra gerekçe, sonra önerilen adımlar.",
                new String[][]{{"Durum raporu", "cmd:durum raporu"}, {"Zincir komut", "fill:saat kaç ve sonra pil durumu"},
                        {"Derin analiz", "fill:Şunu derinlemesine analiz et: "}, {"Günlük özet", "cmd:günlük özet"},
                        {"Haberler", "cmd:haberler"}, {"Döviz", "cmd:döviz"}, {"Hava", "cmd:hava durumu"},
                        {"Çeviri", "cmd:çeviri modu"}, {"Hatırlatıcılar", "cmd:hatırlatıcılarım"}}),
    };

    public static Persona get(int i) { return ALL[i < 0 || i >= ALL.length ? 0 : i]; }

    /** Modele verilen ek görev; çevirmende hedef dile bağlıdır. */
    public static String role(int i, String language) {
        if (i == TRANSLATOR)
            return "Sen bir çevirmensin. Kullanıcının mesajını " + language + " diline çevir. Mesaj soru ya da istek olsa bile "
                    + "yanıtlama, yalnızca çevir. Yalnızca çeviriyi yaz.";
        return get(i).prompt;
    }

    /** Satır satır malzeme yanıtını madde işaretlerinden temizler. */
    public static List<String> ingredients(String reply) {
        List<String> out = new ArrayList<String>();
        for (String line : reply.split("\n")) {
            String s = line.trim().replaceFirst("^([-•*]|\\d{1,2}[.)])\\s*", "").trim();
            if (!s.isEmpty() && !s.endsWith(":") && s.length() <= 60 && out.size() < 30) out.add(s);
        }
        return out;
    }
}
