package com.volkanyildiz.asistan;

/** Efektlerin ortak okuduğu durum: asistan durumu, ses seviyesi ve cihaz bilgileri. */
final class FxState {
    static final int IDLE = 0, LISTENING = 1, THINKING = 2, SPEAKING = 3, LOCATING = 4;
    static final String[] NAMES = {"Hazır", "Dinliyor", "Düşünüyor", "Yanıtlıyor", "Konum aranıyor"};

    static int state = IDLE;
    /** Mikrofon seviyesi 0..1; -1 ise yapay dalga. */
    static float level = -1;
    /** Yumuşatılmış ses gücü, parlaklık ve hız. */
    static float loud, energy = .2f, speed = 1;
    /** Geçen süre ve işlem hızına göre ilerleyen parçacık zamanı. */
    static float t, phase;
    /** Konuşulan son kelimenin zamanı (motor bildirirse). */
    static float wordAt = -9;
    static float tiltX, tiltY;

    static String persona = "YILDIZ", founder = "Kurucu: Volkan Yıldız";
    static int accent = 0x2CF5E0, battery = 100;
    static String clock = "00:00", link = "ÇEVRİMDIŞI";
    static boolean online, hasKey, day = true;
    /** Hava sınıfı (Weather.CLEAR...), bilinmiyorsa -1; yanında gösterilecek sıcaklık yazısı. */
    static int wx = -1;
    static int tempValue, tempBefore;
    /** Son yapay zekâ yanıtının süresi (ms) ve toplam yanıt sayısı. */
    static long lastReplyMs;
    static int replies;

    static int color() {
        return state == LISTENING ? FxSkin.listen : state == THINKING ? 0xFFC857 : state == SPEAKING ? FxSkin.speak
                : state == LOCATING ? FxDraw.BLUE : FxDraw.TEAL;
    }

    static void advance(float dt) {
        if (Access.still) dt *= .3f;
        t = (t + dt) % 3600;
        float since = t - wordAt;
        float voice = state == LISTENING ? (level >= 0 ? level : .4f)
                : state == SPEAKING ? (since >= 0 && since < 1.2f ? .2f + .75f * (float) Math.exp(-since * 7)
                        : .35f + .5f * (float) Math.abs(Math.sin(t * 8) * Math.cos(t * 3.1f))) : 0;
        loud += (Math.min(1, voice) - loud) * Math.min(1, dt * 12);
        float ease = Math.min(1, dt * 6);
        energy += ((state == SPEAKING ? 1 : state == IDLE ? .2f : .6f) - energy) * ease;
        speed += ((state == THINKING ? 4.5f : state == LOCATING ? 2.5f : state == IDLE ? 1 : 1.8f) - speed) * ease;
        phase = (phase + dt * speed) % 3600;
    }
}
