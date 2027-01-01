package com.volkanyildiz.asistan;

import java.text.ParseException;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Date;
import java.util.List;
import java.util.Locale;
import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;

/** Gmail ve Takvim yanıtlarını okunur metne çevirir. İçerik yalnızca gösterilir, komut sayılmaz. */
public final class GoogleData {
    public static List<String> ids(String list) throws JSONException {
        List<String> out = new ArrayList<String>();
        JSONArray a = new JSONObject(list).optJSONArray("messages");
        for (int i = 0; a != null && i < a.length(); i++) out.add(a.getJSONObject(i).getString("id"));
        return out;
    }

    public static String mail(String message) throws JSONException {
        JSONObject payload = new JSONObject(message).optJSONObject("payload");
        JSONArray headers = payload == null ? null : payload.optJSONArray("headers");
        String from = "Bilinmeyen", subject = "(konusuz)";
        for (int i = 0; headers != null && i < headers.length(); i++) {
            JSONObject h = headers.getJSONObject(i);
            if (h.optString("name").equalsIgnoreCase("From")) from = h.optString("value").replaceFirst("\\s*<[^>]*>$", "").replace("\"", "");
            if (h.optString("name").equalsIgnoreCase("Subject") && !h.optString("value").isEmpty()) subject = h.optString("value");
        }
        return clip(from) + ": " + clip(subject);
    }

    public static String events(String reply) throws JSONException {
        JSONArray a = new JSONObject(reply).optJSONArray("items");
        StringBuilder out = new StringBuilder();
        for (int i = 0; a != null && i < a.length(); i++) {
            JSONObject e = a.getJSONObject(i);
            JSONObject start = e.optJSONObject("start");
            String at = "Tüm gün";
            if (start != null && !start.optString("dateTime").isEmpty()) at = hour(start.optString("dateTime"));
            out.append('\n').append(at).append("  ").append(clip(e.optString("summary", "(başlıksız)")));
        }
        return out.toString();
    }

    /** Google'ın hata yanıtından kullanıcının ne yapması gerektiğini çıkarır. */
    public static String problem(int status, String body) {
        if (body.contains("SERVICE_DISABLED") || body.contains("accessNotConfigured"))
            return "Bu API Google Cloud projesinde açık değil. Açıp birkaç dakika sonra yeniden deneyin.";
        if (status == 401 || body.contains("ACCESS_TOKEN_SCOPE_INSUFFICIENT") || body.contains("insufficientPermissions"))
            return "Google izni eksik. Ayarlar'dan hesabı yeniden bağlayıp istenen izinlerin hepsini işaretleyin.";
        return "Google hata verdi (" + status + "). Biraz sonra yeniden deneyin.";
    }

    private static String hour(String iso) {
        try {
            String s = iso.replaceFirst("\\.\\d+", "").replaceFirst("Z$", "+0000").replaceFirst("([+-]\\d\\d):(\\d\\d)$", "$1$2");
            Date d = new SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ssZ", Locale.ROOT).parse(s);
            return new SimpleDateFormat("HH:mm", Locale.ROOT).format(d);
        } catch (ParseException e) { return "?"; }
    }

    private static String clip(String s) {
        s = s.replaceAll("\\s+", " ").trim();
        return s.length() > 80 ? s.substring(0, 79) + "…" : s;
    }
}
