package com.volkanyildiz.asistan;

import android.app.Activity;
import android.app.AlertDialog;
import android.content.DialogInterface;
import android.os.Bundle;
import android.text.Editable;
import android.text.TextWatcher;
import android.view.View;
import android.widget.*;
import java.io.File;

public class HistoryActivity extends Activity {
    private ArrayAdapter<String> adapter;
    private File file;

    @Override protected void onCreate(Bundle state) {
        final Theme theme = Theme.get(getSharedPreferences("ayarlar", MODE_PRIVATE).getInt("theme", 0));
        setTheme(theme.light ? android.R.style.Theme_Material_Light_NoActionBar : android.R.style.Theme_Material_NoActionBar);
        super.onCreate(state);
        file = new File(getFilesDir(), "history.txt");
        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setBackgroundColor(theme.background);
        final EditText search = new EditText(this);
        search.setHint("Geçmişte ara");
        search.setSingleLine(true);
        root.addView(search);
        adapter = new ArrayAdapter<String>(this, android.R.layout.simple_list_item_1);
        ListView list = new ListView(this);
        list.setAdapter(adapter);
        root.addView(list, new LinearLayout.LayoutParams(-1, 0, 1));
        Button clear = new Button(this);
        clear.setText("Geçmişi sil");
        clear.setOnClickListener(new View.OnClickListener() {
            public void onClick(View v) {
                new AlertDialog.Builder(HistoryActivity.this).setMessage("Tüm sohbet geçmişi silinsin mi?")
                        .setPositiveButton("Sil", new DialogInterface.OnClickListener() {
                            public void onClick(DialogInterface d, int w) {
                                file.delete();
                                adapter.clear();
                                MainActivity.clearChat();
                            }
                        }).setNegativeButton("Vazgeç", null).show();
            }
        });
        root.addView(clear);
        search.addTextChangedListener(new TextWatcher() {
            public void beforeTextChanged(CharSequence s, int a, int b, int c) { }
            public void onTextChanged(CharSequence s, int a, int b, int c) { load(s.toString()); }
            public void afterTextChanged(Editable s) { }
        });
        setContentView(root);
        Insets.apply(this, theme.background);
        load("");
    }

    private void load(String q) {
        adapter.clear();
        adapter.addAll(History.search(file, q));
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
