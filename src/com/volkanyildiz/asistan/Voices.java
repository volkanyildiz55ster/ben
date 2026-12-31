package com.volkanyildiz.asistan;

import android.content.SharedPreferences;
import android.speech.tts.TextToSpeech;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Locale;

/** Ses ayarları: hız, ton, Türkçe ses seçimi. */
final class Voices {
    static final Locale TR = new Locale("tr", "TR");

    static List<String> turkish(TextToSpeech tts) {
        List<String> names = new ArrayList<String>();
        try {
            for (android.speech.tts.Voice v : tts.getVoices())
                if (v.getLocale().getLanguage().equals("tr")) names.add(v.getName());
        } catch (RuntimeException e) { /* bazı ses motorları liste vermez */ }
        Collections.sort(names);
        return names;
    }

    static boolean apply(TextToSpeech tts, SharedPreferences prefs) {
        boolean ok = tts.setLanguage(TR) >= TextToSpeech.LANG_AVAILABLE;
        String wanted = prefs.getString("voiceName", "");
        if (ok && !wanted.isEmpty()) {
            try {
                for (android.speech.tts.Voice v : tts.getVoices())
                    if (v.getName().equals(wanted)) tts.setVoice(v);
            } catch (RuntimeException e) { /* varsayılan ses kullanılır */ }
        }
        tts.setSpeechRate(prefs.getFloat("rate", 1f));
        tts.setPitch(prefs.getFloat("pitch", 1f));
        return ok;
    }
}
