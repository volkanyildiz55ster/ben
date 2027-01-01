package com.volkanyildiz.asistan;

import java.util.Arrays;
import java.util.HashSet;
import java.util.Locale;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/** Komut çözümleme: Android'e bağımlı değildir, ayrı test edilir. */
public final class Brain {
    public enum Type { SAY, TIME, DATE, YOUTUBE, MAPS, SEARCH, ALARM, TIMER, TORCH_ON, TORCH_OFF, DIAL, CAMERA, BATTERY,
        NOTE_ADD, NOTE_LIST, NOTE_CLEAR, NOTE_OPEN, TODO_ADD, TODO_LIST, SIM, UPDATE, APP, AI, LOCATION, WEATHER, THEME, VOLUME, RATE, STOP, REPEAT,
        MEDIA, BRIEF, REMIND, REMIND_LIST, MAIL, TRANSLATE, AGENDA, ADD_EVENT, CALL_CONTACT, MESSAGE, HISTORY,
        MONEY, PRAYER, NEWS, SHOP_ADD, SHOP_LIST, SHOP_CLEAR, TALK, RECORD, SCAN, WALLPAPER, PERSONA, REPORT, SMALLTALK,
        SPEND, SPEND_LIST, HABIT_ADD, HABIT_DONE, HABIT_LIST, QUAKE, PHARMACY, FOCUS, FOCUS_STOP, ROUTINE }

    public static final class Reply {
        public final Type type;
        public final String text;
        public final int hour, minute;
        /** İstek anlaşıldı ama saat ya da süre okunamadı; text kullanıcıya gösterilecek örnektir. */
        public boolean unclear;
        Reply(Type type, String text, int hour, int minute) {
            this.type = type; this.text = text; this.hour = hour; this.minute = minute;
        }
    }

    private static final Pattern CLOCK = Pattern.compile("(\\d{1,2})(?:[:. ](\\d{2}))?");
    private static final Pattern CALC = Pattern.compile(
            "^(-?\\d+(?:[.,]\\d+)?)\\s*(\\+|artı|-|eksi|\\*|x|çarpı|/|bölü)\\s*(-?\\d+(?:[.,]\\d+)?)(\\s*(kaç( eder)?|eder))?$");
    private static final Pattern DURATION = Pattern.compile("(\\d{1,4})\\s*(saniye|dakika|saat)");
    private static final Set<String> WEATHER_WORDS = new HashSet<String>(Arrays.asList(("hava havalar durumu durumunu nasıl kaç derece "
            + "bugün yarın haftalık saatlik günlük hafta göster söyle aç de da mi mı mu mü yağmur yağacak yağar için sıcaklık nem rüzgar "
            + "uv gün doğumu batımı olacak şimdi şu an bu tahmini raporu peki acaba nedir").split(" ")));

    private static Reply say(String s) { return new Reply(Type.SAY, s, 0, 0); }
    private static Reply unclear(String s) { Reply r = say(s); r.unclear = true; return r; }
    private static Reply act(Type t, String s) { return new Reply(t, s, 0, 0); }
    private static Reply num(Type t, int n) { return new Reply(t, "", n, 0); }

    private static boolean has(String c, String regex) {
        return Pattern.compile("(^|\\s)(" + regex + ")").matcher(c).find();
    }

    private static String calculate(Matcher m) {
        double a = Double.parseDouble(m.group(1).replace(',', '.'));
        double b = Double.parseDouble(m.group(3).replace(',', '.'));
        String op = m.group(2);
        double r;
        if (op.equals("+") || op.equals("artı")) r = a + b;
        else if (op.equals("-") || op.equals("eksi")) r = a - b;
        else if (op.equals("/") || op.equals("bölü")) {
            if (b == 0) return "Sıfıra bölünemez.";
            r = a / b;
        } else r = a * b;
        return "Sonuç " + new java.math.BigDecimal(r).setScale(4, java.math.RoundingMode.HALF_UP)
                .stripTrailingZeros().toPlainString().replace('.', ',');
    }

    private static Reply weather(String c) {
        int tab = has(c, "saatlik|yağmur") ? 1 : has(c, "yarın|haftalık|günlük|hafta") ? 2
                : has(c, "nem|rüzgar|uv|gün (doğumu|batımı)") ? 3 : 0;
        StringBuilder city = new StringBuilder();
        for (String word : c.split("\\s+")) {
            String w = word.replaceAll("['’].*$", "");
            if (w.isEmpty() || WEATHER_WORDS.contains(w)) continue;
            city.append(city.length() == 0 ? "" : " ").append(w);
        }
        return new Reply(Type.WEATHER, city.toString(), tab, 0);
    }

    public static Reply handle(String input) {
        String c = input == null ? "" : input.toLowerCase(new Locale("tr", "TR"))
                .replaceAll("[?!,]", " ").replaceAll("\\.(\\s|$)", " ").trim();
        if (c.isEmpty()) return say("Sizi duyamadım.");
        // Not metni, yazıldığı gibi (büyük harf ve virgülleriyle) saklanır
        Matcher note = Pattern.compile("(?iu)^\\s*not al[\\s:,]+(.+)$").matcher(input);
        if (note.find()) return act(Type.NOTE_ADD, note.group(1).trim());
        if (!c.contains("alışveriş")) {
            // "Listeye ekle: süt" yapılacaklara gider; alışveriş için "alışveriş listesine ekle" denir
            String target = "(?:yapılacaklar(?:a| listesine)|görevlere|listeye|listesine)";
            Matcher todo = Pattern.compile("^" + target + "(?: ekle)?[:\\s]+(.+?)(?: ekle)?$").matcher(c);
            if (todo.find() && c.contains("ekle") && !todo.group(1).equals("ekle")) return act(Type.TODO_ADD, todo.group(1).trim());
            todo = Pattern.compile("^(.+?)(?:['’]?y?[ıiuü])? " + target + " ekle$").matcher(c);
            if (todo.find()) return act(Type.TODO_ADD, todo.group(1).trim());
            if (c.matches("(yapılacaklar(ım|ımı)?|yapılacaklar listesi(ni)?|yapılacaklar listem(i)?|görevlerim(i)?)( neler)?( aç| göster| oku)?"))
                return act(Type.TODO_LIST, "");
        }
        if (c.matches("notlar(ı aç| ekranı(nı aç)?)?|not defteri(ni aç)?|yapılacaklar ekranı(nı aç)?")) return act(Type.NOTE_OPEN, "");
        if (c.matches("(hatırlatıcılar|hatırlatmalar)(ım|ımı|ı)?( neler)?( aç| göster| listele| oku| iptal( et)?| sil)?"))
            return act(Type.REMIND_LIST, "");
        if (has(c, "takip et") && has(c, "her (gün|sabah|akşam|gece|hafta|pazar|salı|çarşamba|perşembe|cuma)")) return new Reply(Type.HABIT_ADD, input.trim(), -1, 0);
        // Zamanı ReminderParser çözer; burada yalnızca hatırlatma isteği olduğu anlaşılır
        if (has(c, "hatırlat") || has(c, "uyar(?=\\s|$)") && c.matches(".*(\\d|sonra|yarın|her ).*")
                || c.matches("her (gün|sabah|akşam|gece|hafta içi|hafta sonu|pazartesi|salı|çarşamba|perşembe|cuma|cumartesi|pazar) .*(\\d['’]?(da|de|ta|te)|saat \\d).*"))
            return act(Type.REMIND, input.trim());
        if (has(c, "harcadım|harcamışım|harcama") && has(c, "ne kadar|kaç (lira|para)")
                || c.matches("((bugünkü|bu ayki|geçen ayki) )?harcama(lar|larım|larımı|ları)?( (özeti|takibi|listesi))?( aç| göster| oku)?"))
            return num(Type.SPEND_LIST, has(c, "bugün") ? 1 : has(c, "geçen ay") ? 2 : 0);
        if (has(c, "harcadım|verdim|ödedim|harcama(lara|larıma)? .*ekle") && !has(c, "kaç|m[iı](?=\\s|$)") && Daily.spend(input) != null) return act(Type.SPEND, input.trim());
        if (c.matches("(alışkanlık(lar|larım|ları)?|ilaç(lar|larım)?|takip)( (takibi|takip|listesi|listem))?( aç| göster)?")) return act(Type.HABIT_LIST, "");
        if (c.matches("deprem(ler|leri)?( aç| göster)?|.*deprem(ler|leri)? .*(oldu|var|liste|göster|nerede).*|.*(son|yakın\\S*) deprem(ler|leri)?( aç| göster)?")
                && !has(c, "nasıl|neden|nedir|ne yap|anlat|açıkla|olursa|internette|google")) return act(Type.QUAKE, "");
        if (has(c, "nöbetçi ecza")) return act(Type.PHARMACY, "");
        if (c.matches("(odak|odağı|odaklanmayı|odak (sayacını|modunu)|pomodoroyu|molayı) (durdur|bitir|kapat|iptal( et)?)")) return act(Type.FOCUS_STOP, "");
        Matcher focus = Pattern.compile("^(?:(\\d{1,3}) (?:dakika|dk) )?(?:odaklan|odak|odaklanma|odak (?:modu(?:nu)?|sayacı(?:nı)?|süresi)|pomodoro)(?: (\\d{1,3}) (?:dakika|dk))?(?: aç| başlat| kur)?$").matcher(c);
        if (focus.find()) {
            String n = focus.group(1) != null ? focus.group(1) : focus.group(2);
            return num(Type.FOCUS, n == null ? 0 : Integer.parseInt(n));
        }
        if (c.matches("rutin(ler|lerim|leri|lerimi)?( aç| göster| düzenle)?")) return act(Type.ROUTINE, "");
        if (c.matches("(okunmamış )?(maillerim|mailler|e-? ?postalarım|e-? ?postalar)(ı|i)?( neler)?( oku| özetle| göster)?|mail(leri|lerimi)? özetle"))
            return act(Type.MAIL, "");
        Matcher translate = Pattern.compile("^(?:(\\S+) )?çeviri modu(?:nu aç)?(?:[:\\s]+(\\S+?))?(?: aç)?$").matcher(c);
        if (translate.find()) {
            String language = translate.group(2) != null && !translate.group(2).equals("aç") ? translate.group(2) : translate.group(1);
            return act(Type.TRANSLATE, language == null ? "" : language);
        }
        if (has(c, "kurucu|seni kim|yapımcı")) return say("Kurucum Volkan Yıldız.");
        Matcher item = Pattern.compile("^(?:alışveriş )?listesine (.+?) ekle$|^(?:alışveriş )?listeye (.+?) ekle$|^(.+?)(?:['’]?y?[ıiuü])? (?:alışveriş )?(?:listeye|listesine) ekle$").matcher(c);
        if (item.find()) return act(Type.SHOP_ADD, item.group(1) != null ? item.group(1) : item.group(2) != null ? item.group(2) : item.group(3));
        if (c.startsWith("alışveriş listesine ") && c.endsWith(" ekle")) return act(Type.SHOP_ADD, c.substring(20, c.length() - 5).trim());
        if (c.matches("(alışveriş )?liste(yi|sini|mi)? (temizle|sil|boşalt)")) return act(Type.SHOP_CLEAR, "");
        if (c.matches("alışveriş( listesi(ni|m)?)?( aç| göster| oku)?|alışveriş listemi (aç|göster|oku)")) return act(Type.SHOP_LIST, "");
        if (has(c, "notlarım|notları (göster|oku)")) return act(Type.NOTE_LIST, "");
        if (has(c, "notları(mı)? sil")) return act(Type.NOTE_CLEAR, "");
        Matcher call = Pattern.compile("^(.+?)['’]y?[ıiuü] ara$").matcher(c);
        if (call.find() && !has(c, "internette|google")) return act(Type.CALL_CONTACT, call.group(1));
        if (c.startsWith("rehberde ") && c.endsWith(" ara")) return act(Type.CALL_CONTACT, c.substring(9, c.length() - 4).trim());
        Matcher msg = Pattern.compile("^(.+?)['’]y?[ae] (mesaj|sms) (yaz|gönder|at)(?:\\s+(.*))?$").matcher(c);
        if (msg.find()) return new Reply(Type.MESSAGE, msg.group(1) + "\n" + (msg.group(4) == null ? "" : msg.group(4)), 0, 0);
        if (has(c, "takvime .*ekle|takvime ekle|etkinlik (ekle|oluştur)")) {
            int hour = -1, minute = 0;
            Matcher m = Pattern.compile("(\\d{1,2})[:.](\\d{2})|saat (\\d{1,2})").matcher(c);
            if (m.find()) {
                hour = Integer.parseInt(m.group(1) != null ? m.group(1) : m.group(3));
                minute = m.group(2) == null ? 0 : Integer.parseInt(m.group(2));
                if (hour > 23 || minute > 59) { hour = -1; minute = 0; }
                else c = c.substring(0, m.start()) + " " + c.substring(m.end());
            }
            boolean tomorrow = has(c, "yarın");
            String title = c.replaceAll("['’][a-zçğıöşü]+|(^|\\s)(takvime|ekle|etkinlik|oluştur|yarın|bugün|saat)(?=\\s|$)", " ")
                    .replaceAll("\\s+", " ").trim();
            return new Reply(Type.ADD_EVENT, (tomorrow ? "1" : "0") + title, hour, minute);
        }
        if (c.matches(".*((bugün|yarın) ne var|takvimim|ajandam|takvim(i)? (göster|aç)|(bugünkü|yarınki) (programım|etkinlikler)).*|takvim|ajanda")) return num(Type.AGENDA, has(c, "yarın") ? 1 : 0);
        if (c.matches("(sohbet )?geçmiş(i|ini|imi)?( aç| göster)?|sohbet geçmişi.*")) return act(Type.HISTORY, "");
        if (c.matches("(sus|sessiz ol|dur|konuşma)")) return act(Type.STOP, "");
        if (has(c, "neredeyim|neredeyiz|konumum(u)?(?=\\s|$)|konum(umu)? (belirle|bul|göster|paylaş|gönder|at)|konum$|bulunduğum (yer|konum)"))
            return num(Type.LOCATION, has(c, "paylaş|gönder|at$") ? 1 : 0);
        if (has(c, "(en )?yakın(ım)?daki|en yakın")) return act(Type.MAPS, c);
        if (!c.endsWith(" ara") && has(c, "hava (durumu|nasıl|kaç)|havalar nasıl|(yarın|haftalık|saatlik) hava|hava$|yağmur yağ|kaç derece$|hava .*kaç derece"))
            return weather(c);
        if (has(c, "tema")) {
            String[] names = {"neon|yeşil|koyu", "mavi", "mor", "altın|sarı", "açık|beyaz"};
            for (int i = 0; i < names.length; i++) if (has(c, names[i])) return num(Type.THEME, i);
            return num(Type.THEME, -1);
        }
        if (has(c, "ses(i)? (aç|yükselt|artır)")) return num(Type.VOLUME, 1);
        if (has(c, "ses(i)? (kıs|azalt|düşür)")) return num(Type.VOLUME, -1);
        if (has(c, "daha hızlı konuş")) return num(Type.RATE, 1);
        if (has(c, "daha yavaş konuş")) return num(Type.RATE, -1);
        if (has(c, "tekrar (et|söyle)")) return act(Type.REPEAT, "");
        if (has(c, "(müziği|şarkıyı) (durdur|duraklat|kapat)")) return num(Type.MEDIA, 0);
        if (has(c, "(müziği|şarkıyı) (başlat|oynat|devam)|müzik çal")) return num(Type.MEDIA, 1);
        if (has(c, "sonraki (şarkı|parça)|şarkıyı (geç|değiştir)")) return num(Type.MEDIA, 2);
        if (has(c, "önceki (şarkı|parça)")) return num(Type.MEDIA, 3);
        if (has(c, "günaydın|günlük özet")) return act(Type.BRIEF, "");
        if (!has(c, "tema|youtube|internette|google|harita|not al") && !c.endsWith(" ara")
                && (has(c, "(döviz|dolar|euro|avro|sterlin|altın)") && has(c, "kaç|kur(u|ları)?(?=\\s|$)|fiyat|ne kadar")
                || c.matches("döviz( kurları)?|dolar|euro"))) {
            String what = has(c, "döviz") ? "all" : has(c, "dolar") ? "usd" : has(c, "euro|avro") ? "eur" : has(c, "sterlin") ? "gbp" : "gold";
            Matcher amount = Pattern.compile("(\\d{1,9}(?:[.,]\\d{1,2})?) (dolar|euro|avro|sterlin|gram)").matcher(c);
            return act(Type.MONEY, what + " " + (amount.find() ? amount.group(1).replace(',', '.') : "1"));
        }
        if (c.matches("(.*\\s)?(namaz|ezan) (vakitleri|vakti|saatleri|saati)( ne( zaman)?| göster| kaçta)?")
                || has(c, "(namaz|ezan|iftar|sahur|imsak|sabah namazı|öğle|ikindi|akşam ezanı|yatsı)") && has(c, "ne zaman|kaçta|vakti|saat kaçta")
                && has(c, "namaz|ezan|iftar|sahur|imsak|ikindi|yatsı")) return act(Type.PRAYER, "");
        if (c.matches("((son|güncel) )?(haberler(i)?|haber başlıkları(nı)?)( oku| göster| aç| ver| neler)?|son dakika( haberleri)?|gündemde (ne|neler) var"))
            return act(Type.NEWS, "");
        if (c.matches("(sistem )?durum raporu( ver| göster)?")) return act(Type.REPORT, "");
        if (c.matches("(asistan )?model(ler|i)?( aç| göster| seç| değiştir)?|asistan (seç|değiştir)")) return num(Type.PERSONA, -1);
        Matcher mode = Pattern.compile("^(yıldız|öğretmen|şef|koç|çevirmen|masalcı|yazar|atlas|bekçi|titan) (modu(na geç|nu aç)?|model(i|ine geç)?)$").matcher(c);
        if (mode.find()) return num(Type.PERSONA,
                Arrays.asList("yıldız", "öğretmen", "şef", "koç", "çevirmen", "masalcı", "yazar", "atlas", "bekçi", "titan").indexOf(mode.group(1)));
        if (c.matches("(sohbet|konuşma) modu(nu)?( aç| başlat)?|kesintisiz sohbet( başlat)?")) return act(Type.TALK, "");
        if (c.matches("(ses|toplantı) kaydı( al| başlat| yap| aç)?|kayıt başlat|toplantıyı kaydet")) return act(Type.RECORD, "");
        if (has(c, "belge tara|belgeyi tara|metni (çıkar|kopyala)|yazıyı kopyala")) return act(Type.SCAN, "");
        if (has(c, "(canlı )?duvar (kağıdı|kâğıdı)")) return act(Type.WALLPAPER, "");
        if (has(c, "nasıl(?!sın)|nedir|neden|niçin|anlat|açıkla")) return act(Type.AI, input.trim());
        Matcher calc = CALC.matcher(c);
        if (calc.find()) return say(calculate(calc));
        if (has(c, "zamanlayıcı|geri sayım|sayaç")) {
            Matcher d = DURATION.matcher(c);
            if (d.find()) {
                int n = Integer.parseInt(d.group(1));
                int sec = d.group(2).equals("saat") ? n * 3600 : d.group(2).equals("dakika") ? n * 60 : n;
                if (sec > 0 && sec <= 86400) return new Reply(Type.TIMER, "Zamanlayıcı başlatılıyor.", sec, 0);
            }
            return unclear("Süreyi söyleyin. Örnek: 5 dakika zamanlayıcı");
        }
        if (has(c, "(el )?fener(i|ini)?(?=\\s|$)")) return act(has(c, "kapat|söndür") ? Type.TORCH_OFF : Type.TORCH_ON, "");
        Matcher phone = Pattern.compile("^([+\\d][\\d ]{5,})\\s*(numarasını )?ara$").matcher(c);
        if (phone.find()) return act(Type.DIAL, phone.group(1).replace(" ", ""));
        if (has(c, "kamera(yı)? aç|fotoğraf çek")) return act(Type.CAMERA, "");
        if (has(c, "pil(im)?(?=\\s|$)|şarj")) return act(Type.BATTERY, "");
        if (has(c, "güncelle")) return act(Type.UPDATE, "");
        if (has(c, "havai fişek")) return new Reply(Type.SIM, "Havai fişek gösterisi.", 0, 0);
        if (has(c, "güneş sistemi|gezegen simülasyonu")) return new Reply(Type.SIM, "Güneş sistemi.", 1, 0);
        if (has(c, "top simülasyonu|yerçekimi")) return new Reply(Type.SIM, "Yerçekimi simülasyonu.", 2, 0);
        if (has(c, "kar yağ|kar simülasyonu")) return new Reply(Type.SIM, "Kar yağıyor.", 3, 0);
        if (has(c, "simülasyon")) return new Reply(Type.SIM, "Simülasyonlar açılıyor.", 0, 0);
        if (has(c, "zar at")) return say("Zar: " + (1 + new java.util.Random().nextInt(6)));
        if (has(c, "yazı tura")) return say(new java.util.Random().nextBoolean() ? "Yazı" : "Tura");
        if (has(c, "yardım|neler yapabilirsin")) return say("Hava durumu, konum, günlük özet, saat, tarih, alarm, hatırlatma, zamanlayıcı, "
                + "hesap, not, fener, kamera, pil, numara arama, ses ve müzik kontrolü, tema, döviz ve altın, namaz vakitleri, haberler, alışveriş listesi, sohbet modu, "
                + "ses kaydı özeti, belge tarama, rutinler, harcama ve ilaç takibi, son depremler, nöbetçi eczane, odak sayacı, canlı duvar kâğıdı, YouTube, harita, arama, zar, yazı tura, "
                + "ve yapay zekâ sohbeti.");
        if (has(c, "alarm")) {
            Matcher m = CLOCK.matcher(c);
            if (m.find()) {
                int h = Integer.parseInt(m.group(1));
                int min = m.group(2) == null ? 0 : Integer.parseInt(m.group(2));
                if (h < 24 && min < 60) return new Reply(Type.ALARM, "Alarm kuruluyor.", h, min);
            }
            return unclear("Saati rakamla söyleyin. Örnek: alarm kur 7 30");
        }
        if (has(c, "youtube")) return act(Type.YOUTUBE,
                c.replaceAll("youtube('?[a-zçğıöşü]*)?|(^|\\s)(aç|ara)(?=\\s|$)", " ").trim());
        if (has(c, "harita|yol tarifi")) return act(Type.MAPS,
                c.replaceAll("harita(da|lar|yı)?|yol tarifi|(^|\\s)(aç|göster)(?=\\s|$)", " ").trim());
        if (c.matches("(.*\\s)?ara")) return act(Type.SEARCH, c.substring(0, c.length() - 3).trim());
        if (has(c, "saat kaç|saat$")) return act(Type.TIME, "");
        if (has(c, "tarih|bugün günlerden|hangi gün")) return act(Type.DATE, "");
        if (c.matches("(merhaba|selam|selamlar)( yıldız)?")) return new Reply(Type.SMALLTALK, "Selam! Buradayım, seni dinliyorum.", 0, 0);
        if (c.matches("((merhaba|selam) )?(yıldız )?nasılsın( yıldız)?")) return new Reply(Type.SMALLTALK, "Gayet iyiyim, devreler yerinde. Sen nasılsın?", 0, 0);
        if (c.endsWith(" aç")) return act(Type.APP, c.substring(0, c.length() - 3).trim());
        // En sonda: başka komuta uymayan cümle. Takipte karşılığı yoksa MainActivity yapay zekâya iletir
        if (c.matches(".+ (aldım|içtim|yaptım|tamamladım)")) return act(Type.HABIT_DONE, input.trim());
        return act(Type.AI, input.trim());
    }
}
