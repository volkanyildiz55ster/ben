package com.volkanyildiz.asistan;

import android.content.Context;
import android.view.MotionEvent;
import android.view.ViewConfiguration;
import android.widget.LinearLayout;

/** Yatay kaydırmayla sayfa değiştirir. Uygulama halkası dokunuşu kendine aldığında karışmaz. */
final class SwipeLayout extends LinearLayout {
    interface Listener { void swiped(boolean left); }

    Listener listener;
    private final int slop;
    private float x, y;
    private boolean swiping;

    SwipeLayout(Context c) {
        super(c);
        slop = ViewConfiguration.get(c).getScaledTouchSlop();
        setOrientation(VERTICAL);
    }

    @Override public boolean onInterceptTouchEvent(MotionEvent e) {
        if (e.getActionMasked() == MotionEvent.ACTION_DOWN) {
            x = e.getX();
            y = e.getY();
            swiping = false;
        } else if (e.getActionMasked() == MotionEvent.ACTION_MOVE) {
            float dx = Math.abs(e.getX() - x);
            if (dx > slop * 2 && dx > Math.abs(e.getY() - y) * 2) swiping = true;
        }
        return swiping;
    }

    @Override public boolean onTouchEvent(MotionEvent e) {
        if (e.getActionMasked() == MotionEvent.ACTION_DOWN) {
            x = e.getX();
            y = e.getY();
        } else if (e.getActionMasked() == MotionEvent.ACTION_UP) {
            float dx = e.getX() - x;
            if (Math.abs(dx) > getWidth() / 5 && Math.abs(dx) > Math.abs(e.getY() - y)) listener.swiped(dx < 0);
        }
        return true;
    }
}
