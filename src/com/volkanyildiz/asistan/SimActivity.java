package com.volkanyildiz.asistan;

import android.app.Activity;
import android.os.Bundle;
import android.view.View;
import android.widget.*;

public class SimActivity extends Activity {
    private FrameLayout stage;
    private TextView hint;
    private int mode;

    @Override protected void onCreate(Bundle state) {
        super.onCreate(state);
        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setBackgroundColor(0xFF0B1026);
        root.setFitsSystemWindows(true);
        LinearLayout bar = new LinearLayout(this);
        String[] names = {"Fişek", "Güneş", "Toplar", "Kar"};
        for (int i = 0; i < names.length; i++) {
            final int m = i;
            Button b = new Button(this);
            b.setText(names[i]);
            b.setOnClickListener(new View.OnClickListener() {
                public void onClick(View v) { show(m); }
            });
            bar.addView(b, new LinearLayout.LayoutParams(0, -2, 1));
        }
        root.addView(bar);
        hint = new TextView(this);
        hint.setTextColor(0xFFCCCCCC);
        hint.setPadding(24, 8, 24, 8);
        root.addView(hint);
        stage = new FrameLayout(this);
        root.addView(stage, new LinearLayout.LayoutParams(-1, 0, 1));
        setContentView(root);
        Insets.apply(this, Theme.get(getSharedPreferences("ayarlar", MODE_PRIVATE).getInt("theme", 0)).background);
        show(state != null ? state.getInt("mode") : getIntent().getIntExtra("mode", 0));
    }

    private void show(int m) {
        mode = m;
        String[] hints = {"Patlatmak için dokunun", "Gezegenlerin dönüş hızları gerçek orana uygun; boyut ve uzaklıklar ölçekli değil",
                "Top eklemek için dokunun", "Rüzgârın yönü için sağa veya sola dokunun"};
        hint.setText(hints[m]);
        stage.removeAllViews();
        stage.addView(new SimView(this, m));
    }

    @Override protected void onSaveInstanceState(Bundle out) {
        super.onSaveInstanceState(out);
        out.putInt("mode", mode);
    }

    @Override protected void onPostCreate(android.os.Bundle saved) {
        super.onPostCreate(saved);
        FxTransitions.arrive(this, saved);
    }

    @Override public void finish() {
        super.finish();
        FxTransitions.back(this);
    }
}
