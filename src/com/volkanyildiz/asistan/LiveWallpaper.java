package com.volkanyildiz.asistan;

import android.opengl.EGL14;
import android.opengl.EGLConfig;
import android.opengl.EGLContext;
import android.opengl.EGLDisplay;
import android.opengl.EGLSurface;
import android.opengl.GLES20;
import android.service.wallpaper.WallpaperService;
import android.util.Log;
import android.view.SurfaceHolder;
import java.io.ByteArrayOutputStream;
import java.io.InputStream;
import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.nio.FloatBuffer;

/** Canlı duvar kâğıdı: 3 boyutlu çekirdek, yalnızca ekran görünürken saniyede 30 kare. */
public class LiveWallpaper extends WallpaperService {
    @Override public Engine onCreateEngine() { return new Scene(); }

    private class Scene extends Engine {
        private Painter painter;
        private volatile float offset;

        @Override public void onSurfaceCreated(SurfaceHolder holder) {
            super.onSurfaceCreated(holder);
            int w = getResources().getDisplayMetrics().widthPixels, h = getResources().getDisplayMetrics().heightPixels;
            float k = Math.min(1, 450f / w);
            holder.setFixedSize(Math.round(w * k), Math.round(h * k));
        }

        @Override public void onSurfaceChanged(SurfaceHolder holder, int format, int w, int h) {
            stop();
            painter = new Painter(holder, w, h);
            painter.visible = isVisible();
            painter.start();
        }

        @Override public void onVisibilityChanged(boolean visible) {
            if (painter != null) synchronized (painter) { painter.visible = visible; painter.notifyAll(); }
        }

        @Override public void onOffsetsChanged(float x, float y, float sx, float sy, int px, int py) { offset = x - .5f; }

        @Override public void onSurfaceDestroyed(SurfaceHolder holder) {
            stop();
            super.onSurfaceDestroyed(holder);
        }

        private void stop() {
            if (painter == null) return;
            synchronized (painter) { painter.running = false; painter.notifyAll(); }
            try { painter.join(2000); } catch (InterruptedException e) { Thread.currentThread().interrupt(); }
            painter = null;
        }

        private class Painter extends Thread {
            volatile boolean running = true, visible;
            private final SurfaceHolder holder;
            private final int width, height;

            Painter(SurfaceHolder holder, int width, int height) {
                this.holder = holder;
                this.width = width;
                this.height = height;
            }

            private int compile(int type, String source) {
                int s = GLES20.glCreateShader(type);
                GLES20.glShaderSource(s, source);
                GLES20.glCompileShader(s);
                return s;
            }

            @Override public void run() {
                EGLDisplay display = EGL14.eglGetDisplay(EGL14.EGL_DEFAULT_DISPLAY);
                EGLSurface surface = null;
                EGLContext context = null;
                try {
                    int[] version = new int[2], count = new int[1];
                    EGL14.eglInitialize(display, version, 0, version, 1);
                    EGLConfig[] configs = new EGLConfig[1];
                    EGL14.eglChooseConfig(display, new int[]{EGL14.EGL_RENDERABLE_TYPE, EGL14.EGL_OPENGL_ES2_BIT,
                            EGL14.EGL_RED_SIZE, 8, EGL14.EGL_GREEN_SIZE, 8, EGL14.EGL_BLUE_SIZE, 8, EGL14.EGL_NONE},
                            0, configs, 0, 1, count, 0);
                    context = EGL14.eglCreateContext(display, configs[0], EGL14.EGL_NO_CONTEXT,
                            new int[]{EGL14.EGL_CONTEXT_CLIENT_VERSION, 2, EGL14.EGL_NONE}, 0);
                    surface = EGL14.eglCreateWindowSurface(display, configs[0], holder.getSurface(), new int[]{EGL14.EGL_NONE}, 0);
                    EGL14.eglMakeCurrent(display, surface, surface, context);

                    int program = GLES20.glCreateProgram();
                    GLES20.glAttachShader(program, compile(GLES20.GL_VERTEX_SHADER,
                            "attribute vec2 p; void main() { gl_Position = vec4(p, 0.0, 1.0); }"));
                    InputStream in = getAssets().open("cekirdek.frag");
                    ByteArrayOutputStream text = new ByteArrayOutputStream();
                    try {
                        byte[] buf = new byte[4096];
                        for (int n; (n = in.read(buf)) > 0;) text.write(buf, 0, n);
                    } finally { in.close(); }
                    GLES20.glAttachShader(program, compile(GLES20.GL_FRAGMENT_SHADER, text.toString("UTF-8")));
                    GLES20.glLinkProgram(program);
                    int[] ok = new int[1];
                    GLES20.glGetProgramiv(program, GLES20.GL_LINK_STATUS, ok, 0);
                    if (ok[0] == 0) throw new IllegalStateException(GLES20.glGetProgramInfoLog(program));
                    FloatBuffer quad = ByteBuffer.allocateDirect(32).order(ByteOrder.nativeOrder()).asFloatBuffer();
                    quad.put(new float[]{-1, -1, 1, -1, -1, 1, 1, 1}).position(0);
                    GLES20.glViewport(0, 0, width, height);
                    GLES20.glUseProgram(program);
                    int position = GLES20.glGetAttribLocation(program, "p");
                    GLES20.glEnableVertexAttribArray(position);
                    GLES20.glVertexAttribPointer(position, 2, GLES20.GL_FLOAT, false, 0, quad);
                    GLES20.glUniform2f(GLES20.glGetUniformLocation(program, "uRes"), width, height);
                    GLES20.glUniform1f(GLES20.glGetUniformLocation(program, "uLevel"), 0);
                    GLES20.glUniform1f(GLES20.glGetUniformLocation(program, "uSpeed"), 1);
                    GLES20.glUniform3f(GLES20.glGetUniformLocation(program, "uColor"), 1f, .29f, .24f);
                    int time = GLES20.glGetUniformLocation(program, "uTime");
                    int look = GLES20.glGetUniformLocation(program, "uLook");
                    float t = 2.6f;
                    while (running) {
                        synchronized (this) {
                            while (running && !visible) wait();
                        }
                        if (!running) break;
                        t = (t + .033f) % 600;
                        GLES20.glUniform1f(time, t);
                        GLES20.glUniform2f(look, offset * .9f, 0);
                        GLES20.glDrawArrays(GLES20.GL_TRIANGLE_STRIP, 0, 4);
                        EGL14.eglSwapBuffers(display, surface);
                        Thread.sleep(33);
                    }
                } catch (Exception e) {
                    Log.w("LiveWallpaper", e);
                } finally {
                    EGL14.eglMakeCurrent(display, EGL14.EGL_NO_SURFACE, EGL14.EGL_NO_SURFACE, EGL14.EGL_NO_CONTEXT);
                    if (surface != null) EGL14.eglDestroySurface(display, surface);
                    if (context != null) EGL14.eglDestroyContext(display, context);
                }
            }
        }
    }
}
