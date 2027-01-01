package com.volkanyildiz.asistan;

/** Efektlerin ortak okuduğu durum: asistan durumu, ses seviyesi ve cihaz bilgileri. */
final class FxState {
    static final int IDLE = 0, LISTENING = 1, THINKING = 2, SPEAKING = 3, LOCATING = 4;
    static final String[] NAMES = {"Hazır", "Dinliyorum", "Düşünüyorum", "Konuşuyorum", "Konum aranıyor"};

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

    /** Durumların 0..1 arası yumuşatılmış ağırlıkları; küre ve göstergeler renkten renge bunlarla geçer. */
    static float listen, think, speak;
    /** Hata uyarısı: 1'den başlayıp birkaç saniyede söner. */
    static float alarm;
    /** Sohbet açıkken 1: arka plan yazıların arkasında sakinleşir. */
    static float calm, calmTo;
    /** Son dokunuş ya da fare konumu (piksel) ve ışığının gücü. */
    static float pointerX, pointerY, pointer;

    static String persona = "YILDIZ", founder = "Kurucu: Volkan Yıldız";
    static int accent = 0x2CF5E0, battery = 100;
    static String clock = "00:00", link = "ÇEVRİMDIŞI";
    static boolean online, hasKey, day = true;
    /** Hava sınıfı (Weather.CLEAR...), bilinmiyorsa -1; yanında gösterilecek sıcaklık yazısı. */
    static int wx = -1;
    static int tempValue, tempBefore;
    /** Son yapay zekâ yanıtının süresi (ms) ve toplam yanıt sayısı. */
    static long lastReplyMs;
    /** Ölçülen kare hızı; 0: henüz ölçülmedi. */
    static float fps;
    /** Ana ekrandaki robot sahnesinin görünürlüğü, 0-1. */
    static float robot;
    static int replies;

    static int color() {
        return state == LISTENING ? FxSkin.listen : state == THINKING ? FxDraw.VIOLET : state == SPEAKING ? FxDraw.FUCHSIA
                : state == LOCATING ? FxDraw.BLUE : FxDraw.TEAL;
    }

    /** Hata olunca küre birkaç saniye yumuşak kırmızıya döner. */
    static void fail() { alarm = 1; }

    /** Ekranda ve ekran okuyucuda görünen durum. */
    static String label() { return alarm > .25f && state == IDLE ? "Bir sorun oluştu" : NAMES[state]; }

    /** Efektler kapalıyken kareler işlemez; durum ağırlıkları hemen yerine oturur. */
    static void settle() {
        fps = -1;
        listen = state == LISTENING ? 1 : 0;
        think = state == THINKING || state == LOCATING ? 1 : 0;
        speak = state == SPEAKING ? 1 : 0;
        calm = calmTo;
        pointer = 0;
        energy = state == IDLE ? .2f : .6f;
    }

    private static float ease(float from, float to, float k) { return from + (to - from) * k; }

    static void advance(float dt) {
        float k = Math.min(1, dt * 5);
        listen = ease(listen, state == LISTENING ? 1 : 0, k);
        think = ease(think, state == THINKING || state == LOCATING ? 1 : 0, k);
        speak = ease(speak, state == SPEAKING ? 1 : 0, k);
        calm = ease(calm, calmTo, k);
        alarm = Math.max(0, alarm - dt / 4);
        pointer = Math.max(0, pointer - dt / 2.5f);
        if (Access.still) dt *= .3f;
        t = (t + dt) % 3600;
        float since = t - wordAt;
        float voice = state == LISTENING ? (level >= 0 ? level : .4f)
                : state == SPEAKING ? VoiceLevel.now() >= 0 ? VoiceLevel.now() : (since >= 0 && since < 1.2f ? .2f + .75f * (float) Math.exp(-since * 7)
                        : .35f + .5f * (float) Math.abs(Math.sin(t * 8) * Math.cos(t * 3.1f))) : 0;
        loud += (Math.min(1, voice) - loud) * Math.min(1, dt * 12);
        float ease = Math.min(1, dt * 6);
        energy += ((state == SPEAKING ? 1 : state == IDLE ? .2f : .6f) - energy) * ease;
        speed += ((state == THINKING ? 4.5f : state == LOCATING ? 2.5f : state == IDLE ? 1 : 1.8f) - speed) * ease;
        phase = (phase + dt * speed) % 3600;
    }
}
