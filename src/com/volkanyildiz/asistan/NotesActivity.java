package com.volkanyildiz.asistan;

import android.app.Activity;
import android.app.AlertDialog;
import android.content.DialogInterface;
import android.graphics.Color;
import android.graphics.Paint;
import android.os.Bundle;
import android.view.View;
import android.widget.*;
import java.util.List;

/** Notlar ekranı: notlar ve işaretlenebilir yapılacaklar; kaydırınca silinir. */
public class NotesActivity extends Activity {
    private Theme theme;
    private LinearLayout rows;
    private Button undo;
    private String removedFrom;
    private Notes.Item removed;

    @Override protected void onCreate(Bundle state) {
        theme = Theme.get(getSharedPreferences("ayarlar", MODE_PRIVATE).getInt("theme", 0));
        setTheme(theme.light ? android.R.style.Theme_Material_Light_NoActionBar : android.R.style.Theme_Material_NoActionBar);
        super.onCreate(state);
        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setBackgroundColor(theme.background);
        root.setPadding(dp(14), dp(14), dp(14), dp(14));
        root.addView(title("Notlar", 22));
        final EditText field = new EditText(this);
        field.setHint("Bir şey yazın");
        field.setTextColor(theme.text);
        field.setHintTextColor(Color.GRAY);
        root.addView(field);
        LinearLayout buttons = new LinearLayout(this);
        String[] names = {"Yapılacak ekle", "Not ekle"};
        final String[] tables = {Notes.TODOS, Notes.NOTES};
        for (int i = 0; i < 2; i++) {
            final String table = tables[i];
            Button b = new Button(this);
            b.setText(names[i]);
            b.setOnClickListener(new View.OnClickListener() {
                public void onClick(View v) {
                    Notes.add(NotesActivity.this, table, field.getText().toString());
                    field.setText("");
                    draw();
                }
            });
            buttons.addView(b, new LinearLayout.LayoutParams(0, -2, 1));
        }
        root.addView(buttons);
        rows = new LinearLayout(this);
        rows.setOrientation(LinearLayout.VERTICAL);
        ScrollView scroll = new ScrollView(this);
        scroll.addView(rows);
        root.addView(scroll, new LinearLayout.LayoutParams(-1, 0, 1));
        undo = new Button(this);
        undo.setText("Silineni geri al");
        undo.setVisibility(View.GONE);
        undo.setOnClickListener(new View.OnClickListener() {
            public void onClick(View v) {
                Notes.restore(NotesActivity.this, removedFrom, removed);
                undo.setVisibility(View.GONE);
                draw();
            }
        });
        root.addView(undo);
        setContentView(root);
        Insets.apply(this, theme.background);
        draw();
    }

    private TextView title(String s, int size) {
        TextView t = new TextView(this);
        t.setText(s);
        t.setTextSize(size);
        t.setTextColor(theme.accent);
        t.setPadding(0, dp(8), 0, dp(4));
        return t;
    }

    private void draw() {
        rows.removeAllViews();
        section("Yapılacaklar", Notes.TODOS);
        section("Notlar", Notes.NOTES);
    }

    private void section(String name, final String table) {
        rows.addView(title(name, 17));
        List<Notes.Item> items = Notes.all(this, table);
        if (items.isEmpty()) {
            TextView none = new TextView(this);
            none.setText("Henüz yok.");
            none.setTextColor(Color.GRAY);
            rows.addView(none);
        }
        for (final Notes.Item item : items) {
            TextView row;
            if (Notes.TODOS.equals(table)) {
                final CheckBox box = new CheckBox(this);
                box.setChecked(item.done);
                box.setOnClickListener(new View.OnClickListener() {
                    public void onClick(View v) {
                        Notes.done(NotesActivity.this, item.id, box.isChecked());
                        draw();
                    }
                });
                if (item.done) box.setPaintFlags(box.getPaintFlags() | Paint.STRIKE_THRU_TEXT_FLAG);
                row = box;
            } else row = new TextView(this);
            row.setText(item.text);
            row.setTextSize(18);
            row.setTextColor(theme.text);
            row.setAlpha(item.done ? .5f : 1);
            row.setMinHeight(dp(48));
            row.setPadding(row.getPaddingLeft(), dp(10), dp(8), dp(10));
            // Ekran okuyucu için kaydırma yerine uzun basma da siler
            row.setOnLongClickListener(new View.OnLongClickListener() {
                public boolean onLongClick(View v) {
                    new AlertDialog.Builder(NotesActivity.this).setMessage("Silinsin mi?")
                            .setPositiveButton("Sil", new DialogInterface.OnClickListener() {
                                public void onClick(DialogInterface d, int w) { delete(table, item); }
                            }).setNegativeButton("Vazgeç", null).show();
                    return true;
                }
            });
            row.setOnTouchListener(new SwipeDelete(new Runnable() {
                public void run() { delete(table, item); }
            }));
            rows.addView(row, new LinearLayout.LayoutParams(-1, -2));
        }
    }

    private void delete(final String table, final Notes.Item item) {
        new android.app.AlertDialog.Builder(this).setMessage("\"" + item.text + "\" silinsin mi?")
                .setPositiveButton("Sil", new android.content.DialogInterface.OnClickListener() {
                    public void onClick(android.content.DialogInterface d, int w) { remove(table, item); }
                }).setNegativeButton("Vazgeç", null)
                .setOnDismissListener(new android.content.DialogInterface.OnDismissListener() {
                    public void onDismiss(android.content.DialogInterface d) { draw(); }
                }).show();
    }

    private void remove(String table, Notes.Item item) {
        Notes.delete(this, table, item.id);
        removedFrom = table;
        removed = item;
        undo.setVisibility(View.VISIBLE);
        draw();
    }

    private int dp(int v) { return (int) (v * getResources().getDisplayMetrics().density); }

    @Override protected void onPostCreate(Bundle saved) {
        super.onPostCreate(saved);
        FxTransitions.arrive(this, saved);
    }

    @Override public void finish() {
        super.finish();
        FxTransitions.back(this);
    }
}
