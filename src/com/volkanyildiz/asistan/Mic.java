package com.volkanyildiz.asistan;

import android.content.Context;
import android.content.Intent;
import android.os.Bundle;
import android.speech.RecognitionListener;
import android.speech.RecognizerIntent;
import android.speech.SpeechRecognizer;
import java.util.ArrayList;

/** Uygulama içi mikrofon: ses seviyesi ve anlık metin verir. Ana iş parçacığında kullanılır. */
public final class Mic {
    public interface Callback {
        void level(float level);
        void partial(String text);
        void done(String text);
        void failed(String reason);
    }

    private SpeechRecognizer recognizer;

    public boolean listening() { return recognizer != null; }

    public void start(Context context, String language, final Callback callback) {
        cancel();
        recognizer = SpeechRecognizer.createSpeechRecognizer(context);
        final SpeechRecognizer mine = recognizer;
        recognizer.setRecognitionListener(new RecognitionListener() {
            public void onReadyForSpeech(Bundle b) { }
            public void onBeginningOfSpeech() { }
            public void onRmsChanged(float db) {
                if (mine == recognizer) callback.level(Math.max(0, Math.min(1, (db + 2) / 12)));
            }
            public void onBufferReceived(byte[] b) { }
            public void onEndOfSpeech() { }
            public void onEvent(int type, Bundle b) { }
            public void onPartialResults(Bundle b) {
                String s = first(b);
                if (mine == recognizer && s != null) callback.partial(s);
            }
            public void onResults(Bundle b) {
                if (mine != recognizer) return;
                cancel();
                String s = first(b);
                if (s != null) callback.done(s);
                else callback.failed("Sizi duyamadım.");
            }
            public void onError(int error) {
                if (mine != recognizer) return;
                cancel();
                if (error == SpeechRecognizer.ERROR_NO_MATCH || error == SpeechRecognizer.ERROR_SPEECH_TIMEOUT)
                    callback.failed("Sizi duyamadım.");
                else if (error == SpeechRecognizer.ERROR_NETWORK || error == SpeechRecognizer.ERROR_NETWORK_TIMEOUT)
                    callback.failed("Ses tanıma için internet bağlantısını kontrol edin.");
                else if (error == SpeechRecognizer.ERROR_INSUFFICIENT_PERMISSIONS)
                    callback.failed("Mikrofon izni eksik. Telefonun ayarlarından Google uygulamasının iznini de kontrol edin.");
                else callback.failed("Ses tanıma başlatılamadı. Tekrar deneyin.");
            }
        });
        Intent i = new Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH);
        i.putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM);
        i.putExtra(RecognizerIntent.EXTRA_LANGUAGE, language);
        i.putExtra(RecognizerIntent.EXTRA_PARTIAL_RESULTS, true);
        i.putExtra(RecognizerIntent.EXTRA_CALLING_PACKAGE, context.getPackageName());
        recognizer.startListening(i);
    }

    private static String first(Bundle b) {
        ArrayList<String> words = b == null ? null : b.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION);
        return words == null || words.isEmpty() || words.get(0).isEmpty() ? null : words.get(0);
    }

    public void cancel() {
        SpeechRecognizer r = recognizer;
        recognizer = null;
        if (r != null) r.destroy();
    }
}
