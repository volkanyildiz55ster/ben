package com.volkanyildiz.asistan;

import java.io.*;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Date;
import java.util.List;
import java.util.Locale;

/**
 * Eski metin dosyası biçimi (her satır "tarih\tmetin"): 31.0'dan itibaren geçmiş SQLite'ta (Db) tutulur,
 * bu sınıf eski kayıtları okur ve konuşma sınırını hesaplar.
 */
public final class History {
    static final int LIMIT = 1000;

    public static synchronized void add(File file, String line) {
        try {
            String time = new SimpleDateFormat("dd.MM.yyyy HH:mm", Locale.US).format(new Date());
            Writer w = new OutputStreamWriter(new FileOutputStream(file, true), "UTF-8");
            try { w.write(time + "\t" + line.replace("\\", "\\\\").replace("\n", "\\n") + "\n"); }
            finally { w.close(); }
            if (file.length() > 300000) trim(file);
        } catch (IOException e) { /* geçmiş yazılamazsa sohbet devam eder */ }
    }

    private static void trim(File file) throws IOException {
        List<String> all = raw(file);
        Writer w = new OutputStreamWriter(new FileOutputStream(file), "UTF-8");
        try { for (int i = Math.max(0, all.size() - LIMIT / 2); i < all.size(); i++) w.write(all.get(i) + "\n"); }
        finally { w.close(); }
    }

    private static List<String> raw(File file) throws IOException {
        List<String> out = new ArrayList<String>();
        if (!file.exists()) return out;
        BufferedReader r = new BufferedReader(new InputStreamReader(new FileInputStream(file), "UTF-8"));
        try { for (String s; (s = r.readLine()) != null;) out.add(s); }
        finally { r.close(); }
        return out;
    }

    /** En yeni kayıt başta; query boşsa tümü. */
    public static synchronized List<String> search(File file, String query) {
        List<String> out = new ArrayList<String>();
        Locale tr = new Locale("tr", "TR");
        String q = query.toLowerCase(tr);
        try {
            List<String> all = raw(file);
            for (int i = all.size() - 1; i >= 0 && out.size() < LIMIT; i--) {
                String s = unescape(all.get(i));
                if (s.toLowerCase(tr).contains(q)) out.add(s);
            }
        } catch (IOException e) { /* boş liste */ }
        return out;
    }

    /** Eskiden yeniye {tarih, metin} çiftleri. */
    static List<String[]> entries(File file) throws IOException {
        List<String[]> out = new ArrayList<String[]>();
        for (String s : raw(file)) {
            int tab = s.indexOf('\t');
            if (tab > 0) out.add(new String[]{s.substring(0, tab), unescape(s.substring(tab + 1))});
        }
        return out;
    }

    /** Arada 30 dakikadan uzun boşluk olmayan mesajlar tek konuşmadır; {ilk, son} sırasını döner. */
    public static int[] conversation(long[] times, int at) {
        long gap = 30 * 60000L;
        int from = at, to = at;
        while (from > 0 && times[from] - times[from - 1] <= gap) from--;
        while (to < times.length - 1 && times[to + 1] - times[to] <= gap) to++;
        return new int[]{from, to};
    }

    /**
     * Kayıtların konuşma sıraları (eskiden yeniye). talks: konuşma kimliği; 0 olan eski kayıtlar yarım saatlik boşluklara
     * göre ayrılır. Aynı kimlik, araya başka konuşma girse de tek konuşmadır.
     */
    public static int[] groups(long[] times, long[] talks) {
        int[] out = new int[times.length];
        java.util.HashMap<Long, Integer> known = new java.util.HashMap<Long, Integer>();
        int next = 0, old = -1;
        for (int i = 0; i < times.length; i++) {
            if (talks[i] == 0) {
                if (old < 0 || times[i] - times[old] > 30 * 60000L) out[i] = next++;
                else out[i] = out[old];
                old = i;
                continue;
            }
            Integer at = known.get(talks[i]);
            if (at == null) known.put(talks[i], at = next++);
            out[i] = at;
        }
        return out;
    }

    /** Konuşmanın listedeki adı: ilk kullanıcı mesajı. */
    public static String title(String line) {
        String s = (line.startsWith("Siz: ") ? line.substring(5) : line.startsWith("Asistan: ") ? line.substring(9) : line)
                .replaceAll("\\s+", " ").trim();
        return s.length() > 60 ? s.substring(0, 59).trim() + "…" : s;
    }

    private static String unescape(String s) {
        StringBuilder b = new StringBuilder();
        for (int i = 0; i < s.length(); i++) {
            char c = s.charAt(i);
            if (c == '\\' && i + 1 < s.length()) {
                char n = s.charAt(++i);
                b.append(n == 'n' ? '\n' : n);
            } else b.append(c == '\t' ? '\n' : c);
        }
        return b.toString();
    }
}
