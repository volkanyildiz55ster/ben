package com.volkanyildiz.asistan;

import java.io.OutputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.security.SecureRandom;
import java.util.Locale;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;
import org.json.JSONException;
import org.json.JSONObject;

/**
 * Bilgisayar eşleştirme. Yalnızca sabit eylemler vardır (deneme, bağlantı açma, panoya kopyalama, kilitleme);
 * komut çalıştırılmaz. Eşleştirme kodu ağda gönderilmez, istek onunla imzalanır.
 */
public final class PcLink {
    public static final class Command {
        public final String action, value;
        Command(String action, String value) { this.action = action; this.value = value; }
    }

    private static final Pattern COPY_A = Pattern.compile("(?iu)^bilgisayara kopyala[:,]?\\s+(.+)$");
    private static final Pattern COPY_B = Pattern.compile("(?iu)^bilgisayara (.+) kopyala$");
    private static final Pattern OPEN = Pattern.compile("(?iu)^bilgisayarda ([a-z0-9.\\-]+\\.[a-z]{2,}(/\\S*)?) (sitesini )?aç$");

    public static Command match(String said) {
        String s = said.trim().replaceFirst("[.!?]+$", "");
        String low = s.toLowerCase(new Locale("tr", "TR"));
        if (low.equals("bilgisayarı kilitle")) return new Command("lock", "");
        if (low.equals("bilgisayarı dene") || low.equals("bilgisayar bağlantısını dene")) return new Command("ping", "");
        Matcher m = COPY_A.matcher(s);
        if (m.find()) return new Command("copy", m.group(1));
        m = COPY_B.matcher(s);
        if (m.find()) return new Command("copy", m.group(1));
        m = OPEN.matcher(s);
        if (m.find()) return new Command("open", "https://" + m.group(1));
        return null;
    }

    /** Yalnızca ev ağındaki adresler. */
    public static boolean local(String host) {
        return host.matches("(10\\.\\d{1,3}|192\\.168|172\\.(1[6-9]|2\\d|3[01])|127\\.0)\\.\\d{1,3}\\.\\d{1,3}");
    }

    public static String sign(String code, String time, String nonce, String body) {
        try {
            Mac mac = Mac.getInstance("HmacSHA256");
            mac.init(new SecretKeySpec(code.getBytes("UTF-8"), "HmacSHA256"));
            StringBuilder hex = new StringBuilder();
            for (byte b : mac.doFinal((time + "\n" + nonce + "\n" + body).getBytes("UTF-8")))
                hex.append(String.format(Locale.ROOT, "%02x", b & 255));
            return hex.toString();
        } catch (Exception e) { throw new IllegalStateException(e); }
    }

    /** Ağ çağrısıdır; kullanıcıya söylenecek sonucu döndürür. */
    public static String send(String host, int port, String code, Command command) {
        host = host.trim();
        code = code.trim().toUpperCase(Locale.ROOT);
        if (host.isEmpty() || code.isEmpty()) return "Ayarlar'dan bilgisayarın adresini ve eşleştirme kodunu girin.";
        if (!local(host)) return "Yalnızca ev ağınızdaki bir adres kullanılabilir (örnek: 192.168.1.20).";
        HttpURLConnection c = null;
        try {
            String body = new JSONObject().put("action", command.action).put("value", command.value).toString();
            String time = String.valueOf(System.currentTimeMillis() / 1000);
            String nonce = Long.toHexString(new SecureRandom().nextLong());
            c = (HttpURLConnection) new URL("http", host, port, "/").openConnection();
            c.setConnectTimeout(4000);
            c.setReadTimeout(6000);
            c.setInstanceFollowRedirects(false);
            c.setDoOutput(true);
            c.setRequestProperty("X-Time", time);
            c.setRequestProperty("X-Nonce", nonce);
            c.setRequestProperty("X-Sign", sign(code, time, nonce, body));
            OutputStream out = c.getOutputStream();
            try { out.write(body.getBytes("UTF-8")); } finally { out.close(); }
            int status = c.getResponseCode();
            if (status == 403) return "Bilgisayar isteği reddetti. Kodu ve iki cihazın saatini kontrol edin.";
            if (status != 200) return "Bilgisayar bu işlemi yapamadı.";
            if (command.action.equals("open")) return "Bağlantı bilgisayarda açıldı.";
            if (command.action.equals("copy")) return "Metin bilgisayarın panosuna kopyalandı.";
            if (command.action.equals("lock")) return "Bilgisayar kilitleniyor.";
            return "Bilgisayar bağlantısı çalışıyor.";
        } catch (JSONException e) {
            return "İstek hazırlanamadı.";
        } catch (java.io.IOException e) {
            return "Bilgisayara ulaşılamadı. Programın açık ve aynı Wi-Fi'da olduğunu kontrol edin.";
        } finally { if (c != null) c.disconnect(); }
    }
}
