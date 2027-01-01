package com.volkanyildiz.asistan;

import android.app.Activity;
import android.graphics.drawable.ColorDrawable;
import android.view.Gravity;
import android.view.View;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.PopupWindow;
import android.widget.ScrollView;
import android.widget.TextView;

/** Düğmenin yanında açılan cam menü. */
final class NexusMenu {
    private static PopupWindow open;
    private final Activity activity;
    private final LinearLayout list;

    NexusMenu(Activity a, String title) {
        activity = a;
        list = Nexus.column(a);
        list.setPadding(Nexus.dp(8), Nexus.dp(10), Nexus.dp(8), Nexus.dp(10));
        if (title != null) {
            TextView t = Nexus.text(a, title, 13, Nexus.dim(), 1);
            t.setPadding(Nexus.dp(12), Nexus.dp(4), Nexus.dp(12), Nexus.dp(8));
            list.addView(t);
        }
    }

    NexusMenu add(String icon, String label, String note, boolean chosen, final Runnable action) {
        LinearLayout row = Nexus.row(activity);
        row.setPadding(Nexus.dp(12), Nexus.dp(8), Nexus.dp(12), Nexus.dp(8));
        row.setMinimumHeight(Nexus.dp(48));
        row.setBackground(new NexusGlass(14, NexusGlass.ROW));
        row.setSelected(chosen);
        ImageView mark = new ImageView(activity);
        mark.setImageDrawable(new NexusIcon(icon, chosen ? 0xFFFFFFFF : 0xFFB6C2F2, 20));
        row.addView(mark, Nexus.at(20, 20, 0, 0, 0, 14, 0));
        LinearLayout words = Nexus.column(activity);
        words.addView(Nexus.text(activity, label, 15, Nexus.TEXT, 1));
        if (note != null) words.addView(Nexus.text(activity, note, 12.5f, chosen ? 0xFFDDE2FF : Nexus.dim(), 0));
        row.addView(words, Nexus.at(0, -2, 1, 0, 0, 0, 0));
        if (chosen) {
            ImageView tick = new ImageView(activity);
            tick.setImageDrawable(new NexusIcon("check", 0xFFFFFFFF, 18));
            row.addView(tick, Nexus.at(18, 18, 0, 10, 0, 0, 0));
        }
        row.setContentDescription(label + (note == null ? "" : ", " + note) + (chosen ? ", seçili" : ""));
        row.setOnClickListener(new View.OnClickListener() {
            public void onClick(View v) {
                FxTouch.tick(v);
                close();
                action.run();
            }
        });
        list.addView(row, Nexus.at(-1, -2, 0, 0, 1, 0, 1));
        return this;
    }

    static boolean close() {
        PopupWindow w = open;
        open = null;
        if (w == null || !w.isShowing()) return false;
        w.dismiss();
        return true;
    }

    void show(View anchor) {
        close();
        ScrollView scroll = new ScrollView(activity);
        scroll.addView(list);
        scroll.setBackground(new NexusGlass(22, NexusGlass.SHEET));
        View decor = activity.getWindow().getDecorView();
        int width = Math.min(Nexus.dp(292), decor.getWidth() - Nexus.dp(24)), edge = Nexus.dp(12);
        scroll.measure(View.MeasureSpec.makeMeasureSpec(width, View.MeasureSpec.EXACTLY), View.MeasureSpec.UNSPECIFIED);
        int height = Math.min(scroll.getMeasuredHeight(), (int) (decor.getHeight() * .72f));
        int[] at = new int[2];
        anchor.getLocationInWindow(at);
        int x = Math.max(edge, Math.min(decor.getWidth() - width - edge, at[0] + anchor.getWidth() / 2 - width / 2));
        boolean below = at[1] + anchor.getHeight() / 2 < decor.getHeight() / 2;
        int y = below ? at[1] + anchor.getHeight() + Nexus.dp(6) : at[1] - height - Nexus.dp(6);
        y = Math.max(edge, Math.min(decor.getHeight() - height - edge, y));
        PopupWindow w = new PopupWindow(scroll, width, height, true);
        w.setBackgroundDrawable(new ColorDrawable(0));
        w.setOutsideTouchable(true);
        open = w;
        w.showAtLocation(decor, Gravity.TOP | Gravity.LEFT, x, y);
        if (Access.still) return;
        scroll.setAlpha(0);
        scroll.setScaleX(.94f);
        scroll.setScaleY(.94f);
        scroll.setPivotX(at[0] + anchor.getWidth() / 2f - x);
        scroll.setPivotY(below ? 0 : height);
        scroll.animate().alpha(1).scaleX(1).scaleY(1).setDuration(190).setInterpolator(Nexus.EASE);
    }
}
