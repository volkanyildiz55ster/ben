package com.volkanyildiz.asistan;

import java.text.NumberFormat;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Calendar;
import java.util.Collections;
import java.util.Date;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.TimeZone;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;

/** Harcama, takip, rutin ve deprem için hesap ve çözümleme. Android'e bağımlı değildir, ayrı test edilir. */
public final class Daily {
    private static final Locale TR = new Locale("tr", "TR");

    // ---- harcama ----

    public static final String[] KINDS = {"Market", "Yemek", "Ulaşım", "Fatura", "Ev", "Sağlık", "Giyim", "Eğlence", "Diğer"};
    private static final String[] WORDS = {
        "market|bakkal|manav|kasap|pazara|migros|bim|a101|şok|carrefour",
        "yeme|kahve|kafe|restoran|lokanta|döner|pizza|çay|tatlı|fırın|ekmek|öğle|akşam yemeği|kahvaltı",
        "benzin|mazot|yakıt|taksi|otobüs|dolmuş|metro|uçak|bilet|otopark|köprü|hgs|ulaşım|akbil|tren",
        "fatura|elektrik|doğalgaz|internet|telefon|su parası|aidat",
        "kira|mobilya|tamir|temizlik|eşya",
        "eczane|ilaç|ilac|doktor|hastane|muayene|diş|sağlık",
        "kıyafet|giyim|ayakkabı|pantolon|gömlek|mont|elbise|tişört",
        "sinema|oyun|konser|tatil|netflix|spotify|eğlence|maç|kitap"};
    private static final Pattern AMOUNT = Pattern.compile("(?<![\\d.,])(\\d{1,3}(?:\\.\\d{3})+|\\d{1,8})(?:,(\\d{1,2}))?\\s*(bin|buçuk bin)?\\s*(?:lira(?:yı|ya|lık)?|tl|₺)(?![a-zçğıöşü])");

    public static final class Spend {
        /** Kuruş olarak tutar. */
        public long cents;
        public int kind;
        public String note;
    }

    /** "markete 450 lira verdim" gibi cümleyi okur; tutar yoksa null. */
    public static Spend spend(String input) {
        String c = input.toLowerCase(TR);
        Matcher m = AMOUNT.matcher(c);
        if (!m.find()) return null;
        Spend s = new Spend();
        long whole = Long.parseLong(m.group(1).replace(".", ""));
        String part = m.group(2) == null ? "00" : m.group(2).length() == 1 ? m.group(2) + "0" : m.group(2);
        s.cents = whole * 100 + Long.parseLong(part);
        if (m.group(3) != null) s.cents = s.cents * 1000 + (m.group(3).startsWith("buçuk") ? 50000 : 0);
        if (s.cents <= 0 || s.cents > 100000000000L) return null;
        String rest = (c.substring(0, m.start()) + " " + c.substring(m.end()))
                .replaceAll("(^|\\s)(bugün|dün|az önce|şimdi|harcadım|verdim|ödedim|gitti|harcama|harcamalara|harcamalarıma|ekle|kaydet|için|tane|ben|de|da)(?=[\\s.,!]|$)", " ")
                .replaceAll("[.,!]", " ").replaceAll("\\s+", " ").trim();
        s.kind = kind(rest);
        s.note = rest.isEmpty() ? KINDS[s.kind] : rest;
        return s;
    }

    public static int kind(String text) {
        for (int i = 0; i < WORDS.length; i++) if (Pattern.compile("(^|\\s)(" + WORDS[i] + ")").matcher(text.toLowerCase(TR)).find()) return i;
        return KINDS.length - 1;
    }

    public static String money(long cents) {
        NumberFormat f = NumberFormat.getNumberInstance(TR);
        f.setMinimumFractionDigits(cents % 100 == 0 ? 0 : 2);
        f.setMaximumFractionDigits(2);
        return f.format(cents / 100.0) + " TL";
    }

    /** totals: KINDS sırasıyla kuruş toplamları. */
    public static String spendText(long[] totals, String when) {
        long sum = 0;
        for (long t : totals) sum += t;
        if (sum == 0) return when + " kayıtlı harcamanız yok. Örnek: markete 450 lira verdim.";
        StringBuilder b = new StringBuilder(when + " toplam " + money(sum) + " harcadınız.");
        boolean[] used = new boolean[totals.length];
        for (int n = 0; n < totals.length; n++) {
            int top = -1;
            for (int i = 0; i < totals.length; i++) if (!used[i] && totals[i] > 0 && (top < 0 || totals[i] > totals[top])) top = i;
            if (top < 0) break;
            used[top] = true;
            b.append('\n').append(KINDS[top]).append(": ").append(money(totals[top]));
        }
        return b.toString();
    }

    // ---- takip ----

    /** Yerel takvim günü, 20270101 biçiminde. */
    public static int day(long time) {
        Calendar c = Calendar.getInstance();
        c.setTimeInMillis(time);
        return number(c);
    }

    private static int number(Calendar c) { return c.get(Calendar.YEAR) * 10000 + (c.get(Calendar.MONTH) + 1) * 100 + c.get(Calendar.DAY_OF_MONTH); }

    /** Aksatmadan yapılan gün sayısı. Yalnızca takip günleri sayılır; bugün henüz yapılmadıysa seri bozulmaz. */
    public static int streak(Set<Integer> done, int days, long now) {
        Calendar c = Calendar.getInstance();
        c.setTimeInMillis(now);
        c.set(Calendar.HOUR_OF_DAY, 12);
        int count = 0;
        for (int i = 0; i < 3650; i++, c.add(Calendar.DAY_OF_MONTH, -1)) {
            if (done.contains(number(c))) count++;
            else if (i > 0 && (days & 1 << (c.get(Calendar.DAY_OF_WEEK) - 1)) != 0) break;
        }
        return count;
    }

    /** "tansiyon ilacını" -> "tansiyon ilacı", "su içmeyi" -> "su içmek". */
    public static String habitName(String said) {
        return said.trim().replaceAll("(?iu)(ilacı|hapı)nı$", "$1").replaceAll("(?iu)mayı$", "mak").replaceAll("(?iu)meyi$", "mek");
    }

    /** "ilacımı aldım" cümlesindeki takip; yoksa -1. Yalnızca "ilacımı aldım" dendiyse ve tek ilaç varsa odur, birkaç tane varsa -2. Ad tek kelimede kök olarak aranır. */
    public static int match(String said, List<String> names) {
        String c = " " + said.toLowerCase(TR).replaceAll("[^a-zçğıöşü0-9]+", " ").trim() + " ";
        int best = -1, score = 0;
        for (int i = 0; i < names.size(); i++) {
            int found = 0;
            boolean all = true;
            for (String w : names.get(i).toLowerCase(TR).split("[^a-zçğıöşü0-9]+")) {
                if (w.length() < 2 || w.matches("(ilacı|ilacımı|ilaç|almak|al|iç|içmek|yap|yapmak)") && names.get(i).trim().contains(" ")) continue;
                if (c.contains(" " + root(w))) found += w.length(); else all = false;
            }
            if (all && found > score) { score = found; best = i; }
        }
        if (best >= 0 || !c.replaceAll(" (?:bugün|bu|sabah|akşam|ki|ben|ilaç|ilacı|ilacımı|ilaçlarımı|aldım|içtim|aldim)(?= )", "").trim().isEmpty()) return best;
        for (int i = 0; i < names.size(); i++) if (names.get(i).toLowerCase(TR).matches(".*ila[cç].*")) {
            if (best >= 0) return -2;
            best = i;
        }
        return best;
    }

    private static String root(String w) {
        w = w.replaceAll("(ımı|imi|umu|ümü|ını|ini|unu|ünü)$", "");
        if (w.endsWith("ç")) w = w.substring(0, w.length() - 1);
        else if (w.endsWith("c")) w = w.substring(0, w.length() - 1);
        return w;
    }

    // ---- rutin ----

    public static final class Routine {
        public String name;
        public final List<String> steps = new ArrayList<String>();
        public Routine(String name, String... steps) {
            this.name = name;
            Collections.addAll(this.steps, steps);
        }
    }

    public static final int MAX_STEPS = 10;

    public static List<Routine> routines(String json) {
        List<Routine> out = new ArrayList<Routine>();
        if (!json.isEmpty()) try {
            JSONArray a = new JSONArray(json);
            for (int i = 0; i < a.length(); i++) {
                Routine r = new Routine(a.getJSONObject(i).getString("ad"));
                JSONArray steps = a.getJSONObject(i).getJSONArray("adimlar");
                for (int j = 0; j < steps.length() && j < MAX_STEPS; j++) r.steps.add(steps.getString(j));
                out.add(r);
            }
            return out;
        } catch (JSONException e) { out.clear(); }
        out.add(new Routine("Günaydın", "günlük özet", "haberler"));
        out.add(new Routine("İyi geceler", "söyle İyi geceler Volkan. Yarına bakalım.", "yarın ne var"));
        out.add(new Routine("Evden çıkıyorum", "söyle Anahtarını, cüzdanını ve telefonunu almayı unutma.", "durum raporu"));
        return out;
    }

    public static String routines(List<Routine> list) {
        JSONArray a = new JSONArray();
        try {
            for (Routine r : list) a.put(new JSONObject().put("ad", r.name).put("adimlar", new JSONArray(r.steps)));
        } catch (JSONException e) { throw new IllegalStateException(e); }
        return a.toString();
    }

    private static String plain(String s) { return s.toLowerCase(TR).replaceAll("[^a-zçğıöşü0-9]+", " ").trim(); }

    /** Söylenen, rutinin adıyla aynıysa o rutin (sonda "yıldız" ya da "rutini" olabilir). */
    public static Routine routine(String said, List<Routine> list) {
        String c = plain(said).replaceAll(" (yıldız|rutini|rutinini)( başlat| çalıştır)?$", "");
        for (Routine r : list) if (!plain(r.name).isEmpty() && plain(r.name).equals(c)) return r;
        return null;
    }

    // ---- deprem ----

    /** AFAD'ın herkese açık servisi. Konum gönderilmez; yakındakiler telefonda ayıklanır. */
    public static String quakeUrl(long now, int hours, double min) {
        SimpleDateFormat f = new SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss", Locale.US);
        f.setTimeZone(TimeZone.getTimeZone("UTC"));
        return "https://deprem.afad.gov.tr/apiv2/event/filter?start=" + f.format(new Date(now - hours * 3600000L))
                + "&end=" + f.format(new Date(now + 3600000L)) + "&minmag=" + min + "&orderby=timedesc&limit=300";
    }

    public static final class Quake {
        public String id, place;
        public double lat, lon, size, depth;
        public long time;
        /** Kayıtlı konuma uzaklık; konum yoksa -1. */
        public int km = -1;
    }

    /** En yeni başta. AFAD zamanı UTC'dir. here null ise uzaklık hesaplanmaz. */
    public static List<Quake> quakes(String json, double[] here) throws JSONException {
        List<Quake> out = new ArrayList<Quake>();
        JSONArray a = new JSONArray(json);
        SimpleDateFormat f = new SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss", Locale.US);
        f.setTimeZone(TimeZone.getTimeZone("UTC"));
        for (int i = 0; i < a.length(); i++) try {
            JSONObject o = a.getJSONObject(i);
            Quake q = new Quake();
            q.id = o.getString("eventID");
            q.place = o.optString("location", "");
            q.lat = o.getDouble("latitude");
            q.lon = o.getDouble("longitude");
            q.size = o.getDouble("magnitude");
            q.depth = o.optDouble("depth", 0);
            q.time = f.parse(o.getString("date")).getTime();
            if (here != null) q.km = (int) Math.round(distance(here[0], here[1], q.lat, q.lon));
            out.add(q);
        } catch (JSONException e) { /* eksik kayıt atlanır */ }
        catch (java.text.ParseException e) { /* eksik kayıt atlanır */ }
        Collections.sort(out, new java.util.Comparator<Quake>() {
            public int compare(Quake x, Quake y) { return Long.compare(y.time, x.time); }
        });
        return out;
    }

    public static double distance(double lat1, double lon1, double lat2, double lon2) {
        double a = Math.toRadians(lat2 - lat1), b = Math.toRadians(lon2 - lon1);
        double h = Math.pow(Math.sin(a / 2), 2) + Math.cos(Math.toRadians(lat1)) * Math.cos(Math.toRadians(lat2)) * Math.pow(Math.sin(b / 2), 2);
        return 12742 * Math.asin(Math.min(1, Math.sqrt(h)));
    }

    /** km ve büyüklük sınırına uyanlar; konum yoksa yalnızca büyüklüğe bakılır. */
    public static List<Quake> near(List<Quake> all, int km, double size) {
        List<Quake> out = new ArrayList<Quake>();
        for (Quake q : all) if (q.size >= size && (q.km < 0 || q.km <= km)) out.add(q);
        return out;
    }

    public static String describe(Quake q, long now) {
        long min = Math.max(0, (now - q.time) / 60000);
        String ago = min < 1 ? "az önce" : min < 60 ? min + " dakika önce" : min < 1440 ? min / 60 + " saat önce"
                : new SimpleDateFormat("d MMMM HH:mm", TR).format(new Date(q.time));
        return String.format(TR, "%.1f", q.size) + " büyüklüğünde, " + q.place + (q.km >= 0 ? ", size " + q.km + " km" : "") + ", " + ago;
    }
}
