package com.volkanyildiz.asistan;

import android.content.Context;
import android.os.SystemClock;
import android.view.HapticFeedbackConstants;
import android.view.MotionEvent;
import android.view.VelocityTracker;
import android.view.View;
import android.view.ViewConfiguration;
import android.view.ViewGroup;
import android.widget.ImageView;
import java.util.ArrayList;
import java.util.List;

/**
 * Çekirdeğin çevresindeki uygulama halkası. Sürükleyince döner, bırakınca yavaşlayarak durur.
 * Basılı tutulan simge taşınır; ortaya bırakılırsa kaldırılır, kıpırdatmadan bırakılırsa seçim açılır.
 */
final class AppRingView extends ViewGroup {
    interface Listener {
        void open(AppRepo.App app);
        void choose();
        void changed(List<AppRepo.App> order);
    }

    Listener listener;
    private final List<AppRepo.App> apps = new ArrayList<AppRepo.App>();
    private final int slop, icon;
    private float offset, velocity, lastAngle, downX, downY;
    private int pressed = -1;
    private boolean rotating, dragging, moved;
    private VelocityTracker tracker;
    private long frame;
    private float spread = 1;
    private final java.util.Set<String> waiting = new java.util.HashSet<String>();
    private boolean animating;

    AppRingView(Context c) {
        super(c);
        slop = ViewConfiguration.get(c).getScaledTouchSlop();
        icon = Math.round(48 * c.getResources().getDisplayMetrics().density);
        setClipChildren(false);
    }

    private ArkTheme theme = ArkTheme.ALL[2];

    /** Simge çerçeveleri tema rengini alır. */
    void theme(ArkTheme t) {
        theme = t;
        for (int i = 0; i < getChildCount(); i++) frame(getChildAt(i));
    }

    private void frame(View v) {
        float d = getResources().getDisplayMetrics().density;
        v.setBackground(theme.frame(d, true));
        v.setPadding(Math.round(3 * d), Math.round(3 * d), Math.round(3 * d), Math.round(3 * d));
    }

    void set(List<AppRepo.App> list) {
        cancel();
        apps.clear();
        apps.addAll(list);
        removeAllViews();
        for (final AppRepo.App app : apps) {
            ImageView v = new ImageView(getContext());
            v.setImageBitmap(app.icon);
            v.setContentDescription(app.label);
            v.setFocusable(true);
            v.setOnClickListener(new OnClickListener() { // ekran okuyucu için
                public void onClick(View x) { listener.open(app); }
            });
            frame(v);
            addView(v);
        }
        requestLayout();
    }

    void cancel() {
        removeCallbacks(longPress);
        removeCallbacks(fling);
        velocity = 0;
        pressed = -1;
        rotating = dragging = false;
    }

    /** Açılışta simgeler çekirdekten dışarı fırlar; 0 merkez, 1 yerinde. */
    void spread(float s) {
        spread = s;
        for (int i = 0; i < getChildCount(); i++) getChildAt(i).setAlpha(Math.max(0, Math.min(1, s * 1.5f)));
        place();
    }

    /** Simgeyi parlatır ve merkezini out içine yazar; halkada yoksa false. */
    boolean highlight(AppRepo.App app, boolean on, float[] out) {
        for (int i = 0; i < apps.size() && i < getChildCount(); i++) {
            if (!apps.get(i).key.equals(app.key)) continue;
            View v = getChildAt(i);
            v.setScaleX(on ? 1.35f : 1);
            v.setScaleY(on ? 1.35f : 1);
            // simge çerçevesi çekirdek rengiyle parlar
            ((android.graphics.drawable.GradientDrawable) v.getBackground())
                    .setColor(on ? theme.core & 0x00FFFFFF | 0xCC000000 : theme.panel);
            if (out != null) {
                out[0] = v.getTranslationX() + size() / 2f;
                out[1] = v.getTranslationY() + size() / 2f;
            }
            return true;
        }
        return false;
    }

    /** Bildirimi olan uygulamalar hafifçe nabız atar. */
    void pulse(java.util.Set<String> packages, boolean animate) {
        waiting.clear();
        waiting.addAll(packages);
        animating = animate;
        removeCallbacks(beat);
        for (int i = 0; i < getChildCount(); i++) {
            getChildAt(i).setScaleX(1);
            getChildAt(i).setScaleY(1);
        }
        if (animating && !waiting.isEmpty()) postOnAnimation(beat);
    }

    private final Runnable beat = new Runnable() {
        public void run() {
            float s = 1.08f + .08f * (float) Math.sin(SystemClock.uptimeMillis() / 250.0);
            for (int i = 0; i < apps.size() && i < getChildCount(); i++) {
                if (!waiting.contains(apps.get(i).component.getPackageName()) || dragging && i == pressed) continue;
                getChildAt(i).setScaleX(s);
                getChildAt(i).setScaleY(s);
            }
            if (animating) postOnAnimation(this);
        }
    };

    void rest() {
        animating = false;
        removeCallbacks(beat);
    }

    private float radius() { return Math.min(getWidth(), getHeight()) / 2f - size() / 2f - 4; }

    private int size() { return Math.min(icon, (int) (Math.min(getWidth(), getHeight()) * .13f)); }

    @Override protected void onMeasure(int w, int h) {
        setMeasuredDimension(MeasureSpec.getSize(w), MeasureSpec.getSize(h));
    }

    @Override protected void onLayout(boolean changed, int l, int t, int r, int b) {
        int s = size();
        for (int i = 0; i < getChildCount(); i++) {
            View v = getChildAt(i);
            v.measure(MeasureSpec.makeMeasureSpec(s, MeasureSpec.EXACTLY), MeasureSpec.makeMeasureSpec(s, MeasureSpec.EXACTLY));
            v.layout(0, 0, s, s);
        }
        place();
    }

    private void place() {
        float cx = getWidth() / 2f, cy = getHeight() / 2f, radius = radius() * spread, half = size() / 2f;
        for (int i = 0; i < getChildCount(); i++) {
            if (dragging && i == pressed) continue;
            double a = Math.toRadians(RingStore.angle(i, apps.size(), offset));
            View v = getChildAt(i);
            v.setTranslationX(cx + radius * (float) Math.cos(a) - half);
            v.setTranslationY(cy + radius * (float) Math.sin(a) - half);
        }
    }

    private float angle(float x, float y) {
        return (float) Math.toDegrees(Math.atan2(y - getHeight() / 2f, x - getWidth() / 2f));
    }

    private float distance(float x, float y) {
        return (float) Math.hypot(x - getWidth() / 2f, y - getHeight() / 2f);
    }

    private int hit(float x, float y) {
        float half = size() * .7f;
        for (int i = 0; i < getChildCount(); i++) {
            View v = getChildAt(i);
            if (Math.abs(x - v.getTranslationX() - size() / 2f) < half && Math.abs(y - v.getTranslationY() - size() / 2f) < half) return i;
        }
        return -1;
    }

    private final Runnable longPress = new Runnable() {
        public void run() {
            if (pressed < 0 || rotating) return;
            dragging = true;
            performHapticFeedback(HapticFeedbackConstants.LONG_PRESS);
            getChildAt(pressed).setScaleX(1.3f);
            getChildAt(pressed).setScaleY(1.3f);
        }
    };

    private final Runnable fling = new Runnable() {
        public void run() {
            long now = SystemClock.uptimeMillis();
            float dt = Math.min(.05f, (now - frame) / 1000f);
            frame = now;
            offset = (offset + velocity * dt) % 360;
            velocity *= (float) Math.exp(-3 * dt);
            place();
            if (Math.abs(velocity) > 4) postOnAnimation(this);
        }
    };

    @Override public boolean onInterceptTouchEvent(MotionEvent e) { return true; }

    @Override public boolean onTouchEvent(MotionEvent e) {
        float x = e.getX(), y = e.getY();
        int action = e.getActionMasked();
        if (action == MotionEvent.ACTION_DOWN) {
            // ortadaki dokunuş alttaki çekirdeğe geçer
            if (distance(x, y) < radius() - size() || distance(x, y) > radius() + size()) return false;
            getParent().requestDisallowInterceptTouchEvent(true);
            removeCallbacks(fling);
            velocity = 0;
            downX = x;
            downY = y;
            lastAngle = angle(x, y);
            pressed = hit(x, y);
            rotating = dragging = moved = false;
            tracker = VelocityTracker.obtain();
            tracker.addMovement(e);
            if (pressed >= 0) postDelayed(longPress, ViewConfiguration.getLongPressTimeout());
            return true;
        }
        if (tracker == null) return false;
        tracker.addMovement(e);
        if (action == MotionEvent.ACTION_MOVE) {
            if (!moved && Math.hypot(x - downX, y - downY) > slop) {
                moved = true;
                if (!dragging) {
                    rotating = true;
                    removeCallbacks(longPress);
                }
            }
            if (dragging && moved) {
                View v = getChildAt(pressed);
                v.setTranslationX(x - size() / 2f);
                v.setTranslationY(y - size() / 2f);
                v.setAlpha(distance(x, y) < radius() * .6f ? .35f : 1);
                int to = RingStore.slot(angle(x, y), apps.size(), offset);
                if (to != pressed && distance(x, y) >= radius() * .6f) {
                    AppRepo.App app = apps.remove(pressed);
                    apps.add(to, app);
                    removeViewAt(pressed);
                    addView(v, to);
                    pressed = to;
                    place();
                }
            } else if (rotating) {
                float now = angle(x, y);
                offset = (offset + RingStore.delta(lastAngle, now)) % 360;
                lastAngle = now;
                place();
            }
            return true;
        }
        removeCallbacks(longPress);
        boolean up = action == MotionEvent.ACTION_UP;
        if (dragging) {
            View v = getChildAt(pressed);
            v.setScaleX(1);
            v.setScaleY(1);
            v.setAlpha(1);
            boolean remove = up && moved && distance(x, y) < radius() * .6f;
            dragging = false;
            if (remove) {
                apps.remove(pressed);
                removeViewAt(pressed);
            }
            place();
            if (moved) listener.changed(new ArrayList<AppRepo.App>(apps));
            else if (up) listener.choose();
        } else if (rotating) {
            tracker.computeCurrentVelocity(1000);
            float r = Math.max(1, distance(x, y));
            double a = Math.atan2(y - getHeight() / 2f, x - getWidth() / 2f);
            // hızın halkaya teğet bileşeni, derece/saniye
            velocity = (float) Math.toDegrees((-Math.sin(a) * tracker.getXVelocity() + Math.cos(a) * tracker.getYVelocity()) / r);
            velocity = Math.max(-720, Math.min(720, velocity));
            frame = SystemClock.uptimeMillis();
            if (up && !Access.still) postOnAnimation(fling);
        } else if (up && pressed >= 0 && pressed < apps.size()) listener.open(apps.get(pressed));
        rotating = false;
        pressed = -1;
        tracker.recycle();
        tracker = null;
        return true;
    }
}
