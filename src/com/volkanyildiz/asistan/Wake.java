package com.volkanyildiz.asistan;

import java.util.Locale;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/** "Hey Nebula" ve "Hey Yıldız" uyandırma sözleri. */
public final class Wake {
    private static final Pattern WORD = Pattern.compile("(^|\\s)(hey|hei|ey|merhaba) (yıldız|yildiz|nebula|nebulla|ne bula)(?=\\s|$|[,.!?])");

    private static final Pattern ALONE = Pattern.compile("^\\s*(yıldız|yildiz)(?=\\s|$|[,.!?])");

    /** @param bare yalnızca "Yıldız" demek de sayılsın mı (yalnızca cümlenin başında) */
    public static String command(String heard, boolean bare) {
        String found = command(heard);
        if (found != null || !bare) return found;
        Matcher m = ALONE.matcher(heard.toLowerCase(new Locale("tr", "TR")));
        if (!m.find()) return null;
        return heard.substring(Math.min(heard.length(), m.end())).replaceFirst("^[\\s,.!?]+", "").trim();
    }

    /** Söz yoksa null; varsa ardından gelen komut (boş olabilir). */
    public static String command(String heard) {
        Matcher m = WORD.matcher(heard.toLowerCase(new Locale("tr", "TR")));
        if (!m.find()) return null;
        return heard.substring(Math.min(heard.length(), m.end())).replaceFirst("^[\\s,.!?]+", "").trim();
    }
}
