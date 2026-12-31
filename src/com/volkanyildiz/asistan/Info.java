package com.volkanyildiz.asistan;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/** Döviz, namaz vakti, haber ve alışveriş listesi işlemleri. Android'e bağımlı değildir. */
public final class Info {
    public static final String RATES_URL = "https://cdn.jsdelivr.net/npm/@fawazahmed0/currency-api@latest/v1/currencies/usd.json";
    public static final String RATES_BACKUP = "https://latest.currency-api.pages.dev/v1/currencies/usd.json";
    public static final String PRAYER_URL = "https://api.aladhan.com/v1/timings/";
    public static final String NEWS_URL = "https://www.trthaber.com/sondakika_articles.rss";
    public static final String[] PRAYERS = {"İmsak", "Güneş", "Öğle", "İkindi", "Akşam", "Yatsı"};
    private static final String[] KEYS = {"Fajr", "Sunrise", "Dhuhr", "Asr", "Maghrib", "Isha"};
    private static final double OUNCE = 31.1034768;

    private static double number(String json, String key) {
        Matcher m = Pattern.compile("\"" + key + "\"\\s*:\\s*([0-9]+(?:\\.[0-9]+)?(?:[eE]-?[0-9]+)?)").matcher(json);
        if (!m.find()) throw new IllegalArgumentException("Veride " + key + " yok.");
        double d = Double.parseDouble(m.group(1));
        if (d <= 0) throw new IllegalArgumentException("Geçersiz değer: " + key);
        return d;
    }

    private static String money(double v) { return String.format(new Locale("tr", "TR"), "%,.2f", v); }

    /** what: usd, eur, gbp, gold veya all. amount: kaç birim (en az 1). */
    public static String rates(String json, String what, double amount) {
        double lira = number(json, "try");
        String n = amount == Math.rint(amount) ? String.valueOf((long) amount) : money(amount);
        StringBuilder s = new StringBuilder();
        boolean all = what.equals("all");
        if (all || what.equals("usd")) s.append(n).append(" dolar ").append(money(lira * amount)).append(" TL\n");
        if (all || what.equals("eur")) s.append(n).append(" euro ").append(money(lira / number(json, "eur") * amount)).append(" TL\n");
        if (all || what.equals("gbp")) s.append(n).append(" sterlin ").append(money(lira / number(json, "gbp") * amount)).append(" TL\n");
        if (all || what.equals("gold"))
            s.append(n).append(" gram altın ").append(money(lira / number(json, "xau") / OUNCE * amount)).append(" TL\n");
        Matcher date = Pattern.compile("\"date\"\\s*:\\s*\"([0-9-]{10})\"").matcher(json);
        if (date.find()) s.append("Veri tarihi: ").append(date.group(1)).append(". ");
        s.append("Günlük piyasa verisidir; banka ve kuyumcu fiyatı farklı olur.");
        return s.toString();
    }

    /** Döviz kartı için bir satır: adı, istenen miktarın lira karşılığı ve birim fiyatı. */
    public static final class Rate {
        public final String name;
        public final double total, unit;
        Rate(String name, double total, double unit) { this.name = name; this.total = total; this.unit = unit; }
    }

    /** rates() çıktısındaki "1.000 dolar 32,50 TL" satırlarını okur. */
    public static java.util.List<Rate> rateLines(String text) {
        java.util.List<Rate> out = new java.util.ArrayList<Rate>();
        Matcher m = Pattern.compile("(?m)^([0-9.,]+) (dolar|euro|sterlin|gram altın) ([0-9.,]+) TL$").matcher(text);
        while (m.find()) {
            String n = m.group(1);
            // Tam sayı miktar ayraçsız, kesirli miktar Türkçe biçimde yazılır
            double amount = Double.parseDouble(n.replace(".", "").replace(',', '.'));
            double total = Double.parseDouble(m.group(3).replace(".", "").replace(',', '.'));
            if (amount > 0) out.add(new Rate(m.group(2), total, total / amount));
        }
        return out;
    }

    /** Altı vakit, "05:12" biçiminde. */
    public static String[] prayers(String json) {
        String[] out = new String[6];
        for (int i = 0; i < 6; i++) {
            Matcher m = Pattern.compile("\"" + KEYS[i] + "\"\\s*:\\s*\"([01][0-9]|2[0-3]):([0-5][0-9])").matcher(json);
            if (!m.find()) throw new IllegalArgumentException("Vakit verisi okunamadı.");
            out[i] = m.group(1) + ":" + m.group(2);
        }
        return out;
    }

    public static int minutes(String clock) {
        return Integer.parseInt(clock.substring(0, 2)) * 60 + Integer.parseInt(clock.substring(3, 5));
    }

    public static String prayerText(String[] times, int nowMinutes, String place) {
        StringBuilder s = new StringBuilder(place.isEmpty() ? "Bugünün namaz vakitleri:\n" : place + " için bugünün vakitleri:\n");
        int next = -1;
        for (int i = 0; i < 6; i++) {
            s.append(PRAYERS[i]).append(' ').append(times[i]).append('\n');
            if (next < 0 && i != 1 && minutes(times[i]) > nowMinutes) next = i;
        }
        if (next >= 0) {
            int left = minutes(times[next]) - nowMinutes;
            s.append(PRAYERS[next]).append(" vaktine ").append(left >= 60 ? left / 60 + " saat " : "").append(left % 60).append(" dakika var.");
        } else s.append("Bugünün vakitleri tamamlandı.");
        return s.toString();
    }

    private static String clean(String s) {
        s = s.replace("<![CDATA[", "").replace("]]>", "").replaceAll("<[^>]*>", " ");
        Matcher m = Pattern.compile("&#(x?)([0-9a-fA-F]{1,6});").matcher(s);
        StringBuffer out = new StringBuffer();
        while (m.find()) {
            String c = m.group();
            try { c = new String(Character.toChars(Integer.parseInt(m.group(2), m.group(1).isEmpty() ? 10 : 16))); }
            catch (IllegalArgumentException e) { /* bozuk kod olduğu gibi kalır */ }
            m.appendReplacement(out, Matcher.quoteReplacement(c));
        }
        m.appendTail(out);
        return out.toString().replace("&quot;", "\"").replace("&apos;", "'").replace("&lt;", "<").replace("&gt;", ">")
                .replace("&amp;", "&").replaceAll("\\s+", " ").trim();
    }

    /** RSS veya Atom beslemesinden en fazla max başlık. */
    public static List<String> headlines(String xml, int max) {
        List<String> out = new ArrayList<String>();
        Matcher item = Pattern.compile("<(item|entry)[\\s>](.*?)</\\1>", Pattern.DOTALL).matcher(xml);
        while (out.size() < max && item.find()) {
            Matcher title = Pattern.compile("<title[^>]*>(.*?)</title>", Pattern.DOTALL).matcher(item.group(2));
            if (title.find() && !clean(title.group(1)).isEmpty()) out.add(clean(title.group(1)));
        }
        return out;
    }

    /** Liste satırları: "0|süt" alınacak, "1|süt" alındı. */
    public static String add(String list, String item) {
        item = item.replace('\n', ' ').replace('|', ' ').trim();
        return item.isEmpty() ? list : list + "0|" + item + "\n";
    }

    public static List<String[]> items(String list) {
        List<String[]> out = new ArrayList<String[]>();
        for (String line : list.split("\n"))
            if (line.length() > 2 && line.charAt(1) == '|') out.add(new String[]{line.substring(0, 1), line.substring(2)});
        return out;
    }

    public static String join(List<String[]> items) {
        StringBuilder s = new StringBuilder();
        for (String[] i : items) s.append(i[0]).append('|').append(i[1]).append('\n');
        return s.toString();
    }

    public static String readable(String list) {
        StringBuilder s = new StringBuilder();
        for (String[] i : items(list)) if (i[0].equals("0")) s.append("• ").append(i[1]).append('\n');
        return s.toString().trim();
    }
}
