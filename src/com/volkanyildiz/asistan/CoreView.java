package com.volkanyildiz.asistan;

import android.content.Context;
import android.opengl.GLES20;
import android.opengl.GLSurfaceView;
import android.util.Log;
import java.io.ByteArrayOutputStream;
import java.io.InputStream;
import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.nio.FloatBuffer;
import javax.microedition.khronos.egl.EGLConfig;
import javax.microedition.khronos.opengles.GL10;

/** 3 boyutlu çekirdek: assets/cekirdek.frag gölgelendiricisini tam ekran çizer. */
final class CoreView extends GLSurfaceView implements GLSurfaceView.Renderer {
    /** Telefon gölgelendiriciyi çalıştıramazsa true; 2B çizime dönülür. */
    volatile boolean failed;
    private volatile int rgb = 0xFF4A3D;
    private volatile float loud, speed = 1;
    private volatile boolean moving = true;
    private int program, position, uRes, uTime, uLevel, uSpeed, uColor, width, height;
    private float smooth, time;
    private volatile float tiltX, tiltY, dragX, dragY;
    private volatile boolean held;
    private int uLook;
    private long last;
    private final FloatBuffer quad;

    CoreView(Context c) {
        super(c);
        quad = ByteBuffer.allocateDirect(32).order(ByteOrder.nativeOrder()).asFloatBuffer();
        quad.put(new float[]{-1, -1, 1, -1, -1, 1, 1, 1}).position(0);
        setEGLContextClientVersion(2);
        setPreserveEGLContextOnPause(true);
        setRenderer(this);
        setRenderMode(RENDERMODE_WHEN_DIRTY);
    }

    /** Saniyede en fazla 30 kare: akıcı kalır, telefon ısınmaz. */
    private final Runnable frames = new Runnable() {
        public void run() {
            if (!moving || !running) return;
            requestRender();
            postDelayed(this, 33);
        }
    };
    private boolean running;
    /** Çizim genişliği; telefon yetişemezse küçültülür. */
    private volatile int limit = 440;
    private float cost;
    private int drawn;

    private void start() {
        removeCallbacks(frames);
        post(frames);
    }

    @Override public void onResume() {
        super.onResume();
        running = true;
        start();
    }

    @Override public void onPause() {
        running = false;
        removeCallbacks(frames);
        super.onPause();
    }

    /** Hız ve pil için sınırlı genişlikte çizilir, ekran büyütür. */
    @Override protected void onSizeChanged(int w, int h, int oldW, int oldH) {
        super.onSizeChanged(w, h, oldW, oldH);
        if (w <= 0 || h <= 0) return;
        resize();
    }

    private void resize() {
        int w = getWidth(), h = getHeight();
        if (w <= 0 || h <= 0) return;
        float k = Math.min(1, limit / (float) w);
        getHolder().setFixedSize(Math.round(w * k), Math.round(h * k));
    }

    void update(int color, float level, float pace, boolean animate) {
        rgb = color;
        loud = level;
        speed = pace;
        if (animate != moving) {
            moving = animate;
            if (animate) start();
        }
        if (!animate) requestRender();
    }

    void tilt(float x, float y) {
        tiltX = x;
        tiltY = y;
        if (!moving) requestRender();
    }

    /** Parmakla sürükleme: açı farkı (radyan). Bırakınca yavaşça eski yerine döner. */
    void drag(float dx, float dy, boolean down) {
        held = down;
        dragX += dx;
        dragY = Math.max(-1f, Math.min(1f, dragY + dy));
        if (!moving) requestRender();
    }

    private static int compile(int type, String source) {
        int s = GLES20.glCreateShader(type);
        GLES20.glShaderSource(s, source);
        GLES20.glCompileShader(s);
        int[] ok = new int[1];
        GLES20.glGetShaderiv(s, GLES20.GL_COMPILE_STATUS, ok, 0);
        if (ok[0] == 0) throw new IllegalStateException(GLES20.glGetShaderInfoLog(s));
        return s;
    }

    private String source() throws java.io.IOException {
        InputStream in = getContext().getAssets().open("cekirdek.frag");
        try {
            ByteArrayOutputStream out = new ByteArrayOutputStream();
            byte[] buf = new byte[4096];
            for (int n; (n = in.read(buf)) > 0;) out.write(buf, 0, n);
            return out.toString("UTF-8");
        } finally { in.close(); }
    }

    public void onSurfaceCreated(GL10 gl, EGLConfig config) {
        try {
            program = GLES20.glCreateProgram();
            GLES20.glAttachShader(program, compile(GLES20.GL_VERTEX_SHADER,
                    "attribute vec2 p; void main() { gl_Position = vec4(p, 0.0, 1.0); }"));
            GLES20.glAttachShader(program, compile(GLES20.GL_FRAGMENT_SHADER, source()));
            GLES20.glLinkProgram(program);
            int[] ok = new int[1];
            GLES20.glGetProgramiv(program, GLES20.GL_LINK_STATUS, ok, 0);
            if (ok[0] == 0) throw new IllegalStateException(GLES20.glGetProgramInfoLog(program));
            position = GLES20.glGetAttribLocation(program, "p");
            uRes = GLES20.glGetUniformLocation(program, "uRes");
            uTime = GLES20.glGetUniformLocation(program, "uTime");
            uLevel = GLES20.glGetUniformLocation(program, "uLevel");
            uSpeed = GLES20.glGetUniformLocation(program, "uSpeed");
            uColor = GLES20.glGetUniformLocation(program, "uColor");
            uLook = GLES20.glGetUniformLocation(program, "uLook");
            failed = false;
        } catch (Exception e) {
            Log.w("CoreView", e);
            failed = true;
        }
    }

    public void onSurfaceChanged(GL10 gl, int w, int h) {
        width = w;
        height = h;
        GLES20.glViewport(0, 0, w, h);
    }

    public void onDrawFrame(GL10 gl) {
        if (failed) return;
        long now = System.nanoTime();
        float dt = last == 0 ? 0 : Math.min(.1f, (now - last) / 1e9f);
        last = now;
        if (moving) time = (time + dt * (1 + (speed - 1) * .5f)) % 600;
        smooth += (loud - smooth) * Math.min(1, dt * 10);
        if (!held) {
            float back = (float) Math.exp(-dt * .8);
            dragX *= back;
            dragY *= back;
        }
        int color = rgb;
        GLES20.glUseProgram(program);
        GLES20.glUniform2f(uRes, width, height);
        GLES20.glUniform1f(uTime, time + 2.6f);
        GLES20.glUniform1f(uLevel, smooth);
        // Hızlanma saate eklenir; çarpan sabit kalır ki halkalar sıçramasın
        GLES20.glUniform1f(uSpeed, 1);
        GLES20.glUniform3f(uColor, ((color >> 16) & 255) / 255f, ((color >> 8) & 255) / 255f, (color & 255) / 255f);
        GLES20.glUniform2f(uLook, -dragX - tiltX * .45f, -dragY + tiltY * .35f);
        GLES20.glEnableVertexAttribArray(position);
        GLES20.glVertexAttribPointer(position, 2, GLES20.GL_FLOAT, false, 0, quad);
        long begin = System.nanoTime();
        GLES20.glDrawArrays(GLES20.GL_TRIANGLE_STRIP, 0, 4);
        if (drawn < 45) {
            GLES20.glFinish();
            if (++drawn > 5) cost += (System.nanoTime() - begin) / 1e6f;
            // 40 karelik ortalama 24 ms'yi aşarsa çözünürlüğü düşür ve yeniden ölç
            if (drawn == 45 && cost / 40 > 24 && limit > 260) {
                limit -= 90;
                drawn = 0;
                cost = 0;
                post(new Runnable() { public void run() { resize(); } });
            }
        }
    }
}
