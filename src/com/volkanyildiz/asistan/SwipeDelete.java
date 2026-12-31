package com.volkanyildiz.asistan;

import android.view.MotionEvent;
import android.view.View;
import android.view.ViewConfiguration;

/** Satırı sağa veya sola kaydırınca siler; dokunma ve uzun basma çalışmaya devam eder. */
final class SwipeDelete implements View.OnTouchListener {
    private final Runnable delete;
    private float startX, startY;
    private boolean swiping, held;
    private Runnable hold;

    SwipeDelete(Runnable delete) { this.delete = delete; }

    public boolean onTouch(final View v, MotionEvent e) {
        float dx = e.getRawX() - startX, dy = e.getRawY() - startY;
        int slop = ViewConfiguration.get(v.getContext()).getScaledTouchSlop();
        switch (e.getActionMasked()) {
            case MotionEvent.ACTION_DOWN:
                startX = e.getRawX();
                startY = e.getRawY();
                swiping = held = false;
                v.setPressed(true);
                hold = new Runnable() {
                    public void run() { held = true; v.setPressed(false); v.performLongClick(); }
                };
                v.postDelayed(hold, ViewConfiguration.getLongPressTimeout());
                return true;
            case MotionEvent.ACTION_MOVE:
                if (!swiping && Math.abs(dx) > slop && Math.abs(dx) > Math.abs(dy)) {
                    swiping = true;
                    v.removeCallbacks(hold);
                    v.setPressed(false);
                    v.getParent().requestDisallowInterceptTouchEvent(true);
                }
                if (swiping) {
                    v.setTranslationX(dx);
                    v.setAlpha(Math.max(.2f, 1 - Math.abs(dx) / v.getWidth()));
                } else if (Math.abs(dy) > slop) v.removeCallbacks(hold);
                return true;
            case MotionEvent.ACTION_UP:
                v.removeCallbacks(hold);
                v.setPressed(false);
                if (swiping && Math.abs(dx) > v.getWidth() * .4f) delete.run();
                else if (swiping) v.animate().translationX(0).alpha(1);
                else if (!held && Math.abs(dy) <= slop) v.performClick();
                return true;
            default: // kaydırma görünümü dokunuşu devraldı
                v.removeCallbacks(hold);
                v.setPressed(false);
                v.animate().translationX(0).alpha(1);
                return true;
        }
    }
}
