package com.volkanyildiz.asistan;

import java.util.Calendar;
import java.util.Locale;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import org.json.JSONArray;
import org.json.JSONObject;

/**
 * Türkçe hatırlatma cümlesinden tarih, saat ve tekrarı cihazda çıkarır.
 * Emin olamazsa soru döner; tanımadığı tarih biçimi için null döner (yapay zekâya sorulur).
 */
public final class ReminderParser {
    public static final class Result {
        public long when;
        /** Haftanın günleri bit maskesi (bit 0 = Pazar); 0 ise bir kez. */
        public int days;
        public String text;
        /** Doluysa hatırlatıcı kurulmaz, kullanıcıya bu soru sorulur. */
        public String question;
    }

    private static final Locale TR = new Locale("tr", "TR");
    private static final String[] DAYS = {"pazartesi", "salı", "çarşamba", "perşembe", "cumartesi", "cuma", "pazar"};
    private static final int[] DAY_BIT = {1, 2, 3, 4, 6, 5, 0};
    private static final String[] NUMBERS = {"on beş", "yirmi beş", "kırk beş", "bir", "iki", "üç", "dört", "beş", "altı", "yedi", "sekiz",
        "dokuz", "on", "yirmi", "otuz", "kırk", "elli"};
    private static final int[] VALUES = {15, 25, 45, 1, 2, 3, 4, 5, 6, 7, 8, 9, 10, 20, 30, 40, 50};

    private static final String START = "(?<!\\S)", END = "(?!\\S)";

    private StringBuilder rest;

    /** Bulunanı metinden çıkarır; grupları döner. */
    private java.util.regex.MatchResult take(String regex) {
        Matcher m = Pattern.compile(START + "(?:" + regex + ")" + END).matcher(rest.toString());
        if (!m.find()) return null;
        java.util.regex.MatchResult found = m.toMatchResult();
        rest.replace(found.start(), found.end(), " ");
        return found;
    }

    static String normalize(String input) {
        String c = " " + input.toLowerCase(TR).replaceAll("[?!,]", " ").replaceAll("\\.(\\s|$)", " ") + " ";
        for (int i = 0; i < NUMBERS.length; i++)
            c = c.replaceAll(START + NUMBERS[i] + "(?= (?:buçuk )?(?:dakika|saat|gün|hafta|buçuk))", String.valueOf(VALUES[i]));
        c = c.replaceAll("(\\d{1,2})\\.(\\d{2})(?!\\d)", "$1:$2");
        // "9'da", "17:30'te", "9 da" → saat olduğu işaretlenir
        c = c.replaceAll("(\\d{1,2}(?::\\d{2})?)(?:['’](?:da|de|ta|te|ya|ye|a|e)| (?:da|de|ta|te)|(?:da|de|ta|te))" + END, "@$1");
        return c.replaceAll("\\s+", " ").trim();
    }

    public static Result parse(String input, long now) {
        ReminderParser p = new ReminderParser();
        p.rest = new StringBuilder(normalize(input));
        return p.run(now);
    }

    private static Result ask(String question) {
        Result r = new Result();
        r.question = question;
        return r;
    }

    private Result run(long now) {
        if (Pattern.compile(START + "(haftaya|gelecek|önümüzdeki|ayın|her ay|her yıl|ocak|şubat|mart|nisan|mayıs|haziran|temmuz|ağustos|eylül|ekim|kasım|aralık)")
                .matcher(rest).find()) return null;
        Calendar when = Calendar.getInstance();
        when.setTimeInMillis(now);
        when.set(Calendar.SECOND, 0);
        when.set(Calendar.MILLISECOND, 0);

        // "20 dakika sonra", "1 buçuk saat sonra", "2 saat 15 dakika sonra"
        long minutes = 0;
        java.util.regex.MatchResult m;
        if (take("yarım saat sonra") != null) minutes = 30;
        else if ((m = take("(\\d+) buçuk saat sonra")) != null) minutes = Long.parseLong(m.group(1)) * 60 + 30;
        else if ((m = take("(\\d+) saat (?:(\\d+) dakika )?sonra")) != null)
            minutes = Long.parseLong(m.group(1)) * 60 + (m.group(2) == null ? 0 : Long.parseLong(m.group(2)));
        else if ((m = take("(\\d+) (?:dakika|dk) sonra")) != null) minutes = Long.parseLong(m.group(1));
        if (minutes > 0) {
            if (minutes > 60 * 24 * 366) return null;
            when.setTimeInMillis(now + minutes * 60000);
            return done(when.getTimeInMillis(), 0);
        }

        int days = 0;
        String part = null;
        if (take("her gün|hergün") != null) days = 127;
        else if (take("(?:her )?hafta içi(?: her gün)?") != null) days = 62;
        else if (take("(?:her )?hafta sonu(?: her gün)?") != null) days = 65;
        else if ((m = take("her (sabah|akşam|gece)")) != null) { days = 127; part = m.group(1); }

        boolean every = days == 0 && take("her") != null;
        int weekday = -1;
        for (int i = 0; i < DAYS.length; i++)
            if (take(DAYS[i] + "(?: günü| günleri)?(?: ve)?") != null) {
                if (every) days |= 1 << DAY_BIT[i];
                else weekday = DAY_BIT[i] + 1;
            }
        if (every && days == 0) return null;

        int offset = -1;
        if (take("öbür gün|yarından sonra") != null) offset = 2;
        else if (take("yarın") != null) offset = 1;
        else if (take("bugün") != null) offset = 0;
        else if ((m = take("(\\d+) gün sonra")) != null) offset = Integer.parseInt(m.group(1));
        else if ((m = take("(\\d+) hafta sonra")) != null) offset = 7 * Integer.parseInt(m.group(1));

        if ((m = take("(sabah|akşam|gece|öğlen|öğle|öğleden sonra|öğleden önce)(?:leyin| vakti)?")) != null) part = m.group(1);
        else if (take("akşama") != null) part = "akşam";

        // Saat: önce ekli ("9'da"), sonra "saat 9", en son tek başına sayı
        m = take("(?:saat )?@(\\d{1,2})(?::(\\d{2}))?( buçuk(?:ta|da)?)?");
        if (m == null) m = take("saat (\\d{1,2})(?::(\\d{2}))?( buçuk(?:ta|da)?)?");
        if (m == null) m = take("(\\d{1,2}):(\\d{2})( buçuk)?");
        if (m == null) m = take("(\\d{1,2})(?::(\\d{2}))?( buçuk(?:ta|da)?)?");
        int hour, minute = 0;
        if (m == null) {
            if ("öğlen".equals(part) || "öğle".equals(part)) hour = 12;
            else return ask("Saat kaçta hatırlatayım?");
        } else {
            hour = Integer.parseInt(m.group(1));
            if (m.group(2) != null) minute = Integer.parseInt(m.group(2));
            if (m.group(3) != null) minute = 30;
            if (hour > 23 || minute > 59) return ask("Saati anlayamadım. Saat kaçta hatırlatayım?");
        }
        if (part != null) {
            if (part.equals("akşam") && hour < 12) hour += 12;
            else if (part.equals("gece")) hour = hour == 12 ? 0 : hour >= 7 && hour < 12 ? hour + 12 : hour;
            else if ((part.startsWith("öğle") && !part.endsWith("önce")) && hour < 8) hour += 12;
        } else if (hour >= 1 && hour <= 6) return ask("Saat " + hour + " için sabah mı, öğleden sonra mı?");

        when.set(Calendar.HOUR_OF_DAY, hour);
        when.set(Calendar.MINUTE, minute);
        if (days != 0) return done(next(now, hour, minute, days), days);
        if (weekday > 0) {
            long at = next(now, hour, minute, 1 << (weekday - 1));
            return done(at, 0);
        }
        if (offset >= 0) when.add(Calendar.DAY_OF_MONTH, offset);
        if (when.getTimeInMillis() <= now) {
            if (part == null && hour <= 12) return ask("Bu saat bugün geçti. Akşam mı, yarın mı?");
            if (offset == 0) return ask("Bu saat bugün geçti. Hangi gün hatırlatayım?");
            when.add(Calendar.DAY_OF_MONTH, 1);
        }
        return done(when.getTimeInMillis(), 0);
    }

    private Result done(long when, int days) {
        Result r = new Result();
        r.when = when;
        r.days = days;
        String text = " " + rest.toString() + " ";
        text = text.replaceAll("@", "").replaceAll(START + "(hatırlatır mısın|hatırlatıcı|hatırlatma kur|hatırlat|uyar|beni|bana|kur|saat|için|günü|lütfen|diye|de|da)" + END, " ")
                .replaceAll("\\s+", " ").trim();
        r.text = text.isEmpty() ? "Hatırlatma" : text;
        return r;
    }

    /** Soruya verilen kısa yanıt mı? ("akşam", "9'da", "yarın" …) */
    public static boolean isAnswer(String input) {
        String c = " " + normalize(input) + " ";
        c = c.replaceAll("@|\\d+(:\\d+)?", " ").replaceAll(START + "(sabah|akşam|gece|öğlen|öğle|öğleden|sonra|önce|yarın|bugün|gün|saat|dakika|buçuk|buçukta|pazartesi|salı|çarşamba|perşembe|cuma|cumartesi|pazar|olsun|de|da)" + END, " ");
        return c.trim().isEmpty() && !input.trim().isEmpty();
    }

    /** after anından sonraki, maskedeki günlerden birine denk gelen ilk saat. */
    public static long next(long after, int hour, int minute, int days) {
        Calendar c = Calendar.getInstance();
        c.setTimeInMillis(after);
        c.set(Calendar.HOUR_OF_DAY, hour);
        c.set(Calendar.MINUTE, minute);
        c.set(Calendar.SECOND, 0);
        c.set(Calendar.MILLISECOND, 0);
        for (int i = 0; i < 9; i++) {
            if (c.getTimeInMillis() > after && (days & 1 << (c.get(Calendar.DAY_OF_WEEK) - 1)) != 0) break;
            c.add(Calendar.DAY_OF_MONTH, 1);
        }
        return c.getTimeInMillis();
    }

    /** Yapay zekâya gönderilen istek. */
    public static String prompt(String command, long now) {
        return "Şu an: " + new java.text.SimpleDateFormat("yyyy-MM-dd HH:mm EEEE", TR).format(new java.util.Date(now))
                + ". Aşağıdaki hatırlatma isteğini çöz ve yalnızca şu JSON'u yaz: {\"zaman\":\"yyyy-MM-dd HH:mm\",\"gunler\":[],"
                + "\"metin\":\"kısa konu\",\"eminim\":true,\"soru\":\"\"}. gunler: haftalık tekrar günleri (1=Pazartesi ... 7=Pazar), tekrar yoksa boş. "
                + "Tarih veya saatten emin değilsen ya da istek aylık veya yıllık tekrar istiyorsa eminim=false yap ve soru alanına kısa bir Türkçe soru yaz.\nİstek: " + command;
    }

    /** Yanıtı okur; anlaşılmayan veya geçmiş zaman soru döndürür. */
    public static Result fromAi(String reply, long now) {
        try {
            JSONObject j = new JSONObject(reply.substring(reply.indexOf('{'), reply.lastIndexOf('}') + 1));
            if (!j.optBoolean("eminim")) return ask(j.optString("soru", "").isEmpty() ? "Hangi gün ve saatte hatırlatayım?" : j.optString("soru"));
            java.text.SimpleDateFormat format = new java.text.SimpleDateFormat("yyyy-MM-dd HH:mm", Locale.US);
            format.setLenient(false);
            Result r = new Result();
            r.when = format.parse(j.getString("zaman")).getTime();
            JSONArray days = j.optJSONArray("gunler");
            if (days != null) for (int i = 0; i < days.length(); i++) {
                int d = days.getInt(i);
                if (d >= 1 && d <= 7) r.days |= 1 << (d % 7);
            }
            r.text = j.optString("metin", "").trim();
            if (r.text.isEmpty()) r.text = "Hatırlatma";
            if (r.days != 0) {
                Calendar c = Calendar.getInstance();
                c.setTimeInMillis(r.when);
                r.when = next(now, c.get(Calendar.HOUR_OF_DAY), c.get(Calendar.MINUTE), r.days);
            }
            if (r.when <= now) return ask("Bu zaman geçmişte kalıyor. Hangi gün ve saatte hatırlatayım?");
            return r;
        } catch (Exception e) { return ask("Zamanı anlayamadım. Örnek: yarın saat 9'da hatırlat."); }
    }

    public static String describe(long when, int days) {
        String clock = new java.text.SimpleDateFormat("HH:mm", TR).format(new java.util.Date(when));
        if (days == 0) return new java.text.SimpleDateFormat("d MMMM EEEE", TR).format(new java.util.Date(when)) + " " + clock;
        if (days == 127) return "her gün " + clock;
        if (days == 62) return "hafta içi her gün " + clock;
        String[] names = {"Pazar", "Pazartesi", "Salı", "Çarşamba", "Perşembe", "Cuma", "Cumartesi"};
        StringBuilder b = new StringBuilder("her ");
        for (int i = 1; i <= 7; i++)
            if ((days & 1 << (i % 7)) != 0) b.append(b.length() > 4 ? ", " : "").append(names[i % 7]);
        return b + " " + clock;
    }
}
