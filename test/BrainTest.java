import com.volkanyildiz.asistan.Brain;
public class BrainTest {
    static void eq(String in, Brain.Type t, String text) {
        Brain.Reply r = Brain.handle(in);
        if (r.type != t || (text != null && !r.text.equals(text))) throw new AssertionError(in + " -> " + r.type + " '" + r.text + "'");
    }
    public static void main(String[] a) throws Exception {
        eq("Kurucun kim?", Brain.Type.SAY, "Kurucum Volkan Yıldız.");
        eq("Saat kaç", Brain.Type.TIME, null);
        eq("Bugünün tarihi ne", Brain.Type.DATE, null);
        eq("alarm kur 7 30", Brain.Type.ALARM, null);
        Brain.Reply r = Brain.handle("saat 07.30'a alarm kur");
        if (r.hour != 7 || r.minute != 30) throw new AssertionError("alarm time");
        eq("alarm kur 25", Brain.Type.SAY, null);
        eq("YouTube müzik aç", Brain.Type.YOUTUBE, "müzik");
        eq("harita Kadıköy", Brain.Type.MAPS, "kadıköy");
        eq("hava durumu ara", Brain.Type.SEARCH, "hava durumu");
        eq("Merhaba", Brain.Type.SMALLTALK, null);
        eq("Ankara nüfusu", Brain.Type.AI, "Ankara nüfusu");
        eq("Alarm sistemi nasıl çalışır?", Brain.Type.AI, null);
        eq("nasılsın", Brain.Type.SMALLTALK, null);
        eq("Spotify aç", Brain.Type.APP, "spotify");
        eq("", Brain.Type.SAY, null);
        eq("5 artı 3", Brain.Type.SAY, "Sonuç 8");
        eq("10 / 4 kaç eder", Brain.Type.SAY, "Sonuç 2,5");
        eq("7 bölü 0", Brain.Type.SAY, "Sıfıra bölünemez.");
        eq("not al süt al", Brain.Type.NOTE_ADD, "süt al");
        eq("notlarım", Brain.Type.NOTE_LIST, null);
        eq("notları sil", Brain.Type.NOTE_CLEAR, null);
        eq("5 dakika zamanlayıcı", Brain.Type.TIMER, null);
        if (Brain.handle("5 dakika zamanlayıcı").hour != 300) throw new AssertionError("timer");
        eq("feneri aç", Brain.Type.TORCH_ON, null);
        eq("el fenerini kapat", Brain.Type.TORCH_OFF, null);
        eq("feneri kapat", Brain.Type.TORCH_OFF, null);
        eq("fenerbahçe maçı", Brain.Type.AI, null);
        eq("pilav tarifi", Brain.Type.AI, null);
        eq("0555 123 45 67 ara", Brain.Type.DIAL, "05551234567");
        eq("güneş sistemi", Brain.Type.SIM, null);
        eq("hava durumu", Brain.Type.WEATHER, "");
        eq("Ankara'da hava nasıl?", Brain.Type.WEATHER, "ankara");
        eq("yarın İzmir hava durumu", Brain.Type.WEATHER, "izmir");
        if (Brain.handle("yarın hava nasıl").hour != 2) throw new AssertionError("yarın");
        eq("yağmur yağacak mı", Brain.Type.WEATHER, "");
        eq("su kaç derecede kaynar", Brain.Type.AI, null);
        eq("temayı mavi yap", Brain.Type.THEME, null);
        eq("sesi aç", Brain.Type.VOLUME, null);
        eq("günaydın", Brain.Type.BRIEF, null);
        eq("saat 18:00 ilaç hatırlat", Brain.Type.REMIND, "ilaç");
        eq("sus", Brain.Type.STOP, null);
        eq("sonraki şarkı", Brain.Type.MEDIA, null);
        eq("güncelleme var mı", Brain.Type.UPDATE, null);
        eq("neredeyim", Brain.Type.LOCATION, null);
        eq("konumumu belirle", Brain.Type.LOCATION, null);
        eq("konum", Brain.Type.LOCATION, null);
        if (Brain.handle("konumumu paylaş").hour != 1) throw new AssertionError("paylaş");
        if (Brain.handle("konumum nedir").hour != 0) throw new AssertionError("göster");
        eq("en yakın eczane", Brain.Type.MAPS, "en yakın eczane");
        eq("konuşma nasıl yapılır", Brain.Type.AI, null);
        eq("Ahmet'i ara", Brain.Type.CALL_CONTACT, "ahmet");
        eq("Ayşe'yi ara", Brain.Type.CALL_CONTACT, "ayşe");
        eq("Ahmet'e mesaj yaz geliyorum", Brain.Type.MESSAGE, "ahmet\ngeliyorum");
        eq("bugün ne var", Brain.Type.AGENDA, null);
        eq("takvime yarın 15:00 toplantı ekle", Brain.Type.ADD_EVENT, "1toplantı");
        for (String s : new String[]{"geçmiş zaman nedir", "programım çalışmıyor", "takvim yaprağı nasıl yapılır"}) {
            Brain.Type t = Brain.handle(s).type;
            if (t == Brain.Type.HISTORY || t == Brain.Type.AGENDA) throw new AssertionError(s + " " + t);
        }
        eq("sohbet geçmişi", Brain.Type.HISTORY, null);
        if (!"saat kaç".equals(com.volkanyildiz.asistan.Wake.command("Hey Yıldız, saat kaç"))) throw new AssertionError("wake");
        if (!"".equals(com.volkanyildiz.asistan.Wake.command("hey yıldız"))) throw new AssertionError("wake boş");
        if (com.volkanyildiz.asistan.Wake.command("bu gece yıldız çok") != null) throw new AssertionError("wake yanlış");
        if (com.volkanyildiz.asistan.English.match("What time is it?") != com.volkanyildiz.asistan.English.Type.TIME) throw new AssertionError("en");
        if (com.volkanyildiz.asistan.English.match("turn off the flashlight") != com.volkanyildiz.asistan.English.Type.TORCH_OFF) throw new AssertionError("en torch");
        if (com.volkanyildiz.asistan.English.match("tell me a story") != com.volkanyildiz.asistan.English.Type.AI) throw new AssertionError("en ai");
        java.io.File f = java.io.File.createTempFile("hist", ".txt");
        com.volkanyildiz.asistan.History.add(f, "Siz: İlk\nsatır \\ n");
        com.volkanyildiz.asistan.History.add(f, "Asistan: ikinci");
        if (com.volkanyildiz.asistan.History.search(f, "").size() != 2 || !com.volkanyildiz.asistan.History.search(f, "ilk").get(0).contains("İlk\nsatır \\ n")) throw new AssertionError("geçmiş");
        long m = 60000L;
        int[] k = com.volkanyildiz.asistan.History.conversation(new long[]{0, m, 100 * m, 101 * m, 131 * m, 200 * m}, 3);
        if (k[0] != 2 || k[1] != 4) throw new AssertionError("konuşma sınırı");
        f.delete();
        System.out.println("tüm testler geçti");
    }
}
