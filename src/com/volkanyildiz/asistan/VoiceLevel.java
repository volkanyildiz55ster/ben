package com.volkanyildiz.asistan;

import java.util.Arrays;
import java.util.HashMap;

/**
 * Konuşma motorunun ürettiği ses verisinden (PCM) anlık ses gücü. Motor bir cümle çalarken sonrakini üretebildiği için
 * güçler cümle cümle saklanır ve çalındıkları anda okunur.
 */
public final class VoiceLevel {
    /** Her değer STEP ms'lik sesin gücüdür (0..1). */
    private static final int STEP = 40, MAX = 6000;

    private static final class Track {
        float[] levels = new float[256];
        int written, filled, rate, format, channels;
        double sum;
    }

    private static final HashMap<String, Track> waiting = new HashMap<String, Track>();
    private static Track playing;
    private static boolean real;
    private static long started;

    /** Yeni cümle: format 2 = 16 bit, 3 = 8 bit, 4 = float (AudioFormat ile aynı). */
    public static synchronized void begin(String id, int rate, int format, int channels) {
        Track t = new Track();
        t.rate = Math.max(8000, rate);
        t.format = format;
        t.channels = Math.max(1, channels);
        waiting.put(id, t);
        real = true;
    }

    public static synchronized void add(String id, byte[] audio) {
        Track t = waiting.get(id);
        if (t == null) t = playing; // çalarken gelen devam parçası
        if (t == null) return;
        int width = t.format == 3 ? 1 : t.format == 4 ? 4 : 2, window = t.rate * t.channels * STEP / 1000;
        for (int i = 0; i + width <= audio.length; i += width) {
            double v;
            if (width == 1) v = ((audio[i] & 255) - 128) / 128.0;
            else if (width == 2) v = (short) ((audio[i] & 255) | audio[i + 1] << 8) / 32768.0;
            else v = Float.intBitsToFloat((audio[i] & 255) | (audio[i + 1] & 255) << 8 | (audio[i + 2] & 255) << 16 | audio[i + 3] << 24);
            t.sum += v * v;
            if (++t.filled < window) continue;
            if (t.written == t.levels.length && t.written < MAX) t.levels = Arrays.copyOf(t.levels, t.written * 2);
            if (t.written < t.levels.length) t.levels[t.written++] = (float) Math.min(1, Math.sqrt(t.sum / t.filled) * 4.5);
            t.filled = 0;
            t.sum = 0;
        }
    }

    /** Cümle hoparlörden çıkmaya başlayınca çağrılır; aradaki duraksamada güç sıfırdır. */
    public static synchronized void play(String id, long now) {
        playing = waiting.remove(id);
        started = now;
    }

    public static synchronized void stop() {
        waiting.clear();
        playing = null;
        real = false;
    }

    /** O anda duyulan sesin gücü; motor ses verisi vermiyorsa -1. */
    public static synchronized float at(long now) {
        if (!real) return -1;
        if (playing == null) return 0;
        long i = (now - started) / STEP;
        return i < 0 || i >= playing.written ? 0 : playing.levels[(int) i];
    }

    static float now() { return at(System.nanoTime() / 1000000); }
}
