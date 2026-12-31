package com.volkanyildiz.asistan;

import java.util.ArrayList;
import java.util.List;

/** Halkadaki uygulamaların sırası ve halka geometrisi. Android'e bağımlı değildir. */
public final class RingStore {
    public static final int MAX = 16, DEFAULT = 12;

    public static List<String> parse(String stored) {
        List<String> out = new ArrayList<String>();
        for (String line : stored.split("\n"))
            if (line.indexOf('/') > 0 && !out.contains(line) && out.size() < MAX) out.add(line);
        return out;
    }

    public static String join(List<String> keys) {
        StringBuilder b = new StringBuilder();
        for (String k : keys) b.append(k).append('\n');
        return b.toString();
    }

    /** Seçimde kalanlar eski sırasıyla durur, yeniler sona eklenir. */
    public static List<String> merge(List<String> old, List<String> chosen) {
        List<String> out = new ArrayList<String>();
        for (String k : old) if (chosen.contains(k)) out.add(k);
        for (String k : chosen) if (!out.contains(k) && out.size() < MAX) out.add(k);
        return out;
    }

    public static void move(List<String> keys, int from, int to) {
        if (from >= 0 && from < keys.size() && to >= 0 && to < keys.size()) keys.add(to, keys.remove(from));
    }

    /** i. simgenin açısı (derece); 0 sağ, -90 üst. */
    public static float angle(int i, int count, float offset) {
        return -90 + offset + 360f * i / Math.max(1, count);
    }

    /** Verilen açıya en yakın sıra numarası. */
    public static int slot(float degrees, int count, float offset) {
        if (count <= 0) return 0;
        float turn = ((degrees + 90 - offset) % 360 + 360) % 360;
        return Math.round(turn / (360f / count)) % count;
    }

    /** İki açı arasındaki en kısa fark, -180..180. */
    public static float delta(float from, float to) {
        return ((to - from) % 360 + 540) % 360 - 180;
    }
}
