package com.volkanyildiz.asistan;

/**
 * Ark ekranından asistan ekranına istek taşır. Niyet (intent) kullanılmaz;
 * böylece başka bir uygulama asistana komut gönderemez.
 */
final class Bridge {
    static String command;
    static boolean voice;
    static int tile = -1;
}
