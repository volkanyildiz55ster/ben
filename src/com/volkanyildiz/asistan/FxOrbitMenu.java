package com.volkanyildiz.asistan;

import android.app.AlertDialog;
import android.content.Context;
import android.content.DialogInterface;
import android.graphics.drawable.GradientDrawable;
import android.view.Gravity;
import android.view.View;
import android.widget.FrameLayout;
import android.widget.TextView;

/** Yörünge menüsü: mikrofona basılı tutunca seçenekler çevresine açılır. Düşükte veya kapalıyken düz liste. */
final class FxOrbitMenu {
    interface Pick { void pick(String command); }
    private static final String[] NAMES = {"Özet", "Hava", "Haber", "Döviz", "Kamera", "Ayarlar"};
    private static final String[] COMMANDS = {"günlük özet", "hava durumu", "haberler", "döviz", "kamera aç", "ayarlar"};
    private static FrameLayout open;

    static boolean close() {
        if (open == null) return false;
        if (open.getParent() != null) ((FrameLayout) open.getParent()).removeView(open);
        open = null;
        return true;
    }

    static void show(FrameLayout frame, final Pick pick) {
        close();
        Context c = frame.getContext();
        if (!Fx.on(Fx.ORBIT) || FxLevel.level == 0 || Access.still) {
            new AlertDialog.Builder(c).setItems(NAMES, new DialogInterface.OnClickListener() {
                public void onClick(DialogInterface dialog, int which) { pick.pick(COMMANDS[which]); }
            }).show();
            return;
        }
        float d = c.getResources().getDisplayMetrics().density;
        open = new FrameLayout(c);
        open.setBackgroundColor(0xC0000000);
        open.setContentDescription("Menüyü kapat");
        open.setOnClickListener(new View.OnClickListener() {
            public void onClick(View v) { close(); }
        });
        for (int i = 0; i < NAMES.length; i++) {
            final String command = COMMANDS[i];
            TextView item = new TextView(c);
            item.setText(NAMES[i]);
            item.setGravity(Gravity.CENTER);
            item.setTextColor(0xFFF2FAFF);
            item.setTextSize(13);
            GradientDrawable shape = new GradientDrawable();
            shape.setShape(GradientDrawable.OVAL);
            shape.setColor(0xFF0C1634);
            shape.setStroke((int) (2 * d), 0xFF000000 | FxDraw.TEAL);
            item.setBackground(shape);
            item.setOnClickListener(new View.OnClickListener() {
                public void onClick(View v) { close(); pick.pick(command); }
            });
            open.addView(item, new FrameLayout.LayoutParams((int) (76 * d), (int) (76 * d), Gravity.CENTER));
            double a = -Math.PI / 2 + i * Math.PI * 2 / NAMES.length;
            item.setAlpha(0);
            item.animate().alpha(1).translationX((float) Math.cos(a) * 112 * d).translationY((float) Math.sin(a) * 112 * d)
                    .setStartDelay(i * 35).setDuration(280);
        }
        frame.addView(open, new FrameLayout.LayoutParams(-1, -1));
    }
}
