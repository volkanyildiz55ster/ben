package com.volkanyildiz.asistan;

import android.app.Activity;
import android.content.Context;
import android.content.SharedPreferences;
import android.graphics.*;
import android.media.AudioManager;
import android.os.Bundle;
import android.os.Handler;
import android.os.SystemClock;
import android.speech.tts.TextToSpeech;
import android.view.View;
import android.view.Window;
import java.util.Locale;

/** Modelin kısa tanıtım animasyonu (kodla çizilir) ve kendi ses tonuyla selamı. Dokununca kapanır. */
public class PersonaIntroActivity extends Activity {
    private TextToSpeech tts;
    private final Handler handler = new Handler();

    private static final String[] HELLO = {"Merhaba, ben Atlas. Size nasıl yardımcı olabilirim?",
            "Bekçi devrede. Sistemler kontrol altında.", "Ben Titan. Bütün yetenekler etkin."};

    @Override protected void onCreate(Bundle state) {
        requestWindowFeature(Window.FEATURE_NO_TITLE);
        super.onCreate(state);
        final SharedPreferences prefs = getSharedPreferences("ayarlar", MODE_PRIVATE);
        final int chosen = prefs.getInt("persona", 0);
        final Persona m = Persona.get(chosen);
        final int style = PersonaArt.style(chosen);
        if (style == 0) { finish(); return; }
        Access.read(this, prefs);
        View art = new View(this) {
            private final PersonaArt painter = new PersonaArt();
            private final Paint text = new Paint(Paint.ANTI_ALIAS_FLAG);
            private final long born = SystemClock.uptimeMillis();

            @Override protected void onDraw(Canvas c) {
                long ms = Access.still ? 2000 : SystemClock.uptimeMillis() - born;
                float w = getWidth(), h = getHeight(), u = Math.min(w, h);
                c.drawColor(0xFF03040A);
                float grow = Math.min(1, ms / 900f);
                painter.draw(c, style, m.color, w / 2, h * .45f, u * .38f * (2 - grow), ms, grow);
                text.setTextAlign(Paint.Align.CENTER);
                text.setTypeface(Typeface.DEFAULT_BOLD);
                text.setLetterSpacing(.3f);
                text.setColor(m.color);
                text.setTextSize(u * .1f);
                text.setAlpha((int) (255 * Math.max(0, Math.min(1, (ms - 700) / 600f))));
                c.drawText(m.name.toUpperCase(new Locale("tr", "TR")), w / 2, h * .45f + u * .52f, text);
                if (!Access.still && hasWindowFocus()) postInvalidateOnAnimation();
            }
        };
        art.setContentDescription(m.name + " tanıtımı, kapatmak için dokunun");
        art.setOnClickListener(new View.OnClickListener() {
            public void onClick(View v) { finish(); }
        });
        setContentView(art);
        AudioManager audio = (AudioManager) getSystemService(Context.AUDIO_SERVICE);
        if (prefs.getBoolean("voice", true) && audio.getRingerMode() == AudioManager.RINGER_MODE_NORMAL)
            tts = new TextToSpeech(this, new TextToSpeech.OnInitListener() {
                public void onInit(int status) {
                    if (status != TextToSpeech.SUCCESS || tts == null) return;
                    tts.setLanguage(new Locale("tr", "TR"));
                    tts.setPitch(prefs.getFloat("pitch", 1f) * m.pitch);
                    tts.setSpeechRate(prefs.getFloat("rate", 1f) * m.rate);
                    tts.speak(HELLO[style - 1], TextToSpeech.QUEUE_FLUSH, null, "tanitim");
                }
            });
        handler.postDelayed(new Runnable() { public void run() { finish(); } }, 4200);
    }

    @Override protected void onResume() {
        super.onResume();
        WakeService.hold("tanitim", true);
    }

    @Override protected void onPause() {
        WakeService.hold("tanitim", false);
        super.onPause();
    }

    @Override protected void onDestroy() {
        handler.removeCallbacksAndMessages(null);
        if (tts != null) tts.shutdown();
        tts = null;
        super.onDestroy();
    }
}
