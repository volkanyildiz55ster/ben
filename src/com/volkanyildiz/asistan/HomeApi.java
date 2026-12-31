package com.volkanyildiz.asistan;

import java.io.IOException;
import java.io.OutputStream;
import java.net.HttpURLConnection;
import java.net.URI;
import java.net.URL;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/** Home Assistant REST API ve sesli akıllı ev komutlarının çözümlenmesi. */
public final class HomeApi {
    public static final class Device {
        public final String name, entity;
        Device(String name, String entity) { this.name = name; this.entity = entity; }
    }

    public static final class Command {
        public Device device;
        public boolean on;
        /** Kilit, alarm, garaj gibi cihazlarda işlemden önce onay istenir. */
        public boolean security;
        public String domain, service;
    }

    private static final Locale TR = new Locale("tr", "TR");

    /** Her satır "Ad = entity_id". Hatalı satırlar atlanır. */
    public static List<Device> devices(String text) {
        List<Device> out = new ArrayList<Device>();
        for (String line : text.split("\n")) {
            int at = line.indexOf('=');
            if (at < 1) continue;
            String name = line.substring(0, at).trim(), entity = line.substring(at + 1).trim();
            if (!name.isEmpty() && entity.matches("[a-z0-9_]+\\.[a-z0-9_]+")) out.add(new Device(name, entity));
        }
        return out;
    }

    /** Komut listedeki bir cihaza uymuyorsa null; o zaman asistanın diğer komutları çalışır. */
    public static Command match(String input, List<Device> devices) {
        String c = input.toLowerCase(TR).replaceAll("[?!.,]", " ").replaceAll("['’]", "").replaceAll("\\s+", " ").trim();
        c = c.replaceFirst(" (lütfen|misin|mısın)$", "").replaceFirst("^lütfen ", "");
        java.util.regex.Matcher verb = java.util.regex.Pattern
                .compile("^(.+?) (kilitle|aç|yak|çalıştır|başlat|kapat|kapa|söndür|durdur)$").matcher(c);
        if (!verb.find()) return null;
        String what = verb.group(1), action = verb.group(2);
        String[] spoken = what.split(" ");
        Device best = null;
        int words = 0;
        for (Device d : devices) {
            String[] name = d.name.toLowerCase(TR).replaceAll("['’]", "").trim().split("\\s+");
            if (name.length == spoken.length && name.length > words && same(name, spoken)) {
                best = d;
                words = name.length;
            }
        }
        if (best == null) return null;
        Command out = new Command();
        out.device = best;
        out.on = !action.matches("kapat|kapa|söndür|durdur|kilitle");
        String domain = best.entity.substring(0, best.entity.indexOf('.'));
        if (action.equals("kilitle") && !domain.equals("lock")) return null;
        out.security = domain.equals("lock") || domain.equals("alarm_control_panel") || domain.equals("cover")
                || (best.name + " " + best.entity).toLowerCase(TR).matches(".*(kapı|kapi|kilit|kilid|alarm|garaj|garage|door|lock|kasa|siren|vana|gaz).*");
        if (domain.equals("lock")) {
            out.domain = "lock";
            // "kilidi kapat" kilitler, "aç" kilidi açar
            out.service = out.on ? "unlock" : "lock";
        } else if (domain.equals("cover")) {
            out.domain = "cover";
            out.service = out.on ? "open_cover" : "close_cover";
        } else if (domain.equals("alarm_control_panel")) {
            out.domain = domain;
            out.service = out.on ? "alarm_arm_away" : "alarm_disarm";
        } else if (domain.equals("scene") || domain.equals("script")) {
            if (!out.on) return null;
            out.domain = domain;
            out.service = "turn_on";
        } else {
            out.domain = "homeassistant";
            out.service = out.on ? "turn_on" : "turn_off";
        }
        return out;
    }

    /** "ışığını" ↔ "ışığı", "prizi" ↔ "priz", "kilidini" ↔ "kilidi" */
    private static boolean same(String[] name, String[] spoken) {
        for (int i = 0; i < name.length; i++) {
            if (spoken[i].equals(name[i])) continue;
            String stem = name[i];
            if (stem.length() > 3) stem = stem.replaceFirst("(s[ıiuü]|[ıiuü])$", "");
            boolean found = false;
            for (String s : new String[]{name[i], stem, last(stem, "kptç", "ğbdc"), last(stem, "ğbdc", "kptç")})
                if (spoken[i].startsWith(s) && spoken[i].substring(s.length())
                        .matches("([ıiuü]|y[ıiuü]|s[ıiuü]|n[ıiuü]|s[ıiuü]n[ıiuü]|[ıiuü]n[ıiuü])?")) found = true;
            if (!found) return false;
        }
        return true;
    }

    private static String last(String s, String from, String to) {
        if (s.isEmpty()) return s;
        int at = from.indexOf(s.charAt(s.length() - 1));
        return at < 0 ? s : s.substring(0, s.length() - 1) + to.charAt(at);
    }

    public static boolean confirmed(String answer) {
        return answer.toLowerCase(TR).replaceAll("[?!.,]", "").trim().matches("(evet )?(onaylıyorum|onayla)|evet");
    }

    /**
     * Adresi denetler ve sondaki "/" olmadan döner. Şifresiz http yalnızca ev ağı adresine izinlidir,
     * yoksa erişim anahtarı internette açık gider. Uygun değilse null.
     */
    public static String base(String address) {
        try {
            URI u = new URI(address.trim().replaceAll("/+$", ""));
            String host = u.getHost(), scheme = u.getScheme();
            if (host == null || scheme == null || u.getUserInfo() != null || u.getQuery() != null || u.getFragment() != null) return null;
            if (scheme.equalsIgnoreCase("https")) return u.toString();
            if (!scheme.equalsIgnoreCase("http")) return null;
            String h = host.toLowerCase(Locale.US);
            boolean local = h.matches("(10|127)(\\.\\d{1,3}){3}|192\\.168(\\.\\d{1,3}){2}|172\\.(1[6-9]|2\\d|3[01])(\\.\\d{1,3}){2}")
                    || h.endsWith(".local") || h.endsWith(".lan") || h.endsWith(".home.arpa");
            return local ? u.toString() : null;
        } catch (java.net.URISyntaxException e) { return null; }
    }

    /** json null ise GET. Yönlendirme izlenmez; anahtar başka adrese gitmez. */
    static void send(String base, String token, String path, String json) throws IOException {
        HttpURLConnection c = (HttpURLConnection) new URL(base + path).openConnection();
        c.setConnectTimeout(6000);
        c.setReadTimeout(10000);
        c.setInstanceFollowRedirects(false);
        try {
            c.setRequestProperty("Authorization", "Bearer " + token);
            if (json != null) {
                c.setDoOutput(true);
                c.setRequestProperty("Content-Type", "application/json");
                OutputStream out = c.getOutputStream();
                try { out.write(json.getBytes("UTF-8")); }
                finally { out.close(); }
            }
            int code = c.getResponseCode();
            if (code == 401 || code == 403) throw new IOException("Erişim anahtarı kabul edilmedi.");
            if (code != 200 && code != 201) throw new IOException("Sunucu " + code + " yanıtı verdi.");
        } finally { c.disconnect(); }
    }
}
