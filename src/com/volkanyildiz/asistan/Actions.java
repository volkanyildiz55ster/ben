package com.volkanyildiz.asistan;

import java.text.SimpleDateFormat;
import java.util.Arrays;
import java.util.Date;
import java.util.Locale;
import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;

/**
 * Gemini'nin serbest cümleden seçebileceği eylemler. Model yalnızca buradaki adları ve parametreleri önerir;
 * her değer burada denetlenir, eylemi uygulama çalıştırır. Android'e bağımlı değildir, ayrı test edilir.
 */
public final class Actions {
    /** Çözülmüş eylem: reply, reminder, home ve pc alanlarından yalnızca biri doludur; problem doluysa hiçbiri. */
    public static final class Call {
        public Brain.Reply reply;
        public ReminderParser.Result reminder;
        /** "salon ışığı aç" biçiminde ev komutu; cihaz telefondaki listeden bulunur. */
        public String home;
        public PcLink.Command pc;
        /** Takvim etkinliğinin başlangıcı; verilmediyse -1. */
        public long when = -1;
        /** Doluysa eylem, kullanıcı bu soruyu onaylamadan çalıştırılmaz. */
        public String confirm;
        public String problem;
    }

    private static final Locale TR = new Locale("tr", "TR");
    private static final String TIME_FORMAT = "yyyy-MM-dd HH:mm";
    private static final String[] WEATHER = {"simdi", "saatlik", "gunluk", "ayrinti"};
    private static final String[] THEMES = {"yesil", "mavi", "mor", "altin", "acik"};
    private static final String[] MEDIA = {"duraklat", "oynat", "sonraki", "onceki"};
    private static final String[] SIMS = {"havai_fisek", "gunes_sistemi", "yercekimi", "kar"};
    private static final String[] MONEY = {"usd", "eur", "gbp", "gold", "all"};
    private static final String[] PERSONAS = {"yildiz", "ogretmen", "sef", "koc", "cevirmen", "masalci", "yazar", "atlas", "bekci", "titan"};
    private static final String[] DAYS = {"bugun", "yarin"};
    private static final String[] SPANS = {"bu_ay", "bugun", "gecen_ay"};
    private static final String[] PC = {"kilitle", "ac", "kopyala", "dene"};

    /** Eylemlerle birlikte giden yönerge. Göreli zamanlar ("yarın") şimdiki zamana göre çözülür. */
    public static String instruction(long now) {
        return "Şu an: " + new SimpleDateFormat(TIME_FORMAT + " EEEE", TR).format(new Date(now)) + ". "
                + "Telefonda işlem yapabilen araçların var. Kullanıcı bir işin yapılmasını istiyorsa en uygun aracı çağır; yaptığını "
                + "yazıyla söyleme, yalnızca aracı çağır. Bilgi soruyor, sohbet ediyor ya da bir şeyin nasıl yapıldığını soruyorsa araç "
                + "çağırma, normal yanıt ver. Gerekli bir bilgi eksikse uydurma, kısa bir soru sor. Her yanıtta en çok bir araç çağır. "
                + "Uygun araç yoksa bunu yapamadığını söyle; yapmış gibi davranma. Onayı uygulama kendisi alır, sen ayrıca onay isteme.";
    }

    /** Gemini "tools" alanı. Ev ve bilgisayar eylemleri yalnızca ayarlıysa bildirilir. */
    public static JSONArray tools(boolean home, boolean pc) throws JSONException {
        JSONArray f = new JSONArray();
        add(f, "saati_soyle", "Şu anki saati söyler.");
        add(f, "tarihi_soyle", "Bugünün tarihini söyler.");
        add(f, "pil_durumu", "Telefonun pil yüzdesini söyler.");
        add(f, "alarm_kur", "Belirli bir saate alarm kurar (uyandırma dahil).",
                "saat*", integer("0-23 arası saat"), "dakika", integer("0-59 arası dakika"));
        add(f, "zamanlayici_kur", "Geri sayım başlatır.", "saniye*", integer("Toplam süre, saniye; en çok 86400"));
        add(f, "hatirlatici_kur", "Belirli bir zamanda bir şeyi hatırlatır.",
                "metin*", text("Hatırlatılacak konu, kısa"), "zaman*", text("İlk hatırlatma, " + TIME_FORMAT + " biçiminde"),
                "gunler", new JSONObject().put("type", "array").put("items", new JSONObject().put("type", "integer"))
                        .put("description", "Haftalık tekrar günleri, 1=Pazartesi 7=Pazar; tekrar yoksa verme"));
        add(f, "hatirlaticilari_goster", "Kurulu hatırlatıcıları okur ve listesini açar.");
        add(f, "takvime_ekle", "Takvim uygulamasında yeni etkinlik taslağı açar.",
                "baslik*", text("Etkinlik adı"), "zaman", text("Başlangıç, " + TIME_FORMAT + " biçiminde"));
        add(f, "takvimi_oku", "Bugünkü ya da yarınki takvim etkinliklerini okur.", "gun", choice("Hangi gün", DAYS));
        add(f, "gunluk_ozet", "Hava, takvim ve yapılacaklarla günlük özet verir.");
        add(f, "fener", "El fenerini açar veya kapatır.", "acik*", bool("Açmak için true, kapatmak için false"));
        add(f, "ses_ayarla", "Telefonun müzik sesini bir kademe değiştirir.", "yon*", choice("Açmak ya da kısmak", "ac", "kis"));
        add(f, "konusma_hizi", "Asistanın konuşma hızını değiştirir.", "yon*", choice("Yeni hız", "hizli", "yavas"));
        add(f, "muzik", "Çalan müziği denetler.", "islem*", choice("Müzik işlemi", MEDIA));
        add(f, "kamera_ac", "Fotoğraf çekmek için kamerayı açar.");
        add(f, "belge_tara", "Kamerayla belge tarayıp yazısını çıkarır.");
        add(f, "ses_kaydi", "Ses ya da toplantı kaydı ekranını açar.");
        add(f, "kisi_ara", "Rehberdeki bir kişiyi telefonla arama ekranını açar.", "kisi*", text("Rehberdeki ad, eksiz (\"Ahmet'i\" yerine \"Ahmet\")"));
        add(f, "numara_ara", "Verilen telefon numarası için arama ekranını açar.", "numara*", text("Kullanıcının söylediği numara"));
        add(f, "mesaj_hazirla", "Rehberdeki bir kişiye SMS taslağı hazırlar.",
                "kisi*", text("Rehberdeki ad, eksiz"), "metin*", text("Gönderilecek mesaj, kullanıcının ağzından"));
        add(f, "not_ekle", "Notlara yeni not ekler.", "metin*", text("Not metni"));
        add(f, "notlari_oku", "Kayıtlı notları okur.");
        add(f, "notlar_ekrani", "Notlar ekranını açar.");
        add(f, "notlari_sil", "Bütün notları siler. Yalnızca kullanıcı tüm notların silinmesini isterse.");
        add(f, "yapilacak_ekle", "Yapılacaklar listesine iş ekler.", "metin*", text("Yapılacak iş"));
        add(f, "yapilacaklari_oku", "Yapılacaklar listesini okur.");
        add(f, "alisveris_listesine_ekle", "Alışveriş listesine ürün ekler.", "urun*", text("Eklenecek ürün ya da virgülle ayrılmış ürünler"));
        add(f, "alisveris_listesini_goster", "Alışveriş listesini okur ve açar.");
        add(f, "alisveris_listesini_sil", "Alışveriş listesinin tamamını siler.");
        add(f, "e_posta_ozeti", "Okunmamış e-postaların özetini verir.");
        add(f, "konum", "Kullanıcının bulunduğu yeri gösterir; istenirse başkasıyla paylaşır.", "paylas", bool("Konum paylaşılacaksa true"));
        add(f, "haritada_ara", "Haritada yer ya da yakındaki işletmeleri arar, yol tarifi açar.", "yer*", text("Aranacak yer"));
        add(f, "hava_durumu", "Hava durumu ekranını açar.",
                "sehir", text("Şehir adı, eksiz; kullanıcının kendi konumu için verme"), "bolum", choice("Gösterilecek bölüm", WEATHER));
        add(f, "internette_ara", "Tarayıcıda Google araması açar. Yalnızca kullanıcı internette aramayı isterse.", "sorgu*", text("Arama sözleri"));
        add(f, "youtube_ara", "YouTube'da video ya da müzik arar.", "sorgu", text("Arama sözleri; yalnızca açmak için verme"));
        add(f, "uygulama_ac", "Telefonda yüklü bir uygulamayı açar.", "ad*", text("Uygulamanın telefonda görünen adı"));
        add(f, "haberler", "Güncel haber başlıklarını okur.");
        add(f, "doviz_kuru", "Güncel döviz veya gram altın kurunu söyler.",
                "birim*", choice("Para birimi; hepsi için all", MONEY), "miktar", new JSONObject().put("type", "number").put("description", "Çevrilecek miktar"));
        add(f, "namaz_vakitleri", "Namaz, iftar ve sahur vakitlerini söyler.");
        add(f, "ceviri_modu", "İki dilli konuşma çevirisi ekranını açar.", "dil", text("Karşı tarafın dili, örneğin Almanca"));
        add(f, "sohbet_modu", "Kesintisiz sesli sohbeti başlatır.");
        add(f, "sohbet_gecmisi", "Eski sohbetlerin ekranını açar.");
        add(f, "son_yaniti_tekrarla", "Asistanın son yanıtını yeniden okur.");
        add(f, "konusmayi_durdur", "Asistanın sesli okumasını durdurur.");
        add(f, "asistan_modeli", "Asistanın kişiliğini değiştirir; model verilmezse seçim ekranını açar.", "model", choice("Kişilik", PERSONAS));
        add(f, "tema_degistir", "Uygulamanın renk temasını değiştirir; tema verilmezse seçim ekranını açar.", "tema", choice("Renk", THEMES));
        add(f, "duvar_kagidi", "Canlı duvar kâğıdı ayarını açar.");
        add(f, "simulasyon", "Ekranda görsel gösteri başlatır.", "tur", choice("Gösteri türü", SIMS));
        add(f, "durum_raporu", "Pil, hava, hatırlatıcı ve iş sayısıyla telefon durum raporu verir.");
        add(f, "guncelleme_denetle", "Bu asistanın yeni sürümü olup olmadığına bakar.");
        add(f, "harcama_ekle", "Yapılan bir harcamayı kaydeder.", "tutar*", new JSONObject().put("type", "number").put("description", "Lira olarak tutar"),
                "aciklama*", text("Neye harcandığı, kısa; örneğin market"));
        add(f, "harcama_ozeti", "Kayıtlı harcamaların toplamını söyler.", "donem", choice("Dönem", SPANS));
        add(f, "takip_ekle", "Her gün aynı saatte sorulan ilaç ya da alışkanlık takibi kurar.", "ad*", text("İlaç ya da alışkanlık adı"),
                "saat*", integer("0-23 arası saat"), "dakika", integer("0-59 arası dakika"));
        add(f, "takip_yapildi", "Takip edilen ilaç ya da alışkanlığı bugün yapıldı diye işaretler.", "ad*", text("İlaç ya da alışkanlık adı"));
        add(f, "takip_listesi", "İlaç ve alışkanlık takibi ekranını açar.");
        add(f, "son_depremler", "AFAD'ın son deprem listesini söyler.");
        add(f, "nobetci_eczane", "Nöbetçi eczane bulma seçeneklerini açar.");
        add(f, "odak_baslat", "Odaklanma sayacını başlatır.", "dakika", integer("Çalışma süresi, 1-180; söylenmediyse verme"));
        add(f, "odak_durdur", "Odaklanma sayacını durdurur.");
        add(f, "rutin_calistir", "Kullanıcının kurduğu rutini çalıştırır; ad verilmezse rutinler ekranını açar.", "ad", text("Rutinin adı"));
        if (home) add(f, "akilli_ev", "Evdeki bir akıllı cihazı açar veya kapatır (ışık, priz, klima, kilit, perde).",
                "cihaz*", text("Kullanıcının söylediği cihaz adı, eksiz; örneğin salon ışığı"), "acik*", bool("Açmak için true, kapatmak ya da kilitlemek için false"));
        if (pc) add(f, "bilgisayar", "Eşleştirilmiş bilgisayarda işlem yapar.",
                "islem*", choice("İşlem", PC), "deger", text("ac için site adresi, kopyala için metin"));
        return new JSONArray().put(new JSONObject().put("functionDeclarations", f));
    }

    /** Modelin seçtiği eylemi denetleyip uygulamanın çalıştırabileceği biçime çevirir. */
    public static Call resolve(String name, JSONObject args, long now) {
        Call c = new Call();
        try { fill(c, name == null ? "" : name, args == null ? new JSONObject() : args, now); }
        catch (Invalid e) {
            c = new Call();
            c.problem = e.getMessage();
        }
        return c;
    }

    private static final class Invalid extends RuntimeException {
        Invalid(String message) { super(message); }
    }

    private static void fill(Call c, String name, JSONObject a, long now) {
        if (name.equals("saati_soyle")) c.reply = act(Brain.Type.TIME, "");
        else if (name.equals("tarihi_soyle")) c.reply = act(Brain.Type.DATE, "");
        else if (name.equals("pil_durumu")) c.reply = act(Brain.Type.BATTERY, "");
        else if (name.equals("alarm_kur")) {
            int hour = number(a, "saat", 0, 23, null, "Alarm saat kaça kurulsun?");
            int minute = number(a, "dakika", 0, 59, 0, "Alarm saat kaça kurulsun?");
            c.reply = new Brain.Reply(Brain.Type.ALARM, "Alarm kuruluyor: " + String.format(Locale.US, "%02d:%02d", hour, minute), hour, minute);
        } else if (name.equals("zamanlayici_kur"))
            c.reply = new Brain.Reply(Brain.Type.TIMER, "Zamanlayıcı başlatılıyor.",
                    number(a, "saniye", 1, 86400, null, "Zamanlayıcı ne kadar sürsün? En çok 24 saat olabilir."), 0);
        else if (name.equals("hatirlatici_kur")) reminder(c, a, now);
        else if (name.equals("hatirlaticilari_goster")) c.reply = act(Brain.Type.REMIND_LIST, "");
        else if (name.equals("takvime_ekle")) {
            c.reply = act(Brain.Type.ADD_EVENT, line(a, "baslik", "Etkinliğin adı ne olsun?"));
            if (!optional(a, "zaman").isEmpty()) c.when = time(optional(a, "zaman"));
        } else if (name.equals("takvimi_oku")) c.reply = num(Brain.Type.AGENDA, pick(a, "gun", 0, DAYS));
        else if (name.equals("gunluk_ozet")) c.reply = act(Brain.Type.BRIEF, "");
        else if (name.equals("fener")) c.reply = act(flag(a, "acik") ? Brain.Type.TORCH_ON : Brain.Type.TORCH_OFF, "");
        else if (name.equals("ses_ayarla")) c.reply = num(Brain.Type.VOLUME, pick(a, "yon", null, "ac", "kis") == 0 ? 1 : -1);
        else if (name.equals("konusma_hizi")) c.reply = num(Brain.Type.RATE, pick(a, "yon", null, "hizli", "yavas") == 0 ? 1 : -1);
        else if (name.equals("muzik")) c.reply = num(Brain.Type.MEDIA, pick(a, "islem", null, MEDIA));
        else if (name.equals("kamera_ac")) c.reply = act(Brain.Type.CAMERA, "");
        else if (name.equals("belge_tara")) c.reply = act(Brain.Type.SCAN, "");
        else if (name.equals("ses_kaydi")) c.reply = act(Brain.Type.RECORD, "");
        else if (name.equals("kisi_ara")) {
            c.reply = act(Brain.Type.CALL_CONTACT, line(a, "kisi", "Kimi aramak istiyorsunuz?"));
            c.confirm = c.reply.text + " aransın mı?";
        } else if (name.equals("numara_ara")) {
            String number = line(a, "numara", "Hangi numarayı aramak istiyorsunuz?").replaceAll("[\\s()-]", "");
            // *#…# gibi operatör kodları kabul edilmez
            if (!number.matches("\\+?\\d{3,15}")) throw new Invalid("Numarayı anlayamadım, rakamlarla söyler misiniz?");
            c.reply = act(Brain.Type.DIAL, number);
            c.confirm = number + " aransın mı?";
        } else if (name.equals("mesaj_hazirla")) {
            String who = line(a, "kisi", "Mesaj kime gidecek?"), body = text(a, "metin", "Mesajda ne yazsın?");
            c.reply = act(Brain.Type.MESSAGE, who + "\n" + body);
            c.confirm = who + " için şu mesaj hazırlansın mı: \"" + body + "\"";
        } else if (name.equals("not_ekle")) c.reply = act(Brain.Type.NOTE_ADD, text(a, "metin", "Nota ne yazayım?"));
        else if (name.equals("notlari_oku")) c.reply = act(Brain.Type.NOTE_LIST, "");
        else if (name.equals("notlar_ekrani")) c.reply = act(Brain.Type.NOTE_OPEN, "");
        else if (name.equals("notlari_sil")) {
            c.reply = act(Brain.Type.NOTE_CLEAR, "");
            c.confirm = "Tüm notlar silinsin mi?";
        } else if (name.equals("yapilacak_ekle")) c.reply = act(Brain.Type.TODO_ADD, line(a, "metin", "Yapılacaklara ne ekleyeyim?"));
        else if (name.equals("yapilacaklari_oku")) c.reply = act(Brain.Type.TODO_LIST, "");
        else if (name.equals("alisveris_listesine_ekle")) c.reply = act(Brain.Type.SHOP_ADD, line(a, "urun", "Listeye ne ekleyeyim?"));
        else if (name.equals("alisveris_listesini_goster")) c.reply = act(Brain.Type.SHOP_LIST, "");
        else if (name.equals("alisveris_listesini_sil")) {
            c.reply = act(Brain.Type.SHOP_CLEAR, "");
            c.confirm = "Alışveriş listesi silinsin mi?";
        } else if (name.equals("e_posta_ozeti")) c.reply = act(Brain.Type.MAIL, "");
        else if (name.equals("konum")) {
            c.reply = num(Brain.Type.LOCATION, a.optBoolean("paylas") ? 1 : 0);
            if (c.reply.hour == 1) c.confirm = "Konumunuz paylaşılsın mı?";
        } else if (name.equals("haritada_ara")) c.reply = act(Brain.Type.MAPS, line(a, "yer", "Haritada nereyi arayayım?"));
        else if (name.equals("hava_durumu"))
            c.reply = num(Brain.Type.WEATHER, optional(a, "sehir").toLowerCase(TR), pick(a, "bolum", 0, WEATHER));
        else if (name.equals("internette_ara")) c.reply = act(Brain.Type.SEARCH, line(a, "sorgu", "İnternette ne arayayım?"));
        else if (name.equals("youtube_ara")) c.reply = act(Brain.Type.YOUTUBE, optional(a, "sorgu"));
        else if (name.equals("uygulama_ac")) c.reply = act(Brain.Type.APP, line(a, "ad", "Hangi uygulamayı açayım?").toLowerCase(TR));
        else if (name.equals("haberler")) c.reply = act(Brain.Type.NEWS, "");
        else if (name.equals("doviz_kuru")) {
            double amount = a.optDouble("miktar", 1);
            if (!(amount > 0 && amount < 1e9)) throw new Invalid("Miktarı anlayamadım, yeniden söyler misiniz?");
            c.reply = act(Brain.Type.MONEY, MONEY[pick(a, "birim", null, MONEY)] + " "
                    + new java.math.BigDecimal(String.valueOf(amount)).stripTrailingZeros().toPlainString());
        } else if (name.equals("namaz_vakitleri")) c.reply = act(Brain.Type.PRAYER, "");
        else if (name.equals("ceviri_modu")) c.reply = act(Brain.Type.TRANSLATE, optional(a, "dil").toLowerCase(TR));
        else if (name.equals("sohbet_modu")) c.reply = act(Brain.Type.TALK, "");
        else if (name.equals("sohbet_gecmisi")) c.reply = act(Brain.Type.HISTORY, "");
        else if (name.equals("son_yaniti_tekrarla")) c.reply = act(Brain.Type.REPEAT, "");
        else if (name.equals("konusmayi_durdur")) c.reply = act(Brain.Type.STOP, "");
        else if (name.equals("asistan_modeli")) c.reply = num(Brain.Type.PERSONA, pick(a, "model", -1, PERSONAS));
        else if (name.equals("tema_degistir")) c.reply = num(Brain.Type.THEME, pick(a, "tema", -1, THEMES));
        else if (name.equals("duvar_kagidi")) c.reply = act(Brain.Type.WALLPAPER, "");
        else if (name.equals("simulasyon")) c.reply = num(Brain.Type.SIM, "Gösteri başlıyor.", pick(a, "tur", 0, SIMS));
        else if (name.equals("durum_raporu")) c.reply = act(Brain.Type.REPORT, "");
        else if (name.equals("guncelleme_denetle")) c.reply = act(Brain.Type.UPDATE, "");
        else if (name.equals("harcama_ekle")) {
            double lira = a.optDouble("tutar", 0);
            if (!(lira > 0 && lira < 1e8)) throw new Invalid("Ne kadar harcadınız?");
            c.reply = act(Brain.Type.SPEND, line(a, "aciklama", "Bunu neye harcadınız?") + " " + new java.math.BigDecimal(String.valueOf(lira))
                    .setScale(2, java.math.RoundingMode.HALF_UP).toPlainString().replace('.', ',') + " lira");
        } else if (name.equals("harcama_ozeti")) c.reply = num(Brain.Type.SPEND_LIST, pick(a, "donem", 0, SPANS));
        else if (name.equals("takip_ekle"))
            c.reply = new Brain.Reply(Brain.Type.HABIT_ADD, line(a, "ad", "Neyi takip edeyim?"), number(a, "saat", 0, 23, null, "Her gün saat kaçta sorayım?"),
                    number(a, "dakika", 0, 59, 0, "Her gün saat kaçta sorayım?"));
        else if (name.equals("takip_yapildi")) c.reply = act(Brain.Type.HABIT_DONE, line(a, "ad", "Hangisini işaretleyeyim?"));
        else if (name.equals("takip_listesi")) c.reply = act(Brain.Type.HABIT_LIST, "");
        else if (name.equals("son_depremler")) c.reply = act(Brain.Type.QUAKE, "");
        else if (name.equals("nobetci_eczane")) c.reply = act(Brain.Type.PHARMACY, "");
        else if (name.equals("odak_baslat")) c.reply = num(Brain.Type.FOCUS, number(a, "dakika", 1, 180, 0, "Kaç dakika odaklanalım? En çok 180 olabilir."));
        else if (name.equals("odak_durdur")) c.reply = act(Brain.Type.FOCUS_STOP, "");
        else if (name.equals("rutin_calistir")) c.reply = act(Brain.Type.ROUTINE, optional(a, "ad"));
        else if (name.equals("akilli_ev")) c.home = line(a, "cihaz", "Hangi cihazı?") + (flag(a, "acik") ? " aç" : " kapat");
        else if (name.equals("bilgisayar")) computer(c, a);
        else throw new Invalid("Bunu yapacak bir komutum yok.");
    }

    /** Geçmiş ya da okunamayan zaman, reminder.question alanında soru olarak döner. */
    private static void reminder(Call c, JSONObject a, long now) {
        try {
            c.reminder = ReminderParser.fromAi(new JSONObject().put("eminim", true).put("metin", line(a, "metin", "Neyi hatırlatayım?"))
                    .put("zaman", optional(a, "zaman")).put("gunler", a.optJSONArray("gunler")).toString(), now);
        } catch (JSONException e) { throw new Invalid("Hatırlatıcıyı anlayamadım, yeniden söyler misiniz?"); }
    }

    private static void computer(Call c, JSONObject a) {
        int what = pick(a, "islem", null, PC);
        if (what == 0) c.pc = new PcLink.Command("lock", "");
        else if (what == 3) c.pc = new PcLink.Command("ping", "");
        else if (what == 2) c.pc = new PcLink.Command("copy", text(a, "deger", "Bilgisayara ne kopyalayayım?"));
        else {
            // Adres, sesli komutla aynı kalıptan geçer: yalnızca https site adresi
            String site = line(a, "deger", "Hangi siteyi açayım?").replaceFirst("(?i)^https?://", "");
            c.pc = PcLink.match("bilgisayarda " + site + " aç");
            if (c.pc == null || !c.pc.action.equals("open")) throw new Invalid("Site adresini anlayamadım.");
        }
    }

    private static long time(String s) {
        SimpleDateFormat format = new SimpleDateFormat(TIME_FORMAT, Locale.US);
        format.setLenient(false);
        try { return format.parse(s.trim()).getTime(); }
        catch (java.text.ParseException e) { throw new Invalid("Etkinliğin gününü ve saatini anlayamadım, yeniden söyler misiniz?"); }
    }

    private static Brain.Reply act(Brain.Type t, String s) { return new Brain.Reply(t, s, 0, 0); }
    private static Brain.Reply num(Brain.Type t, int n) { return num(t, "", n); }
    private static Brain.Reply num(Brain.Type t, String s, int n) { return new Brain.Reply(t, s, n, 0); }

    private static String optional(JSONObject a, String key) { return a.isNull(key) ? "" : a.optString(key, "").trim(); }

    /** Zorunlu metin; boşsa kullanıcıya question sorulur. */
    private static String text(JSONObject a, String key, String question) {
        String s = optional(a, key);
        if (s.isEmpty()) throw new Invalid(question);
        return s.length() > 1000 ? s.substring(0, 1000) : s;
    }

    private static String line(JSONObject a, String key, String question) { return text(a, key, question).replaceAll("\\s+", " "); }

    /** fallback null ise değer zorunludur. */
    private static int number(JSONObject a, String key, int min, int max, Integer fallback, String question) {
        if (a.isNull(key) && fallback != null) return fallback;
        double d = a.optDouble(key, Double.NaN);
        if (!(d >= min && d <= max) || d != Math.floor(d)) throw new Invalid(question);
        return (int) d;
    }

    private static int pick(JSONObject a, String key, Integer fallback, String... values) {
        if (a.isNull(key) && fallback != null) return fallback;
        int at = Arrays.asList(values).indexOf(a.optString(key, ""));
        if (at < 0) throw new Invalid("Bunu tam anlayamadım, biraz daha açık söyler misiniz?");
        return at;
    }

    private static boolean flag(JSONObject a, String key) {
        String s = optional(a, key);
        if (!s.equals("true") && !s.equals("false")) throw new Invalid("Açayım mı, kapatayım mı?");
        return s.equals("true");
    }

    private static JSONObject text(String description) throws JSONException { return new JSONObject().put("type", "string").put("description", description); }
    private static JSONObject integer(String description) throws JSONException { return new JSONObject().put("type", "integer").put("description", description); }
    private static JSONObject bool(String description) throws JSONException { return new JSONObject().put("type", "boolean").put("description", description); }
    private static JSONObject choice(String description, String... values) throws JSONException {
        return text(description).put("enum", new JSONArray(Arrays.asList(values)));
    }

    /** params: ad, şema çiftleri; sonu "*" olan ad zorunludur. */
    private static void add(JSONArray out, String name, String description, Object... params) throws JSONException {
        JSONObject f = new JSONObject().put("name", name).put("description", description);
        if (params.length > 0) {
            JSONObject properties = new JSONObject();
            JSONArray required = new JSONArray();
            for (int i = 0; i < params.length; i += 2) {
                String key = (String) params[i];
                if (key.endsWith("*")) required.put(key = key.substring(0, key.length() - 1));
                properties.put(key, params[i + 1]);
            }
            JSONObject schema = new JSONObject().put("type", "object").put("properties", properties);
            if (required.length() > 0) schema.put("required", required);
            f.put("parameters", schema);
        }
        out.put(f);
    }
}
