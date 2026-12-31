package com.volkanyildiz.asistan;

import java.util.ArrayList;
import java.util.List;

/** Yanıtı insan konuşmasına yakın okumak için cümlelere böler; her cümlenin duraksaması ve tonu ayrıdır. */
public final class Speech {
    public static List<String> sentences(String text) {
        List<String> out = new ArrayList<String>();
        // Emoji ve işaretler sesli okunmaz
        String clean = text.replaceAll("[\\x{1F000}-\\x{1FAFF}\\x{2600}-\\x{27BF}\\x{FE0F}\\x{200D}*#_`]", "");
        for (String s : clean.split("(?<=[.!?…])\\s+|\\n+")) {
            s = s.trim();
            if (s.isEmpty()) continue;
            // Motorun tek seferde okuyabileceğinden uzun parçalar boşluktan bölünür
            while (s.length() > 3000) {
                int cut = s.lastIndexOf(' ', 3000);
                if (cut <= 0) cut = 3000;
                out.add(s.substring(0, cut));
                s = s.substring(cut).trim();
            }
            out.add(s);
        }
        return out;
    }

    /** Cümleden sonra beklenecek süre (ms). */
    public static int pause(String sentence) { return sentence.endsWith("…") || sentence.endsWith("...") ? 420 : 220; }

    /** Soru ve ünlemde ton hafifçe yükselir; diğer cümleler sırayla çok az değişir. */
    public static float tone(String sentence, int index) {
        return sentence.endsWith("?") ? 1.05f : sentence.endsWith("!") ? 1.03f : index % 2 == 0 ? 1f : .98f;
    }
}
