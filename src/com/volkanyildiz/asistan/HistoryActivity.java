package com.volkanyildiz.asistan;

import android.app.Activity;
import android.app.AlertDialog;
import android.content.DialogInterface;
import android.database.Cursor;
import android.os.Bundle;
import android.text.Editable;
import android.text.TextWatcher;
import android.view.View;
import android.widget.*;

/** Sohbet geçmişi: kelimeyle arama, mesajı, konuşmayı veya tümünü silme. */
public class HistoryActivity extends Activity {
    private SimpleCursorAdapter adapter;
    private EditText search;

    @Override protected void onCreate(Bundle state) {
        final Theme theme = Theme.get(getSharedPreferences("ayarlar", MODE_PRIVATE).getInt("theme", 0));
        setTheme(theme.light ? android.R.style.Theme_Material_Light_NoActionBar : android.R.style.Theme_Material_NoActionBar);
        super.onCreate(state);
        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setBackgroundColor(theme.background);
        search = new EditText(this);
        search.setHint("Geçmişte ara");
        search.setSingleLine(true);
        root.addView(search);
        adapter = new SimpleCursorAdapter(this, android.R.layout.simple_list_item_2, null,
                new String[]{"metin", "tarih"}, new int[]{android.R.id.text1, android.R.id.text2}, 0);
        ListView list = new ListView(this);
        list.setAdapter(adapter);
        TextView empty = new TextView(this);
        empty.setText("Kayıt yok.");
        empty.setTextColor(theme.text);
        empty.setPadding(32, 32, 32, 32);
        root.addView(empty);
        list.setEmptyView(empty);
        list.setOnItemClickListener(new AdapterView.OnItemClickListener() {
            public void onItemClick(AdapterView<?> parent, View v, int position, final long id) { remove(id); }
        });
        root.addView(list, new LinearLayout.LayoutParams(-1, 0, 1));
        Button clear = new Button(this);
        clear.setText("Tümünü sil");
        clear.setOnClickListener(new View.OnClickListener() {
            public void onClick(View v) {
                new AlertDialog.Builder(HistoryActivity.this).setMessage("Tüm sohbet geçmişi silinsin mi?")
                        .setPositiveButton("Sil", new DialogInterface.OnClickListener() {
                            public void onClick(DialogInterface d, int w) {
                                Db.get(HistoryActivity.this).clearChats();
                                MainActivity.clearChat();
                                load();
                            }
                        }).setNegativeButton("Vazgeç", null).show();
            }
        });
        root.addView(clear);
        search.addTextChangedListener(new TextWatcher() {
            public void beforeTextChanged(CharSequence s, int a, int b, int c) { }
            public void onTextChanged(CharSequence s, int a, int b, int c) { load(); }
            public void afterTextChanged(Editable s) { }
        });
        setContentView(root);
        Insets.apply(this, theme.background);
        load();
    }

    private void remove(final long id) {
        new AlertDialog.Builder(this).setTitle("Silinsin mi?")
                .setItems(new String[]{"Yalnızca bu mesajı sil", "Bu konuşmayı sil"}, new DialogInterface.OnClickListener() {
                    public void onClick(DialogInterface d, int w) {
                        if (w == 0) Db.get(HistoryActivity.this).deleteChat(id);
                        else Db.get(HistoryActivity.this).deleteConversation(id);
                        load();
                    }
                }).setNegativeButton("Vazgeç", null).show();
    }

    private void load() {
        Cursor old = adapter.swapCursor(Db.get(this).chats(search.getText().toString().trim()));
        if (old != null) old.close();
    }

    @Override protected void onDestroy() {
        Cursor old = adapter.swapCursor(null);
        if (old != null) old.close();
        super.onDestroy();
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
