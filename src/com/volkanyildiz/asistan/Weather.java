package com.volkanyildiz.asistan;

import org.json.JSONArray;
import org.json.JSONObject;
import java.io.ByteArrayOutputStream;
import java.io.InputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.net.URLEncoder;
import java.util.Locale;

/** Open-Meteo hava verisi (CC BY 4.0, ticari olmayan kullanım). */
public final class Weather {
    public static final int CLEAR = 0, CLOUD = 1, FOG = 2, RAIN = 3, SNOW = 4, STORM = 5;

    public String place = "";
    public double temp, feels, wind, uv;
    public int humidity, code, windDir;
    public boolean day;
    public String sunrise = "", sunset = "", now = "";
    public String[] hTime, dDate;
    public double[] hTemp, dMax, dMin;
    public int[] hCode, hRain, dCode, dRain;

    public static int category(int c) {
        if (c <= 1) return CLEAR;
        if (c <= 3) return CLOUD;
        if (c <= 48) return FOG;
        if (c >= 95) return STORM;
        if ((c >= 71 && c <= 77) || c == 85 || c == 86) return SNOW;
        return RAIN;
    }

    public static String describe(int c) {
        if (c == 0) return "açık";
        if (c == 1) return "az bulutlu";
        if (c == 2) return "parçalı bulutlu";
        if (c == 3) return "kapalı";
        switch (category(c)) {
            case FOG: return "sisli";
            case STORM: return "gök gürültülü fırtına";
            case SNOW: return "kar yağışlı";
            default: return c < 60 ? "çisentili" : "yağmurlu";
        }
    }

    public static Weather parse(String json, String place) throws Exception {
        JSONObject root = new JSONObject(json);
        JSONObject c = root.getJSONObject("current"), h = root.getJSONObject("hourly"), d = root.getJSONObject("daily");
        Weather w = new Weather();
        w.place = place;
        w.temp = c.getDouble("temperature_2m");
        w.feels = c.optDouble("apparent_temperature", w.temp);
        w.humidity = c.optInt("relative_humidity_2m");
        w.code = c.optInt("weather_code");
        w.wind = c.optDouble("wind_speed_10m", 0);
        w.windDir = c.optInt("wind_direction_10m");
        w.day = c.optInt("is_day", 1) == 1;
        w.now = c.optString("time");
        JSONArray t = h.getJSONArray("time");
        int n = t.length();
        w.hTime = new String[n]; w.hTemp = new double[n]; w.hCode = new int[n]; w.hRain = new int[n];
        for (int i = 0; i < n; i++) {
            w.hTime[i] = clock(t.getString(i));
            w.hTemp[i] = h.getJSONArray("temperature_2m").optDouble(i, w.temp);
            w.hCode[i] = h.getJSONArray("weather_code").optInt(i);
            w.hRain[i] = h.getJSONArray("precipitation_probability").optInt(i);
        }
        t = d.getJSONArray("time");
        n = t.length();
        w.dDate = new String[n]; w.dMax = new double[n]; w.dMin = new double[n]; w.dCode = new int[n]; w.dRain = new int[n];
        for (int i = 0; i < n; i++) {
            w.dDate[i] = t.getString(i);
            w.dMax[i] = d.getJSONArray("temperature_2m_max").optDouble(i, w.temp);
            w.dMin[i] = d.getJSONArray("temperature_2m_min").optDouble(i, w.temp);
            w.dCode[i] = d.getJSONArray("weather_code").optInt(i);
            w.dRain[i] = d.getJSONArray("precipitation_probability_max").optInt(i);
        }
        w.sunrise = clock(d.getJSONArray("sunrise").optString(0));
        w.sunset = clock(d.getJSONArray("sunset").optString(0));
        w.uv = d.getJSONArray("uv_index_max").optDouble(0, 0);
        return w;
    }

    private static String clock(String iso) {
        int i = iso.indexOf('T');
        return i < 0 ? iso : iso.substring(i + 1);
    }

    private static String deg(double v) { return Math.round(v) + " derece"; }

    public String advice() {
        StringBuilder s = new StringBuilder();
        int cat = category(code), rain = dRain.length > 0 ? dRain[0] : 0;
        if (cat == RAIN || cat == STORM || rain >= 50) s.append("Şemsiye almayı unutmayın. ");
        if (feels < 8) s.append("Sıkı giyinin. ");
        if (feels > 30) s.append("Bol su için. ");
        if (uv >= 6) s.append("Güneş kremi kullanın. ");
        return s.toString().trim();
    }

    /** tab: 0 şimdi, 1 saatlik, 2 yarın/günlük, 3 detay. */
    public String summary(int tab) {
        if (tab == 1) {
            int rain = 0;
            for (int i = 0; i < Math.min(12, hRain.length); i++) rain = Math.max(rain, hRain[i]);
            return place + ": önümüzdeki 12 saatte en yüksek yağış olasılığı yüzde " + rain + ".";
        }
        if (tab == 2 && dDate.length > 1)
            return place + ": yarın " + describe(dCode[1]) + ", en yüksek " + deg(dMax[1]) + ", en düşük " + deg(dMin[1]) + ".";
        if (tab == 3)
            return place + ": nem yüzde " + humidity + ", rüzgar saatte " + Math.round(wind) + " kilometre, UV indeksi " + Math.round(uv) + ".";
        return (place + ": şu an " + deg(temp) + ", " + describe(code) + ". Hissedilen " + deg(feels) + ". " + advice()).trim();
    }

    public static String forecastUrl(double lat, double lon) {
        return String.format(Locale.US, "https://api.open-meteo.com/v1/forecast?latitude=%.3f&longitude=%.3f"
                + "&current=temperature_2m,relative_humidity_2m,apparent_temperature,weather_code,wind_speed_10m,wind_direction_10m,is_day"
                + "&hourly=temperature_2m,weather_code,precipitation_probability"
                + "&daily=weather_code,temperature_2m_max,temperature_2m_min,precipitation_probability_max,sunrise,sunset,uv_index_max"
                + "&timezone=auto&forecast_days=7&forecast_hours=24", lat, lon);
    }

    static String get(String address) throws Exception {
        HttpURLConnection c = (HttpURLConnection) new URL(address).openConnection();
        c.setConnectTimeout(10000);
        c.setReadTimeout(15000);
        InputStream in = c.getInputStream();
        ByteArrayOutputStream out = new ByteArrayOutputStream();
        try {
            byte[] buf = new byte[4096];
            for (int n; (n = in.read(buf)) > 0 && out.size() < 1000000;) out.write(buf, 0, n);
        } finally { in.close(); }
        return out.toString("UTF-8");
    }

    public static Weather fetch(double lat, double lon, String place) throws Exception {
        return parse(get(forecastUrl(lat, lon)), place);
    }

    /** Şehir arar. "ankarada" gibi ekli yazımı da dener. Bulunamazsa null. Dönen: {ad, enlem, boylam} */
    public static String[] find(String name) throws Exception {
        String[] tries = {name, name.replaceAll("(da|de|ta|te)$", "")};
        for (String n : tries) {
            if (n.length() < 2) continue;
            String json = get("https://geocoding-api.open-meteo.com/v1/search?count=1&language=tr&name=" + URLEncoder.encode(n, "UTF-8"));
            JSONArray r = new JSONObject(json).optJSONArray("results");
            if (r != null && r.length() > 0) {
                JSONObject o = r.getJSONObject(0);
                return new String[]{o.getString("name"), String.valueOf(o.getDouble("latitude")), String.valueOf(o.getDouble("longitude"))};
            }
            if (tries[1].equals(tries[0])) break;
        }
        return null;
    }
}
