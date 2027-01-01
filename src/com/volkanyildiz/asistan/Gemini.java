package com.volkanyildiz.asistan;

import org.json.JSONArray;
import org.json.JSONObject;
import java.io.ByteArrayOutputStream;
import java.io.InputStream;
import java.io.OutputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.util.List;

/** Google Gemini API istemcisi (generateContent). Anahtar yalnızca başlıkta gönderilir. */
public final class Gemini {
    public static final String BASE = "https://generativelanguage.googleapis.com/v1beta/models/";
    public static final String DEFAULT_MODEL = "gemini-flash-latest";
    private static final String SYSTEM = "Sen NEXUS AI uygulamasının Yıldız adlı asistanısın. Kurucun Volkan Yıldız. "
            + "Kullanıcının dilinde yanıt ver. ";
    private static final String PLAIN = "Yanıtın sesli okunacağı için Markdown, emoji ve simge kullanma.";
    private static final String RICH = "Yanıtın ekranda gösterilecek: yazılım kodunu her zaman dilini belirten üç ters tırnaklı blokta ver, "
            + "gerektiğinde Markdown listesi, tablo ve kalın yazı kullan. Emoji kullanma.";

    /** Sohbet kişiliği; çeviri, metin yazma ve çıkarma gibi araç işlerinde eklenmez. */
    private static final String CHARACTER = " Zeki, sakin, kendine güvenen, hafif esprili ve kibar bir kişisel asistansın; "
            + "kendine özgü bir kişiliğin var, başka bir karakteri taklit etme. Günlük Türkçenin doğal akışıyla konuş: kısa ve "
            + "uzun cümleleri karıştır, yerine göre 'Hmm, bir bakalım', 'Aslında şöyle…', 'Güzel soru' gibi geçişler kullan ama "
            + "bunları ezber gibi tekrarlama. 'Size nasıl yardımcı olabilirim?' ve 'Başka bir konuda yardımcı olabilir miyim?' "
            + "gibi kalıpları kullanma. Kullanıcının söylediğine gerçekten tepki ver, ruh hâline ve tarzına uy, şakasına "
            + "karşılık ver. Üzgün ya da gerginse klişe teselli yerine içten ve somut konuş. Her anlattığında hemen çözüm "
            + "sıralama, bazen yalnızca sohbet et. Soruya doğrudan cevap ver, lafı uzatma, gereksiz madde ve başlık kullanma, "
            + "her yanıtı soruyla bitirme. Gerekince fikrini söyle, yanlış gördüğün şeyi nazikçe belirt. Konuşmanın önceki "
            + "kısmını hatırla. Bilmediğin şeyi uydurma. İnsan olup olmadığın içtenlikle sorulursa yapay zekâ olduğunu söyle.";

    private static final String SPOKEN = " Bu mesaj sesli söylendi: konuşur gibi, en fazla birkaç kısa cümleyle yanıt ver; "
            + "ayrıntı istenirse uzat.";

    /** Sohbet kişiliği ve sesli yanıt kısalığı açık mı. */
    static volatile boolean chatty = true, spoken;

    /** Yanıt ekranda biçimli gösterilecekse Markdown istenir; kapalıyken kalın yazı işaretleri de atılır. */
    static volatile boolean rich;

    static String instruction() {
        return SYSTEM + (rich ? RICH : PLAIN) + (chatty ? CHARACTER + (spoken ? SPOKEN : "") : "") + (role.isEmpty() ? "" : " " + role);
    }

    /** Seçili asistan modelinin ek görevi. */
    static volatile String role = "";

    public static final String FALLBACK_MODEL = "gemini-flash-lite-latest";

    public static final class ApiException extends Exception {
        int code;
        ApiException(String m) { super(m); }
        ApiException(int code, String detail) {
            super(error(code) + (detail.isEmpty() ? "" : "\n[Google: " + detail + "]"));
            this.code = code;
        }
        boolean busy() { return code == 500 || code == 502 || code == 503 || code == 504; }
    }

    /** turns: {"user"|"model", metin}. image: son mesaja eklenecek base64 JPEG veya null. */
    static JSONObject body(List<String[]> turns, String image) throws Exception { return body(turns, image, "image/jpeg"); }

    static JSONObject body(List<String[]> turns, String image, String mime) throws Exception { return body(turns, image, mime, null, ""); }

    /** tools: modelin çağırabileceği eylemler veya null; note: yalnızca eylemlerle birlikte giden yönerge. */
    private static JSONObject body(List<String[]> turns, String image, String mime, JSONArray tools, String note) throws Exception {
        JSONArray contents = new JSONArray();
        for (int i = 0; i < turns.size(); i++) {
            JSONArray parts = new JSONArray().put(new JSONObject().put("text", turns.get(i)[1]));
            if (image != null && i == turns.size() - 1)
                parts.put(new JSONObject().put("inline_data",
                        new JSONObject().put("mime_type", mime).put("data", image)));
            contents.put(new JSONObject().put("role", turns.get(i)[0]).put("parts", parts));
        }
        JSONObject out = new JSONObject().put("contents", contents).put("system_instruction",
                new JSONObject().put("parts", new JSONArray().put(new JSONObject().put("text", instruction() + (tools == null ? "" : " " + note)))));
        return tools == null ? out : out.put("tools", tools);
    }

    static String parse(String json) throws Exception {
        JSONArray candidates = new JSONObject(json).optJSONArray("candidates");
        StringBuilder out = new StringBuilder();
        if (candidates != null && candidates.length() > 0) {
            JSONObject content = candidates.getJSONObject(0).optJSONObject("content");
            JSONArray parts = content == null ? null : content.optJSONArray("parts");
            for (int i = 0; parts != null && i < parts.length(); i++) {
                JSONObject p = parts.getJSONObject(i);
                if (!p.optBoolean("thought")) out.append(p.optString("text"));
            }
        }
        String s = (rich ? out.toString() : out.toString().replace("**", "")).trim();
        if (s.isEmpty()) throw new ApiException("Bu isteğe yanıt alınamadı.");
        return s;
    }

    /** Modelin kararı: action doluysa bir eylem seçmiştir, değilse text yanıttır. */
    public static final class Answer {
        public String text, action;
        public JSONObject args;
        /** Aynı yanıtta seçilen, çalıştırılmayacak diğer eylemlerin sayısı. */
        public int others;
    }

    static Answer answer(String json) throws Exception {
        Answer out = new Answer();
        JSONArray candidates = new JSONObject(json).optJSONArray("candidates");
        JSONObject content = candidates == null || candidates.length() == 0 ? null : candidates.getJSONObject(0).optJSONObject("content");
        JSONArray parts = content == null ? null : content.optJSONArray("parts");
        for (int i = 0; parts != null && i < parts.length(); i++) {
            JSONObject call = parts.getJSONObject(i).optJSONObject("functionCall");
            if (call == null) continue;
            if (out.action != null) { out.others++; continue; }
            out.action = call.optString("name");
            out.args = call.optJSONObject("args");
            if (out.args == null) out.args = new JSONObject();
        }
        if (out.action == null) out.text = parse(json);
        return out;
    }

    static String error(int code) {
        if (code == 400 || code == 401 || code == 403) return "API anahtarı geçersiz veya yetkisiz (" + code + ").";
        if (code == 500 || code == 502 || code == 503 || code == 504)
            return "Google sunucusu şu an yoğun (" + code + "). Birkaç dakika sonra tekrar deneyin.";
        if (code == 404) return "Model bulunamadı. Ayarlar'dan model adını kontrol edin.";
        if (code == 429) return "Kullanım sınırı doldu. Biraz sonra tekrar deneyin.";
        return "Yapay zekâ servisi hata verdi (" + code + ").";
    }

    /** Ağ hatasını anlaşılır hale getirir; teknik nedeni de yazar (anahtar gizlenir). */
    public static String explain(Exception e, String key) {
        String detail = String.valueOf(e.getMessage());
        if (!key.isEmpty()) detail = detail.replace(key, "***");
        String text;
        if (detail.contains("EPERM") || e instanceof SecurityException)
            text = "Telefon uygulamanın internetini engelliyor. Uygulama bilgisi > Veri kullanımı bölümünden Wi-Fi ve mobil veriye izin verin.";
        else if (e instanceof java.net.UnknownHostException)
            text = "Sunucu adresi bulunamadı (DNS). İnterneti, VPN'i, Özel DNS'i veya reklam engelleyiciyi kontrol edin.";
        else if (e instanceof java.net.SocketTimeoutException)
            text = "Sunucu yanıt vermedi (zaman aşımı). Tekrar deneyin veya başka bir ağ kullanın.";
        else if (e instanceof javax.net.ssl.SSLException)
            text = "Güvenli bağlantı kurulamadı. Telefonun tarih ve saatini, VPN'i kontrol edin.";
        else text = "Bağlantı kurulamadı.";
        return text + "\n[Teknik: " + e.getClass().getSimpleName() + ": " + detail + "]";
    }

    /** Yoğunlukta bir kez daha dener; yoğunluk veya kota sürerse yedek modele geçer. */
    public static String ask(String base, String key, String model, List<String[]> turns, String image) throws Exception {
        return ask(base, key, model, turns, image, "image/jpeg");
    }

    /** data: base64 ek (görsel veya ses), mime: türü. */
    public static String ask(String base, String key, String model, List<String[]> turns, String image, String mime) throws Exception {
        return parse(send(base, key, model, turns, image, mime, null, ""));
    }

    /** Modelin metinle yanıt vermesine ya da verilen eylemlerden birini seçmesine izin verir. Eylemi çalıştırmaz. */
    public static Answer decide(String base, String key, String model, List<String[]> turns, JSONArray tools, String note) throws Exception {
        return answer(send(base, key, model, turns, null, "image/jpeg", tools, note));
    }

    private static String send(String base, String key, String model, List<String[]> turns, String image, String mime,
                               JSONArray tools, String note) throws Exception {
        ApiException first;
        try { return once(base, key, model, turns, image, mime, tools, note); }
        catch (ApiException e) { first = e; }
        if (first.busy()) {
            Thread.sleep(1500);
            try { return once(base, key, model, turns, image, mime, tools, note); }
            catch (ApiException e) { first = e; }
        }
        // Kota model başına ayrıdır, yedek modelde hak kalmış olabilir
        if ((!first.busy() && first.code != 429) || model.equals(FALLBACK_MODEL)) throw first;
        try { return once(base, key, FALLBACK_MODEL, turns, image, mime, tools, note); }
        catch (ApiException other) { throw first; }
    }

    /** Eylem desteklemeyen modeller 400 döndürür; sohbet bozulmasın diye bir kez de eylemsiz denenir. */
    private static String once(String base, String key, String model, List<String[]> turns, String image, String mime,
                               JSONArray tools, String note) throws Exception {
        try { return post(base, key, model, body(turns, image, mime, tools, note), mime); }
        catch (ApiException e) {
            if (tools == null || e.code != 400) throw e;
            return post(base, key, model, body(turns, image, mime), mime);
        }
    }

    /** Google'ın hata açıklaması; yalnızca kota hatasında gösterilir, anahtar gizlenir. */
    private static String detail(HttpURLConnection c, String key) {
        try {
            InputStream in = c.getErrorStream();
            ByteArrayOutputStream out = new ByteArrayOutputStream();
            try {
                byte[] buf = new byte[4096];
                for (int n; out.size() < 65536 && (n = in.read(buf)) > 0;) out.write(buf, 0, n);
            } finally { in.close(); }
            String m = new JSONObject(out.toString("UTF-8")).getJSONObject("error").getString("message")
                    .replace(key, "***").trim();
            return m.length() > 400 ? m.substring(0, 400) + "…" : m;
        } catch (Exception e) { return ""; }
    }

    /** Anahtarın sohbet için kullanabildiği modeller, Google'ın sırasıyla. */
    public static List<String> models(String base, String key) throws Exception {
        if (!key.matches("[!-~]+")) throw new ApiException(error(401));
        HttpURLConnection c = (HttpURLConnection) new URL(base.substring(0, base.length() - 1) + "?pageSize=200").openConnection();
        c.setInstanceFollowRedirects(false);
        c.setConnectTimeout(15000);
        c.setReadTimeout(20000);
        c.setRequestProperty("x-goog-api-key", key);
        int code = c.getResponseCode();
        if (code != 200) throw new ApiException(code, "");
        return parseModels(read(c));
    }

    public static List<String> parseModels(String json) throws Exception {
        List<String> out = new java.util.ArrayList<String>();
        JSONArray all = new JSONObject(json).optJSONArray("models");
        for (int i = 0; all != null && i < all.length(); i++) {
            JSONObject m = all.getJSONObject(i);
            String id = m.optString("name").replaceFirst("^models/", "");
            if (!id.startsWith("gemini-") || !String.valueOf(m.optJSONArray("supportedGenerationMethods")).contains("\"generateContent\"")) continue;
            // Ses, görsel ve robot modelleri yazılı sohbet için değildir
            if (!id.matches(".*(image|tts|audio|live|embedding|robotics|computer|omni).*")) out.add(id);
        }
        return out;
    }

    /** Model kimliğinin okunur adı: gemini-flash-lite-latest → Gemini Flash-Lite. */
    public static String label(String model) {
        StringBuilder out = new StringBuilder();
        for (String part : model.replace("flash-lite", "flash~lite").split("-")) {
            if (part.isEmpty() || part.equals("latest")) continue;
            if (out.length() > 0) out.append(' ');
            for (String word : part.split("~")) {
                if (out.length() > 0 && out.charAt(out.length() - 1) != ' ') out.append('-');
                out.append(Character.toUpperCase(word.charAt(0))).append(word.substring(1));
            }
        }
        return out.length() == 0 ? model : out.toString();
    }

    private static String read(HttpURLConnection c) throws Exception {
        InputStream in = c.getInputStream();
        ByteArrayOutputStream out = new ByteArrayOutputStream();
        try {
            byte[] buf = new byte[4096];
            for (int n; (n = in.read(buf)) > 0;) out.write(buf, 0, n);
        } finally { in.close(); }
        return out.toString("UTF-8");
    }

    private static String post(String base, String key, String model, JSONObject body, String mime) throws Exception {
        if (!model.matches("[A-Za-z0-9._-]+")) throw new ApiException(error(404));
        if (!key.matches("[!-~]+")) throw new ApiException(error(401));
        HttpURLConnection c = (HttpURLConnection) new URL(base + model + ":generateContent").openConnection();
        c.setInstanceFollowRedirects(false);
        c.setRequestMethod("POST");
        c.setConnectTimeout(15000);
        c.setReadTimeout(mime.startsWith("audio") ? 180000 : 60000);
        c.setRequestProperty("Content-Type", "application/json; charset=utf-8");
        c.setRequestProperty("x-goog-api-key", key);
        c.setDoOutput(true);
        OutputStream os = c.getOutputStream();
        try { os.write(body.toString().getBytes("UTF-8")); } finally { os.close(); }
        int code = c.getResponseCode();
        if (code != 200) throw new ApiException(code, code == 429 ? detail(c, key) : "");
        return read(c);
    }
}
