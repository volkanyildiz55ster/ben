package com.volkanyildiz.asistan;

import android.app.Activity;
import android.content.Intent;
import android.content.SharedPreferences;
import android.graphics.Color;
import android.os.Bundle;
import android.view.KeyEvent;
import android.view.View;
import android.view.inputmethod.EditorInfo;
import android.widget.*;
import java.util.List;

/** Alışveriş listesi: ekle, işaretle, alınanları sil, paylaş. */
public class ShoppingActivity extends Activity {
    private SharedPreferences prefs;
    private Theme theme;
    private LinearLayout rows;

    @Override protected void onCreate(Bundle state) {
        super.onCreate(state);
        prefs = getSharedPreferences("ayarlar", MODE_PRIVATE);
        theme = Theme.get(prefs.getInt("theme", 0));
        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setBackgroundColor(theme.background);
        root.setPadding(dp(14), dp(14), dp(14), dp(14));
        TextView title = new TextView(this);
        title.setText("Alışveriş listesi");
        title.setTextSize(22);
        title.setTextColor(theme.accent);
        root.addView(title);
        final EditText field = new EditText(this);
        field.setHint("Ürün yazıp klavyeden tamam'a basın");
        field.setSingleLine(true);
        field.setTextColor(theme.text);
        field.setHintTextColor(Color.GRAY);
        field.setImeOptions(EditorInfo.IME_ACTION_DONE);
        field.setOnEditorActionListener(new TextView.OnEditorActionListener() {
            public boolean onEditorAction(TextView v, int id, KeyEvent e) {
                if (e != null && e.getAction() != KeyEvent.ACTION_DOWN) return true;
                store(Info.add(list(), field.getText().toString()));
                field.setText("");
                return true;
            }
        });
        root.addView(field);
        rows = new LinearLayout(this);
        rows.setOrientation(LinearLayout.VERTICAL);
        ScrollView scroll = new ScrollView(this);
        scroll.addView(rows);
        root.addView(scroll, new LinearLayout.LayoutParams(-1, 0, 1));
        Button clear = new Button(this);
        clear.setText("Alınanları sil");
        clear.setOnClickListener(new View.OnClickListener() {
            public void onClick(View v) {
                new android.app.AlertDialog.Builder(ShoppingActivity.this).setMessage("Alınan ürünler silinsin mi?")
                        .setPositiveButton("Sil", new android.content.DialogInterface.OnClickListener() {
                            public void onClick(android.content.DialogInterface d, int w) {
                                List<String[]> items = Info.items(list());
                                for (int i = items.size() - 1; i >= 0; i--) if (items.get(i)[0].equals("1")) items.remove(i);
                                store(Info.join(items));
                            }
                        }).setNegativeButton("Vazgeç", null).show();
            }
        });
        root.addView(clear);
        Button share = new Button(this);
        share.setText("Paylaş");
        share.setOnClickListener(new View.OnClickListener() {
            public void onClick(View v) {
                String text = Info.readable(list());
                if (text.isEmpty()) return;
                Intent send = new Intent(Intent.ACTION_SEND).setType("text/plain").putExtra(Intent.EXTRA_TEXT, "Alışveriş listesi:\n" + text);
                try { startActivity(Intent.createChooser(send, "Listeyi paylaş")); }
                catch (Exception e) { Toast.makeText(ShoppingActivity.this, "Paylaşacak uygulama yok.", Toast.LENGTH_SHORT).show(); }
            }
        });
        root.addView(share);
        setContentView(root);
        Insets.apply(this, theme.background);
        draw();
    }

    private String list() { return prefs.getString("shopping", ""); }

    private void store(String s) {
        prefs.edit().putString("shopping", s).apply();
        draw();
    }

    private void draw() {
        rows.removeAllViews();
        final List<String[]> items = Info.items(list());
        for (int i = 0; i < items.size(); i++) {
            final int n = i;
            CheckBox box = new CheckBox(this);
            box.setText(items.get(i)[1]);
            box.setTextSize(18);
            box.setTextColor(theme.text);
            box.setChecked(items.get(i)[0].equals("1"));
            box.setAlpha(box.isChecked() ? .5f : 1);
            box.setOnClickListener(new View.OnClickListener() {
                public void onClick(View v) {
                    items.get(n)[0] = ((CheckBox) v).isChecked() ? "1" : "0";
                    store(Info.join(items));
                }
            });
            rows.addView(box);
        }
    }

    private int dp(int v) { return (int) (v * getResources().getDisplayMetrics().density); }

    @Override protected void onPostCreate(android.os.Bundle saved) {
        super.onPostCreate(saved);
        FxTransitions.arrive(this, saved);
    }

    @Override public void finish() {
        super.finish();
        FxTransitions.back(this);
    }
}
