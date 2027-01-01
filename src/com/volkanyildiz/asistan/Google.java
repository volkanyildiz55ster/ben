package com.volkanyildiz.asistan;

import android.accounts.Account;
import android.accounts.AccountManager;
import android.content.Context;
import android.content.SharedPreferences;
import android.os.Bundle;
import java.io.ByteArrayOutputStream;
import java.io.InputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.text.SimpleDateFormat;
import java.util.Calendar;
import java.util.Locale;
import java.util.TimeZone;
import java.util.concurrent.TimeUnit;

/**
 * Resmi Google izin ekranıyla salt okunur Gmail ve Takvim. Parola uygulamaya gelmez; erişim anahtarı
 * telefondaki Google hesabı hizmetinden istenir ve saklanmaz. Okuma çağrıları arka planda yapılmalıdır.
 */
final class Google {
    static final String SCOPES = "oauth2:https://www.googleapis.com/auth/gmail.readonly https://www.googleapis.com/auth/calendar.readonly";

    private static SharedPreferences prefs(Context c) { return c.getSharedPreferences("ayarlar", Context.MODE_PRIVATE); }

    static boolean connected(Context c) { return !prefs(c).getString("google", "").isEmpty(); }

    static String account(Context c) { return prefs(c).getString("google", ""); }

    private static String get(Context c, String address) throws Exception {
        AccountManager am = AccountManager.get(c);
        Account account = new Account(account(c), "com.google");
        for (int attempt = 0; ; attempt++) {
            Bundle result = am.getAuthToken(account, SCOPES, (Bundle) null, false, null, null).getResult(20, TimeUnit.SECONDS);
            String token = result.getString(AccountManager.KEY_AUTHTOKEN);
            if (token == null) throw new Problem("Google izni gerekiyor. Ayarlar'dan hesabı yeniden bağlayın.");
            HttpURLConnection h = (HttpURLConnection) new URL(address).openConnection();
            try {
                h.setConnectTimeout(8000);
                h.setReadTimeout(8000);
                h.setRequestProperty("Authorization", "Bearer " + token);
                int status = h.getResponseCode();
                if (status == 401 && attempt == 0) { am.invalidateAuthToken("com.google", token); continue; }
                if (status != 200) {
                    // Eksik izinli anahtar önbellekte kalırsa yeniden bağlanmak izin ekranını açmaz
                    if (status == 401 || status == 403) am.invalidateAuthToken("com.google", token);
                    String body = "";
                    try { body = read(h.getErrorStream()); } catch (java.io.IOException e) { /* durum kodu yeterli */ }
                    throw new Problem(GoogleData.problem(status, body));
                }
                return read(h.getInputStream());
            } finally { h.disconnect(); }
        }
    }

    private static String read(InputStream in) throws java.io.IOException {
        if (in == null) return "";
        ByteArrayOutputStream out = new ByteArrayOutputStream();
        try {
            byte[] buffer = new byte[4096];
            for (int n; (n = in.read(buffer)) > 0; ) out.write(buffer, 0, n);
        } finally { in.close(); }
        return out.toString("UTF-8");
    }

    /** İletisi kullanıcıya gösterilebilen hata. */
    private static final class Problem extends Exception {
        Problem(String text) { super(text); }
    }

    private static String reason(Exception e) {
        if (e instanceof Problem) return e.getMessage();
        // getResult(20 sn) süre dolunca OperationCanceledException atar; burada izin ekranı açılmaz
        if (e instanceof java.io.IOException || e instanceof android.accounts.OperationCanceledException)
            return "İnternet bağlantısını kontrol edip yeniden deneyin.";
        return "Ayarlar'dan Google hesabını yeniden bağlayın.";
    }

    static String mail(Context c) {
        try {
            String base = "https://gmail.googleapis.com/gmail/v1/users/me/messages";
            StringBuilder out = new StringBuilder();
            for (String id : GoogleData.ids(get(c, base + "?q=is%3Aunread%20in%3Ainbox&maxResults=5")))
                out.append('\n').append(GoogleData.mail(get(c, base + "/" + java.net.URLEncoder.encode(id, "UTF-8")
                        + "?format=metadata&metadataHeaders=From&metadataHeaders=Subject")));
            return out.length() == 0 ? "Okunmamış e-posta yok." : "Okunmamış e-postalar:" + out;
        } catch (Exception e) { return "Gmail okunamadı. " + reason(e); }
    }

    static String agenda(Context c, int day) {
        String name = day == 0 ? "Bugün" : "Yarın";
        try {
            Calendar start = Calendar.getInstance();
            start.add(Calendar.DAY_OF_MONTH, day);
            start.set(Calendar.HOUR_OF_DAY, 0);
            start.set(Calendar.MINUTE, 0);
            start.set(Calendar.SECOND, 0);
            Calendar end = (Calendar) start.clone();
            end.add(Calendar.DAY_OF_MONTH, 1);
            SimpleDateFormat utc = new SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss'Z'", Locale.ROOT);
            utc.setTimeZone(TimeZone.getTimeZone("UTC"));
            String events = GoogleData.events(get(c, "https://www.googleapis.com/calendar/v3/calendars/primary/events"
                    + "?singleEvents=true&orderBy=startTime&maxResults=15&timeMin=" + utc.format(start.getTime())
                    + "&timeMax=" + utc.format(end.getTime())));
            return events.isEmpty() ? name + " takvimde etkinlik yok." : name + " takvimde:" + events;
        } catch (Exception e) { return "Google Takvim okunamadı. " + reason(e); }
    }
}
