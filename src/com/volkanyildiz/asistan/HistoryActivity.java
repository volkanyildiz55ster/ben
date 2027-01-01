package com.volkanyildiz.asistan;

import android.app.Activity;
import android.app.AlertDialog;
import android.content.Context;
import android.content.DialogInterface;
import android.content.Intent;
import android.database.Cursor;
import android.os.Bundle;
import android.text.Editable;
import android.text.TextWatcher;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.*;

/** Sohbet geçmişi: kelimeyle arama, konuşmayı açıp sürdürme, mesajı, konuşmayı veya tümünü silme. */
public class HistoryActivity extends Activity {
    private CursorAdapter adapter;
    private EditText search;

    @Override protected void onCreate(Bundle state) {
        final Theme theme = Theme.get(getSharedPreferences("ayarlar", MODE_PRIVATE).getInt("theme", 0));
        setTheme(Nexus.style(theme));
        super.onCreate(state);
        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.addView(Nexus.header(this, "Sohbet geçmişi"));
        root.setPadding(Nexus.dp(14), Nexus.dp(10), Nexus.dp(14), Nexus.dp(12));
        search = new EditText(this);
        search.setHint("Geçmişte ara");
        search.setSingleLine(true);
        root.addView(search, Nexus.at(-1, -2, 0, 0, 0, 0, 8));
        adapter = new CursorAdapter(this, null, 0) {
            @Override public View newView(Context c, Cursor cursor, ViewGroup parent) {
                FrameLayout box = new FrameLayout(c);
                LinearLayout card = Nexus.column(c);
                card.setBackground(Nexus.card(theme, 16));
                card.setPadding(Nexus.dp(15), Nexus.dp(12), Nexus.dp(15), Nexus.dp(12));
                TextView text = Nexus.text(c, "", 15, theme.text, 0);
                text.setMaxLines(4);
                text.setEllipsize(android.text.TextUtils.TruncateAt.END);
                card.addView(text);
                card.addView(Nexus.text(c, "", 12.5f, Nexus.faint(theme), 0), Nexus.at(-2, -2, 0, 0, 5, 0, 0));
                box.addView(card);
                box.setPadding(0, Nexus.dp(4), 0, Nexus.dp(4));
                return box;
            }
            @Override public void bindView(View v, Context c, Cursor cursor) {
                LinearLayout card = (LinearLayout) ((FrameLayout) v).getChildAt(0);
                ((TextView) card.getChildAt(0)).setText(Markdown.speakable(cursor.getString(2)));
                ((TextView) card.getChildAt(1)).setText(cursor.getString(1));
            }
        };
        ListView list = new ListView(this);
        list.setDivider(null);
        list.setSelector(new android.graphics.drawable.ColorDrawable(0));
        list.setVerticalScrollBarEnabled(false);
        list.setAdapter(adapter);
        TextView empty = Nexus.text(this, "Kayıt yok. Sohbet ettikçe konuşmalar burada birikir.", 15, Nexus.faint(theme), 0);
        empty.setPadding(Nexus.dp(24), Nexus.dp(48), Nexus.dp(24), Nexus.dp(24));
        empty.setGravity(Gravity.CENTER_HORIZONTAL);
        root.addView(empty, new LinearLayout.LayoutParams(-1, -2));
        list.setEmptyView(empty);
        list.setOnItemClickListener(new AdapterView.OnItemClickListener() {
            public void onItemClick(AdapterView<?> parent, View v, int position, final long id) { choose(id); }
        });
        root.addView(list, new LinearLayout.LayoutParams(-1, 0, 1));
        Button clear = new Button(this);
        clear.setText("Tümünü sil");
        Nexus.danger(clear, theme);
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
        root.addView(clear, Nexus.at(-1, -2, 0, 0, 8, 0, 0));
        search.addTextChangedListener(new TextWatcher() {
            public void beforeTextChanged(CharSequence s, int a, int b, int c) { }
            public void onTextChanged(CharSequence s, int a, int b, int c) { load(); }
            public void afterTextChanged(Editable s) { }
        });
        setContentView(root);
        Insets.apply(this, theme);
        load();
    }

    private void choose(final long id) {
        new AlertDialog.Builder(this).setTitle("Ne yapılsın?")
                .setItems(new String[]{"Konuşmayı aç ve sürdür", "Yalnızca bu mesajı sil", "Bu konuşmayı sil"}, new DialogInterface.OnClickListener() {
                    public void onClick(DialogInterface d, int w) {
                        if (w == 0) {
                            MainActivity.openRow = id;
                            startActivity(new Intent(HistoryActivity.this, MainActivity.class).addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP | Intent.FLAG_ACTIVITY_SINGLE_TOP));
                            finish();
                            return;
                        }
                        Db db = Db.get(HistoryActivity.this);
                        if (w == 1) db.deleteChat(id);
                        else {
                            Db.Talk talk = db.talkOf(id);
                            if (talk == null) return;
                            db.delete(talk);
                            if (talk.id != 0 && talk.id == ChatView.talk()) MainActivity.clearChat();
                        }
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

    @Override protected void onPostCreate(Bundle saved) {
        super.onPostCreate(saved);
        FxTransitions.arrive(this, saved);
    }

    @Override public void finish() {
        super.finish();
        FxTransitions.back(this);
    }
}
