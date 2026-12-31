import com.volkanyildiz.asistan.*;
import java.util.List;

public class InfoTest {
    static void eq(Object got, Object want) {
        if (!String.valueOf(got).equals(String.valueOf(want))) throw new AssertionError("beklenen " + want + " gelen " + got);
    }
    static void cmd(String said, String type, String text) {
        Brain.Reply r = Brain.handle(said);
        eq(said + " " + r.type, said + " " + type);
        if (text != null) eq(r.text, text);
    }
    public static void main(String[] args) {
        String rates = "{\"date\":\"2026-12-31\",\"usd\":{\"eur\":0.5,\"gbp\":0.25,\"try\":40,\"xau\":0.00025}}";
        eq(Info.rates(rates, "usd", 100).startsWith("100 dolar 4.000,00 TL"), true);
        eq(Info.rates(rates, "eur", 1).startsWith("1 euro 80,00 TL"), true);
        eq(Info.rates(rates, "gold", 1).startsWith("1 gram altın 5.144,12 TL"), true);
        List<Info.Rate> card = Info.rateLines(Info.rates(rates, "all", 1));
        eq(card.size(), 4);
        eq(card.get(0).name + " " + card.get(0).total, "dolar 40.0");
        eq(card.get(3).name + " " + card.get(3).total, "gram altın 5144.12");
        Info.Rate many = Info.rateLines(Info.rates(rates, "usd", 1000)).get(0);
        eq(many.total + " " + many.unit, "40000.0 40.0");
        eq(Info.rateLines(Info.rates(rates, "eur", 2.5)).get(0).unit, 80.0);
        eq(Info.rateLines("Bilgi alınamadı.").size(), 0);
        String[] times = Info.prayers("{\"data\":{\"timings\":{\"Fajr\":\"06:49\",\"Sunrise\":\"08:19\",\"Dhuhr\":\"13:07\",\"Asr\":\"15:29 (+03)\",\"Sunset\":\"17:46\",\"Maghrib\":\"17:46\",\"Isha\":\"19:11\"}}}");
        eq(times[3], "15:29");
        eq(Info.prayerText(times, Info.minutes("12:00"), "").endsWith("Öğle vaktine 1 saat 7 dakika var."), true);
        eq(Info.prayerText(times, Info.minutes("07:00"), "").contains("Öğle vaktine"), true);
        eq(Info.prayerText(times, Info.minutes("23:00"), "").endsWith("tamamlandı."), true);
        List<String> news = Info.headlines("<rss><channel><title>Kanal</title><item><title><![CDATA[Bir &amp; İki]]></title></item>"
                + "<item>\n<title>Üç&#39;ün &#x41;</title></item></channel></rss>", 5);
        eq(news, "[Bir & İki, Üç'ün A]");
        eq(Info.headlines("<feed><entry><title type=\"html\">Atom</title></entry></feed>", 5), "[Atom]");
        String list = Info.add(Info.add("", "süt"), "ek|mek\n");
        eq(Info.readable(list), "• süt\n• ek mek");
        eq(Info.join(Info.items(list)), list);

        cmd("dolar kaç", "MONEY", "usd 1");
        cmd("100 euro kaç tl", "MONEY", "eur 100");
        cmd("altın fiyatı nedir", "MONEY", "gold 1");
        cmd("döviz", "MONEY", "all 1");
        cmd("altın tema", "THEME", null);
        cmd("namaz vakitleri", "PRAYER", null);
        cmd("akşam ezanı kaçta", "PRAYER", null);
        cmd("iftar ne zaman", "PRAYER", null);
        cmd("sabah namazı nasıl kılınır", "AI", null);
        cmd("haberler", "NEWS", null);
        cmd("son dakika haberleri", "NEWS", null);
        cmd("listeye süt ekle", "TODO_ADD", "süt");
        cmd("alışveriş listesine süt ekle", "SHOP_ADD", "süt");
        cmd("alışveriş listesine iki ekmek ekle", "SHOP_ADD", "iki ekmek");
        cmd("yumurta listeye ekle", "TODO_ADD", "yumurta");
        cmd("yumurtayı alışveriş listesine ekle", "SHOP_ADD", "yumurta");
        cmd("alışveriş listesi", "SHOP_LIST", null);
        cmd("listeyi temizle", "SHOP_CLEAR", null);
        cmd("takvime toplantı ekle", "ADD_EVENT", null);
        cmd("sohbet modu", "TALK", null);
        cmd("ses kaydı başlat", "RECORD", null);
        cmd("belge tara", "SCAN", null);
        cmd("canlı duvar kağıdı", "WALLPAPER", null);
        cmd("şarkıyı geç", "MEDIA", null);
        cmd("öğretmen modu", "PERSONA", null);
        cmd("modeller", "PERSONA", null);
        cmd("çevirmen moduna geç", "PERSONA", null);
        eq(Brain.handle("şef modu").hour, Persona.CHEF);
        eq(Brain.handle("atlas modu").hour, Persona.ATLAS);
        eq(Brain.handle("bekçi modu").hour, Persona.BEKCI);
        eq(Brain.handle("Titan modu").hour, Persona.TITAN);
        cmd("durum raporu", "REPORT", null);
        eq(Persona.ALL.length, 10);
        for (Persona p : Persona.ALL) for (String[] a : p.actions)
            if (a[1].startsWith("cmd:")) eq(Brain.handle(a[1].substring(4)).type != Brain.Type.AI, true);
        eq(Persona.ingredients("Malzemeler:\n- 2 yumurta\n• tuz\n3. süt\n\n200 g un"), "[2 yumurta, tuz, süt, 200 g un]");
        eq(Persona.role(Persona.TRANSLATOR, "Almanca").contains("Almanca"), true);
        for (Persona p : Persona.ALL) for (String[] a : p.actions)
            eq(a[1].matches("(ask|fill|cmd):.+|lang:.+\\|[a-z]{2}|shop"), true);
        eq(Speech.sentences("Hmm, bir bakalım… Saat 3.5 gibi. Olur mu? 😊"), "[Hmm, bir bakalım…, Saat 3.5 gibi., Olur mu?]");
        eq(Speech.pause("Aslında…"), 420);
        cmd("selam yıldız", "SMALLTALK", null);
        cmd("nasılsın", "SMALLTALK", null);
        cmd("selamlaşma adabı nedir", "AI", null);
        System.out.println("bilgi testleri geçti");
    }
}
