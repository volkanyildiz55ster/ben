package com.volkanyildiz.asistan;

import java.util.ArrayList;
import java.util.Iterator;
import java.util.Random;

/** Simülasyon fiziği. Android'e bağımlı değildir. Birimler: piksel ve saniye. */
public final class Sim {
    public static final int FIREWORKS = 0, SOLAR = 1, BALLS = 2, SNOW = 3, STARS = 4;

    public static final class P {
        public float x, y, vx, vy, r, life;
        public int color;
    }

    public final int mode;
    public final ArrayList<P> list = new ArrayList<P>();
    public float w, h, time;
    private final Random rnd = new Random();
    private float next;

    public Sim(int mode) { this.mode = mode; }

    private P add(float x, float y, float vx, float vy, float r, float life, int color) {
        P p = new P();
        p.x = x; p.y = y; p.vx = vx; p.vy = vy; p.r = r; p.life = life; p.color = color;
        list.add(p);
        return p;
    }

    private int bright() {
        int[] c = {0xFFFFC83C, 0xFFFF5C7A, 0xFF5CE1FF, 0xFF8CFF66, 0xFFC78CFF, 0xFFFFFFFF};
        return c[rnd.nextInt(c.length)];
    }

    public void size(float width, float height) {
        if (width <= 0 || height <= 0 || (width == w && height == h)) return;
        w = width; h = height;
        list.clear();
        if (mode == STARS || mode == SNOW) {
            for (int i = 0; i < (mode == STARS ? 110 : 250); i++)
                add(rnd.nextFloat() * w, rnd.nextFloat() * h, 0, (mode == SNOW ? .04f + rnd.nextFloat() * .08f : .004f + rnd.nextFloat() * .02f) * h,
                        w * (.0015f + rnd.nextFloat() * (mode == SNOW ? .007f : .003f)), rnd.nextFloat() * 6, 0xFFFFFFFF);
        } else if (mode == BALLS) {
            for (int i = 0; i < 18; i++) burst(rnd.nextFloat() * w, rnd.nextFloat() * h / 2);
        }
    }

    /** Dokunma: patlama, yeni top veya rüzgâr. */
    public void burst(float x, float y) {
        if (mode == FIREWORKS) {
            int color = bright();
            for (int i = 0; i < 90 && list.size() < 1500; i++) {
                double a = rnd.nextDouble() * Math.PI * 2;
                float v = (float) Math.sqrt(rnd.nextDouble()) * w * .45f;
                add(x, y, (float) Math.cos(a) * v, (float) Math.sin(a) * v, w * .006f, 1.2f + rnd.nextFloat() * .6f, color);
            }
        } else if (mode == BALLS) {
            if (list.size() >= 80) list.remove(0);
            add(x, y, (rnd.nextFloat() - .5f) * w, 0, w * (.025f + rnd.nextFloat() * .035f), 1, bright());
        } else if (mode == SNOW) {
            float wind = (x - w / 2) * .4f;
            for (P p : list) p.vx = wind;
        }
    }

    public void step(float dt) {
        if (w <= 0) return;
        time += dt;
        if (mode == FIREWORKS) {
            next -= dt;
            if (next <= 0) { burst(w * (.15f + rnd.nextFloat() * .7f), h * (.12f + rnd.nextFloat() * .4f)); next = .8f; }
            for (Iterator<P> it = list.iterator(); it.hasNext();) {
                P p = it.next();
                p.vy += h * .12f * dt;
                p.vx *= 1 - dt; p.vy *= 1 - dt;
                p.x += p.vx * dt; p.y += p.vy * dt;
                p.life -= dt;
                if (p.life <= 0) it.remove();
            }
        } else if (mode == BALLS) {
            for (P p : list) {
                p.vy += h * .6f * dt;
                p.x += p.vx * dt; p.y += p.vy * dt;
                if (p.x < p.r) { p.x = p.r; p.vx = Math.abs(p.vx) * .9f; }
                if (p.x > w - p.r) { p.x = w - p.r; p.vx = -Math.abs(p.vx) * .9f; }
                if (p.y > h - p.r) { p.y = h - p.r; p.vy = -Math.abs(p.vy) * .85f; p.vx *= .995f; }
            }
        } else {
            for (P p : list) {
                p.x += (p.vx + (mode == SNOW ? (float) Math.sin(time + p.life) * w * .02f : 0)) * dt;
                p.y += p.vy * dt;
                if (p.y > h) { p.y = 0; p.x = rnd.nextFloat() * w; }
                if (p.x < 0) p.x += w;
                if (p.x > w) p.x -= w;
            }
        }
    }
}
