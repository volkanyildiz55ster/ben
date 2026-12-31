package com.volkanyildiz.asistan;

import android.content.Context;
import android.content.SharedPreferences;
import android.media.AudioAttributes;
import android.media.AudioManager;
import android.media.SoundPool;

/**
 * Açılış sesi, buton bip sesi ve isteğe bağlı uzay ambiyansı (SoundPool). Her biri ayarlardan kapatılır.
 * Telefon sessiz veya titreşimdeyken hiçbiri çalmaz.
 */
final class FxSound {
    private static FxSound current;
    private final SharedPreferences prefs;
    private final AudioManager audio;
    private SoundPool pool;
    private final int boot, key, ambient;
    private int stream;
    private boolean resumed, bootWanted, bootReady, ambientReady;

    FxSound(Context c, SharedPreferences prefs) {
        this.prefs = prefs;
        audio = (AudioManager) c.getSystemService(Context.AUDIO_SERVICE);
        pool = new SoundPool.Builder().setMaxStreams(3).setAudioAttributes(new AudioAttributes.Builder()
                .setUsage(AudioAttributes.USAGE_ASSISTANCE_SONIFICATION)
                .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION).build()).build();
        pool.setOnLoadCompleteListener(new SoundPool.OnLoadCompleteListener() {
            public void onLoadComplete(SoundPool p, int id, int status) {
                if (status != 0) return;
                if (id == boot) { bootReady = true; playBoot(); }
                if (id == ambient) { ambientReady = true; update(); }
            }
        });
        boot = pool.load(c, R.raw.acilis, 1);
        key = pool.load(c, R.raw.bip, 1);
        ambient = pool.load(c, R.raw.ambiyans, 1);
        current = this;
    }

    boolean allowed() { return audio.getRingerMode() == AudioManager.RINGER_MODE_NORMAL; }

    static void key() {
        FxSound s = current;
        if (s != null && s.pool != null && s.resumed && s.allowed() && s.prefs.getBoolean("sndKeys", true))
            s.pool.play(s.key, .5f, .5f, 1, 0, 1);
    }

    static void sync() { if (current != null) current.update(); }

    private static boolean played;

    /** Açılış sesi her çalıştırmada bir kez çalar (ark ekranı veya asistan, hangisi önce açılırsa). */
    void start() {
        if (played) return;
        played = true;
        bootWanted = true;
        playBoot();
    }

    private void playBoot() {
        if (!bootWanted || !bootReady || !resumed) return;
        bootWanted = false;
        if (allowed() && prefs.getBoolean("sndBoot", true)) pool.play(boot, .7f, .7f, 2, 0, 1);
    }

    /** Ambiyans yalnızca ekran açık ve asistan boştayken çalar; mikrofonu ve konuşmayı bozmaz. */
    void update() {
        if (pool == null) return;
        boolean want = resumed && ambientReady && allowed() && FxState.state == FxState.IDLE
                && prefs.getBoolean("sndAmbient", false) && !prefs.getBoolean("wake", false) && !prefs.getBoolean("nebula", false);
        if (want && stream == 0) stream = pool.play(ambient, .25f, .25f, 0, -1, 1);
        else if (!want && stream != 0) { pool.stop(stream); stream = 0; }
    }

    void resume() {
        current = this;
        resumed = true;
        playBoot();
        update();
    }

    /** onPause: bütün sesler durur. */
    void pause() {
        resumed = false;
        bootWanted = false;
        update();
        if (pool != null) pool.autoPause();
    }

    void release() {
        if (pool != null) pool.release();
        pool = null;
        if (current == this) current = null;
    }
}
