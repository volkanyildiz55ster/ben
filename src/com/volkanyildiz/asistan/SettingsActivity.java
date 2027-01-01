package com.volkanyildiz.asistan;

import android.app.Activity;
import android.app.AlertDialog;
import android.content.ClipData;
import android.content.ClipboardManager;
import android.content.DialogInterface;
import android.content.Intent;
import android.content.SharedPreferences;
import android.net.Uri;
import android.os.Bundle;
import android.text.InputType;
import android.view.View;
import android.widget.*;
import java.util.ArrayList;
import java.util.List;

/** Ayarlar ekranı. Her değişiklik ekrandan çıkarken kaydedilir. */
public class SettingsActivity extends Activity {
    private SharedPreferences prefs;
    private Theme theme;
    private LinearLayout page, section, jumps;
    private ScrollView scroll;
    private EditText key, model, url;
    private TextView result;

    @Override protected void onCreate(Bundle state) {
        prefs = getSharedPreferences("ayarlar", MODE_PRIVATE);
        theme = Theme.get(prefs.getInt("theme", 0));
        setTheme(Nexus.style(theme));
        super.onCreate(state);
        page = new LinearLayout(this);
        page.setOrientation(LinearLayout.VERTICAL);
        page.setPadding(dp(14), 0, dp(14), dp(30));
        scroll = new ScrollView(this);
        scroll.setVerticalScrollBarEnabled(false);
        scroll.addView(page);
        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        View head = Nexus.header(this, "Ayarlar");
        head.setPadding(dp(14), dp(10), dp(14), dp(8));
        root.addView(head);
        HorizontalScrollView strip = new HorizontalScrollView(this);
        strip.setHorizontalScrollBarEnabled(false);
        jumps = Nexus.row(this);
        jumps.setPadding(dp(10), 0, dp(10), dp(8));
        strip.addView(jumps);
        root.addView(strip);
        root.addView(scroll, new LinearLayout.LayoutParams(-1, 0, 1));

        section("Yapay zekâ (Google AI Studio)", "spark", "Yapay zekâ");
        section.addView(text("1. Aşağıdaki düğmeyle AI Studio'yu açın.\n2. API anahtarı oluşturup kopyalayın.\n"
                + "3. Buraya dönüp \"Yapıştır\" ve \"Anahtarı test et\"e dokunun.", 14, theme.text));
        button(section, "AI Studio'da anahtar al", new View.OnClickListener() {
            public void onClick(View v) {
                try { startActivity(new Intent(Intent.ACTION_VIEW, Uri.parse("https://aistudio.google.com/apikey"))); }
                catch (Exception e) { toast("Tarayıcı bulunamadı."); }
            }
        });
        key = field("Gemini API anahtarı", prefs.getString("key", ""));
        hide(true);
        check("Anahtarı göster", null, false, new CompoundButton.OnCheckedChangeListener() {
            public void onCheckedChanged(CompoundButton b, boolean on) { hide(!on); }
        });
        button(section, "Yapıştır", new View.OnClickListener() {
            public void onClick(View v) {
                ClipData clip = ((ClipboardManager) getSystemService(CLIPBOARD_SERVICE)).getPrimaryClip();
                if (clip == null || clip.getItemCount() == 0) { toast("Pano boş."); return; }
                key.setText(clip.getItemAt(0).coerceToText(SettingsActivity.this).toString().trim());
            }
        });
        section.addView(text("Model adı", 13, Nexus.faint(theme)));
        model = field("Model adı", prefs.getString("model", Gemini.DEFAULT_MODEL));
        button(section, "Model listesinden seç", new View.OnClickListener() {
            public void onClick(View v) { pickModel(v); }
        });
        button(section, "Anahtarı test et", new View.OnClickListener() {
            public void onClick(View v) { test((Button) v); }
        });
        result = text("", 14, theme.accent);
        section.addView(result);

        section("Görünüm", "palette", "Görünüm");
        List<String> names = new ArrayList<String>();
        for (Theme t : Theme.ALL) names.add(t.name);
        Spinner themes = new Spinner(this);
        themes.setAdapter(new ArrayAdapter<String>(this, android.R.layout.simple_spinner_dropdown_item, names));
        themes.setSelection(prefs.getInt("theme", 0));
        themes.setOnItemSelectedListener(new AdapterView.OnItemSelectedListener() {
            public void onItemSelected(AdapterView<?> a, View v, int position, long id) {
                if (position == prefs.getInt("theme", 0)) return;
                prefs.edit().putInt("theme", position).apply();
                recreate();
            }
            public void onNothingSelected(AdapterView<?> a) { }
        });
        section.addView(text("Ayarlar ve diğer ekranların teması", 13, Nexus.faint(theme)));
        section.addView(themes, Nexus.at(-1, -2, 0, 0, 2, 0, 6));
        section.addView(text("Ana ekran teması", 13, Nexus.faint(theme)));
        choice(FxSkin.NAMES, "skin", 0);
        section.addView(text("Vurgu rengi", 13, Nexus.faint(theme)));
        choice(FxSkin.ACCENT_NAMES, "accent", 0);
        button(section, "Arka plan resmi seç", new View.OnClickListener() {
            public void onClick(View v) {
                Intent pick = new Intent(Intent.ACTION_OPEN_DOCUMENT).addCategory(Intent.CATEGORY_OPENABLE).setType("image/*");
                try { startActivityForResult(pick, PICTURE); } catch (Exception e) { toast("Resim seçici açılamadı"); }
            }
        });
        button(section, "Arka plan resmini kaldır", new View.OnClickListener() {
            public void onClick(View v) {
                confirm("Arka plan resmi silinsin mi?", new Runnable() {
                    public void run() {
                        FxWallpaper.file(SettingsActivity.this).delete();
                        prefs.edit().remove("bgStamp").apply();
                        toast("Resim kaldırıldı");
                    }
                });
            }
        });
        check("Görsel efektler ve animasyonlar", "fx", true, null);
        check("Ana ekranda robot (kapalıyken küre)", "robot", true, null);
        check("Yüksek kontrast", "contrast", false, null);
        section.addView(text("Efekt yoğunluğu", 13, Nexus.faint(theme)));
        Spinner strength = new Spinner(this);
        strength.setAdapter(new ArrayAdapter<String>(this, android.R.layout.simple_spinner_dropdown_item, FxLevel.NAMES));
        strength.setSelection(prefs.getInt("fxLevel", 1));
        strength.setOnItemSelectedListener(new AdapterView.OnItemSelectedListener() {
            public void onItemSelected(AdapterView<?> a, View v, int position, long id) {
                prefs.edit().putInt("fxLevel", position).apply();
            }
            public void onNothingSelected(AdapterView<?> a) { }
        });
        section.addView(strength, Nexus.at(-1, -2, 0, 0, 2, 0, 6));
        effects();

        section("Ses", "sound", "Ses");
        check("Sesli yanıt", "voice", true, null);
        check("Sürekli sohbet (yanıttan sonra tekrar dinle)", "loop", false, null);
        check("Dinleme bip sesi", "sfx", true, null);
        check("Açılış sesi", "sndBoot", true, null);
        check("Buton sesleri", "sndKeys", true, null);
        check("Hafif uzay ambiyansı", "sndAmbient", false, null);
        section.addView(text("Telefon sessizde veya titreşimdeyken efekt sesleri çalmaz.", 12, Nexus.faint(theme)));
        section.addView(text("Konuşma hızı, ton ve ses seçimi Keşfet bölümündeki \"Ses ayarları\"ndadır.", 13, Nexus.faint(theme)));

        section("Asistan", "users", "Asistan");
        button(section, "Asistan modelleri (Atlas, Bekçi, Titan…)", new View.OnClickListener() {
            public void onClick(View v) { startActivity(new Intent(SettingsActivity.this, PersonaActivity.class)); }
        });
        check("\"Hey Yıldız\" ile uyandır (yalnızca uygulama açıkken)", "wake", false, null);
        nebula();
        check("Yalnızca \"Yıldız\" demek de uyandırsın (yanlışlıkla daha sık tetiklenebilir)", "tekYildiz", false, null);
        check("\"Hey Yıldız\" yalnızca şarjdayken dinlesin", "uyanSarj", true, null);
        section.addView(text("Arka planda dinleme pili tüketir (henüz ölçülmedi). Ses, telefonun ses tanıma servisine gider ve internete gönderilebilir. Uygulama kapalıyken söz duyulursa bildirime dokunmanız gerekir.", 12, Nexus.faint(theme)));
        googleAndPc();
        check("İngilizce sesli mod (English voice mode)", "english", false, null);
        section.addView(text("Uyandırma modu mikrofonu sürekli dinletir; pil tüketimi artar ve bazı telefonlar her seferinde bip sesi çıkarır. Sesiniz telefonun ses tanıma servisine gider.", 12, Nexus.faint(theme)));

        section("Sabah bildirimi", "sun", "Sabah bildirimi");
        final Button time = new Button(this);
        time.setText(clock());
        check("Her gün günlük özet gönder", null, false, null);
        CheckBox daily = (CheckBox) section.getChildAt(section.getChildCount() - 1);
        daily.setChecked(prefs.getBoolean("notify", false));
        daily.setOnCheckedChangeListener(new CompoundButton.OnCheckedChangeListener() {
            public void onCheckedChanged(CompoundButton b, boolean on) {
                prefs.edit().putBoolean("notify", on).apply();
                if (on && android.os.Build.VERSION.SDK_INT >= 33
                        && checkSelfPermission("android.permission.POST_NOTIFICATIONS") != android.content.pm.PackageManager.PERMISSION_GRANTED)
                    requestPermissions(new String[]{"android.permission.POST_NOTIFICATIONS"}, 8);
                Morning.schedule(SettingsActivity.this);
            }
        });
        time.setOnClickListener(new View.OnClickListener() {
            public void onClick(View v) {
                new android.app.TimePickerDialog(SettingsActivity.this, new android.app.TimePickerDialog.OnTimeSetListener() {
                    public void onTimeSet(TimePicker p, int hour, int minute) {
                        prefs.edit().putInt("notifyHour", hour).putInt("notifyMinute", minute).apply();
                        time.setText(clock());
                        Morning.schedule(SettingsActivity.this);
                    }
                }, prefs.getInt("notifyHour", 8), prefs.getInt("notifyMinute", 0), true).show();
            }
        });
        section.addView(time);

        section("Namaz vakti bildirimi", "moon", "Namaz");
        check("Vakit girince bildir", null, false, null);
        CheckBox prayer = (CheckBox) section.getChildAt(section.getChildCount() - 1);
        prayer.setChecked(prefs.getBoolean("prayer", false));
        prayer.setOnCheckedChangeListener(new CompoundButton.OnCheckedChangeListener() {
            public void onCheckedChanged(CompoundButton b, boolean on) {
                prefs.edit().putBoolean("prayer", on).apply();
                if (on && android.os.Build.VERSION.SDK_INT >= 33
                        && checkSelfPermission("android.permission.POST_NOTIFICATIONS") != android.content.pm.PackageManager.PERMISSION_GRANTED)
                    requestPermissions(new String[]{"android.permission.POST_NOTIFICATIONS"}, 8);
                Prayer.syncLater(SettingsActivity.this);
            }
        });
        section.addView(text("Konum, Hava bölümünde en son belirlenen yerdir. Bildirim birkaç dakika gecikebilir.", 12, Nexus.faint(theme)));

        section("Güncelleme", "download", "Güncelleme");
        url = field("https://…/version.json", Updater.address(prefs));
        button(section, "Güncellemeyi kontrol et", new View.OnClickListener() {
            public void onClick(View v) { save(); Updater.check(SettingsActivity.this, Updater.address(prefs), true); }
        });

        section("Veriler", "data", "Veriler");
        check("Sohbet geçmişini sakla", "gecmis", true, null);
        check("Notlar ve yapılacaklar", "notlar", true, null);
        check("Serbest cümleyle komut (yapay zekâ eylem seçer)", "serbest", true, null);
        check("Akıllı ev komutları", "ev", true, null);
        button(section, "Akıllı ev: adres, anahtar ve cihazlar", new View.OnClickListener() {
            public void onClick(View v) { startActivity(new Intent(SettingsActivity.this, HomeActivity.class)); }
        });
        check("İki dilli çeviri modu", "ceviri", true, null);
        button(section, "Çeviri ekranını aç", new View.OnClickListener() {
            public void onClick(View v) {
                if (prefs.getBoolean("ceviri", true)) startActivity(new Intent(SettingsActivity.this, TranslateActivity.class));
                else toast("Çeviri modu kapalı.");
            }
        });
        check("Takvimi günlük özete ekle", "ozetTakvim", true, null);
        mail();
        check("Hatırlatıcılar", "hatirlat", true, null);
        check("Hatırlatmayı sesli oku", "hatirlatSes", true, null);
        button(section, "Hatırlatıcıları listele", new View.OnClickListener() {
            public void onClick(View v) { startActivity(new Intent(SettingsActivity.this, RemindersActivity.class)); }
        });
        button(section, "Notlar ekranını aç", new View.OnClickListener() {
            public void onClick(View v) { startActivity(new Intent(SettingsActivity.this, NotesActivity.class)); }
        });
        button(section, "Sohbet geçmişi", new View.OnClickListener() {
            public void onClick(View v) { startActivity(new Intent(SettingsActivity.this, HistoryActivity.class)); }
        });
        button(section, "Sohbeti temizle", new View.OnClickListener() {
            public void onClick(View v) {
                confirm("Ekrandaki sohbet temizlensin mi?", new Runnable() {
                    public void run() { MainActivity.clearChat(); toast("Sohbet temizlendi."); }
                });
            }
        });
        button(section, "Notları sil", new View.OnClickListener() {
            public void onClick(View v) {
                confirm("Tüm notlar silinsin mi?", new Runnable() {
                    public void run() { Notes.clear(SettingsActivity.this, Notes.NOTES); toast("Notlar silindi."); }
                });
            }
        });
        button(section, "API anahtarını sil", new View.OnClickListener() {
            public void onClick(View v) {
                confirm("Kayıtlı API anahtarı silinsin mi?", new Runnable() {
                    public void run() {
                        key.setText("");
                        result.setText("");
                        prefs.edit().remove("key").apply();
                    }
                });
            }
        });

        section("Hakkında", "info", "Hakkında");
        section.addView(text("NEXUS AI, sürüm " + Updater.versionName(this) + "\nKurucu: Volkan Yıldız\n"
                + "Yazı tipi: Rubik (SIL OFL 1.1).\nHava verisi: Open-Meteo.com (CC BY 4.0).\nDöviz: fawazahmed0 exchange-api. Namaz: AlAdhan. Haber: TRT Haber.", 14, theme.text));
        setContentView(root);
        Insets.apply(this, theme);
    }

    private String clock() {
        return String.format(java.util.Locale.US, "Bildirim saati: %02d:%02d", prefs.getInt("notifyHour", 8), prefs.getInt("notifyMinute", 0));
    }

    private void test(final Button button) {
        save();
        final String k = prefs.getString("key", ""), m = prefs.getString("model", Gemini.DEFAULT_MODEL);
        if (k.isEmpty()) { result.setText("Önce API anahtarını girin."); return; }
        button.setEnabled(false);
        result.setText("Deneniyor…");
        final List<String[]> turns = new ArrayList<String[]>();
        turns.add(new String[]{"user", "Yalnızca 'Merhaba' de."});
        new Thread(new Runnable() {
            public void run() {
                String message;
                try {
                    Gemini.ask(Gemini.BASE, k, m, turns, null);
                    message = "✓ Bağlantı başarılı. Anahtar çalışıyor.";
                } catch (Gemini.ApiException e) { message = "✗ " + e.getMessage(); }
                catch (Exception e) { message = "✗ " + Gemini.explain(e, k); }
                final String done = message;
                runOnUiThread(new Runnable() {
                    public void run() {
                        result.setText(done);
                        button.setEnabled(true);
                    }
                });
            }
        }).start();
    }

    /** Anahtarla kullanılabilen sohbet modelleri Google'dan alınır. */
    private void pickModel(final View anchor) {
        final String k = key.getText().toString().trim();
        if (k.isEmpty()) { result.setText("Önce API anahtarını girin."); return; }
        anchor.setEnabled(false);
        result.setText("Modeller alınıyor…");
        new Thread(new Runnable() {
            public void run() {
                List<String> found = new ArrayList<String>();
                String message = "";
                try {
                    found = Gemini.models(Gemini.BASE, k);
                    if (found.isEmpty()) message = "Kullanılabilir model bulunamadı.";
                } catch (Gemini.ApiException e) { message = e.getMessage(); }
                catch (Exception e) { message = Gemini.explain(e, k); }
                final List<String> ids = found;
                final String done = message;
                runOnUiThread(new Runnable() {
                    public void run() {
                        if (isDestroyed() || isFinishing()) return;
                        anchor.setEnabled(true);
                        result.setText(done);
                        if (ids.isEmpty()) return;
                        String[] names = new String[ids.size()];
                        for (int i = 0; i < names.length; i++) names[i] = Gemini.label(ids.get(i));
                        new AlertDialog.Builder(SettingsActivity.this).setTitle("Yapay zekâ modeli")
                                .setSingleChoiceItems(names, ids.indexOf(model.getText().toString().trim()), new DialogInterface.OnClickListener() {
                                    public void onClick(DialogInterface d, int which) {
                                        model.setText(ids.get(which));
                                        d.dismiss();
                                    }
                                }).setNegativeButton("Vazgeç", null).show();
                    }
                });
            }
        }).start();
    }

    private void save() {
        String m = model.getText().toString().trim();
        prefs.edit().putString("key", key.getText().toString().trim())
                .putString("model", m.isEmpty() ? Gemini.DEFAULT_MODEL : m)
                .putString("url", url.getText().toString().trim()).apply();
    }

    @Override protected void onPause() {
        save();
        Reminders.scheduleAll(this); // açma/kapama hemen uygulanır
        super.onPause();
    }

    private static final int PICTURE = 71;

    private void choice(String[] names, final String key, int fallback) {
        Spinner s = new Spinner(this);
        s.setAdapter(new ArrayAdapter<String>(this, android.R.layout.simple_spinner_dropdown_item, names));
        s.setSelection(prefs.getInt(key, fallback));
        s.setContentDescription(key.equals("skin") ? "Ana ekran teması" : "Vurgu rengi");
        s.setOnItemSelectedListener(new AdapterView.OnItemSelectedListener() {
            public void onItemSelected(AdapterView<?> a, View v, int position, long id) {
                prefs.edit().putInt(key, position).apply();
            }
            public void onNothingSelected(AdapterView<?> a) { }
        });
        section.addView(s, Nexus.at(-1, -2, 0, 0, 2, 0, 6));
    }

    @Override protected void onActivityResult(int request, int result, final Intent data) {
        super.onActivityResult(request, result, data);
        if (request == 31) { pickedAccount(result, data); return; }
        if (request != PICTURE || result != RESULT_OK || data == null || data.getData() == null) return;
        toast("Resim hazırlanıyor…");
        final android.content.Context app = getApplicationContext();
        new Thread(new Runnable() {
            public void run() {
                String message = "Arka plan resmi ayarlandı";
                try {
                    FxWallpaper.save(app, data.getData());
                    prefs.edit().putLong("bgStamp", System.currentTimeMillis()).apply();
                } catch (Exception e) { message = "Resim kullanılamadı"; }
                catch (OutOfMemoryError e) { message = "Resim çok büyük"; }
                final String m = message;
                runOnUiThread(new Runnable() { public void run() { toast(m); } });
            }
        }).start();
    }

    private void section(String title, String icon, String chip) {
        section = new LinearLayout(this);
        section.setOrientation(LinearLayout.VERTICAL);
        section.setPadding(dp(16), dp(14), dp(16), dp(16));
        section.setBackground(Nexus.card(theme, 22));
        TextView name = Nexus.text(this, title, 18, theme.text, 2);
        name.setCompoundDrawablesWithIntrinsicBounds(new NexusIcon(icon, theme.accent, 22), null, null, null);
        name.setCompoundDrawablePadding(dp(10));
        name.setPadding(0, 0, 0, dp(8));
        Nexus.extra(name, "setAccessibilityHeading", boolean.class, true);
        section.addView(name);
        page.addView(section, Nexus.at(-1, -2, 0, 0, page.getChildCount() == 0 ? 0 : 12, 0, 0));
        final View target = section;
        TextView jump = Nexus.text(this, chip, 13.5f, theme.text, 1);
        jump.setGravity(android.view.Gravity.CENTER);
        jump.setPadding(dp(14), 0, dp(14), 0);
        jump.setBackground(Nexus.card(theme, 19));
        jump.setClickable(true);
        jump.setFocusable(true);
        jump.setContentDescription(chip + " bölümüne git");
        jump.setOnClickListener(new View.OnClickListener() {
            public void onClick(View v) {
                if (Access.still) scroll.scrollTo(0, target.getTop()); else scroll.smoothScrollTo(0, target.getTop());
            }
        });
        jumps.addView(jump, Nexus.at(-2, 38, 0, 4, 0, 4, 0));
    }

    private TextView text(String s, int size, int color) {
        TextView t = new TextView(this);
        t.setText(s);
        t.setTextSize(size);
        t.setTextColor(color);
        t.setPadding(0, dp(4), 0, dp(4));
        return t;
    }

    private void button(LinearLayout parent, String label, View.OnClickListener l) {
        Button b = new Button(this);
        b.setText(label);
        b.setAllCaps(false);
        if (label.endsWith("sil") || label.endsWith("temizle") || label.endsWith("kes") || label.endsWith("kaldır")) Nexus.danger(b, theme);
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(-1, -2);
        lp.topMargin = dp(8);
        b.setLayoutParams(lp);
        b.setOnClickListener(l);
        parent.addView(b);
    }

    private EditText field(String hint, String value) {
        EditText e = new EditText(this);
        e.setHint(hint);
        e.setSingleLine(true);
        e.setText(value);
        e.setTextColor(theme.text);
        section.addView(e, Nexus.at(-1, -2, 0, 0, 4, 0, 4));
        return e;
    }

    private void hide(boolean hidden) {
        key.setInputType(InputType.TYPE_CLASS_TEXT
                | (hidden ? InputType.TYPE_TEXT_VARIATION_PASSWORD : InputType.TYPE_TEXT_VARIATION_VISIBLE_PASSWORD));
    }

    private void check(String label, final String name, boolean fallback, CompoundButton.OnCheckedChangeListener l) {
        CheckBox c = new CheckBox(this);
        c.setText(label);
        c.setTextColor(theme.text);
        if (name != null) {
            c.setChecked(prefs.getBoolean(name, fallback));
            l = new CompoundButton.OnCheckedChangeListener() {
                public void onCheckedChanged(CompoundButton b, boolean on) { prefs.edit().putBoolean(name, on).apply(); }
            };
        }
        c.setOnCheckedChangeListener(l);
        section.addView(c);
    }

    /** E-posta özeti kapalı başlar; açılırken bildirim erişiminin ne gösterdiği anlatılır. */
    private CheckBox nebulaBox;

    /** Her efekt ayrı; sürekli efektlerden en fazla 4'ü açılabilir. */
    private void effects() {
        section.addView(text("Efektler (sürekli olanlardan en fazla 4'ü açık olabilir). Ana ekran için geçerlidir.", 13, Nexus.faint(theme)));
        boolean[] wanted = FxPrefs.wanted(prefs);
        for (int i = 0; i < Fx.NAMES.length; i++) {
            final int n = i;
            CheckBox box = new CheckBox(this);
            box.setText(Fx.NAMES[i]);
            box.setTextColor(theme.text);
            box.setChecked(wanted[i]);
            box.setOnCheckedChangeListener(new CompoundButton.OnCheckedChangeListener() {
                public void onCheckedChanged(CompoundButton b, boolean on) {
                    if (on && !Fx.mayEnable(FxPrefs.wanted(prefs), n)) {
                        b.setChecked(false);
                        toast("Aynı anda en fazla 4 sürekli efekt. Önce birini kapatın.");
                        return;
                    }
                    prefs.edit().putBoolean("efekt" + n, on).apply();
                    FxPrefs.read(prefs);
                }
            });
            section.addView(box);
        }
    }

    private void googleAndPc() {
        section.addView(text(Google.connected(this) ? "Google hesabı bağlı: " + Google.account(this) : "Gmail ve Takvim (salt okuma)", 14, theme.text));
        button(section, "Google hesabını bağla", new View.OnClickListener() {
            public void onClick(View v) {
                try {
                    startActivityForResult(android.accounts.AccountManager.newChooseAccountIntent((android.accounts.Account) null,
                            (java.util.ArrayList<android.accounts.Account>) null, new String[]{"com.google"}, null, null, null, null), 31);
                } catch (Exception e) { toast("Bu cihazda Google hesabı seçilemiyor."); }
            }
        });
        button(section, "Google bağlantısını kes", new View.OnClickListener() {
            public void onClick(View v) {
                prefs.edit().remove("google").apply();
                toast("Kesildi. İzni tamamen kaldırmak için: myaccount.google.com/permissions");
            }
        });
        section.addView(text("Bilgisayar eşleştirme (isteğe bağlı): bilgisayarda yildiz_bilgisayar.py programını açın, gösterdiği adresi ve kodu yazın. Ağ şifrelenmez; yalnızca kendi ev ağınızda kullanın.", 12, Nexus.faint(theme)));
        pcField("Bilgisayar adresi (192.168.…)", "pcAdres");
        pcField("Eşleştirme kodu", "pcKod");
    }

    private void pcField(String hint, final String name) {
        android.widget.EditText e = new android.widget.EditText(this);
        e.setHint(hint);
        e.setSingleLine(true);
        e.setTextColor(theme.text);
        e.setText(prefs.getString(name, ""));
        e.addTextChangedListener(new android.text.TextWatcher() {
            public void beforeTextChanged(CharSequence s, int a, int b, int c) { }
            public void onTextChanged(CharSequence s, int a, int b, int c) { }
            public void afterTextChanged(android.text.Editable s) { prefs.edit().putString(name, s.toString().trim()).apply(); }
        });
        section.addView(e, Nexus.at(-1, -2, 0, 0, 4, 0, 4));
    }

    private void pickedAccount(int result, Intent data) {
        if (result != RESULT_OK || data == null) return;
        final String name = data.getStringExtra(android.accounts.AccountManager.KEY_ACCOUNT_NAME);
        if (name == null) return;
        android.accounts.AccountManager.get(this).getAuthToken(new android.accounts.Account(name, "com.google"), Google.SCOPES,
                (Bundle) null, this, new android.accounts.AccountManagerCallback<Bundle>() {
                    public void run(android.accounts.AccountManagerFuture<Bundle> future) {
                        try {
                            if (future.getResult().getString(android.accounts.AccountManager.KEY_AUTHTOKEN) == null) throw new SecurityException();
                            prefs.edit().putString("google", name).apply();
                            toast("Google hesabı bağlandı.");
                            recreate();
                        } catch (android.accounts.OperationCanceledException e) { toast("Google izni verilmedi."); }
                        catch (java.io.IOException e) { toast("Google'a ulaşılamadı. İnterneti kontrol edip yeniden deneyin."); }
                        catch (Exception e) {
                            toast("İzin alınamadı. Google Cloud kurulumu tamamlanmış olmalı." + (e.getMessage() == null ? "" : " (" + e.getMessage() + ")"));
                        }
                    }
                }, null);
    }

    private void nebula() {
        nebulaBox = new CheckBox(this);
        nebulaBox.setText("\"Hey Yıldız\" arka planda dinleme");
        nebulaBox.setTextColor(theme.text);
        nebulaBox.setChecked(prefs.getBoolean("nebula", false));
        nebulaBox.setOnCheckedChangeListener(new CompoundButton.OnCheckedChangeListener() {
            public void onCheckedChanged(CompoundButton b, boolean on) {
                prefs.edit().putBoolean("nebula", on).apply();
                if (!on) { WakeService.stop(SettingsActivity.this); return; }
                java.util.List<String> ask = new java.util.ArrayList<String>();
                if (checkSelfPermission("android.permission.RECORD_AUDIO") != android.content.pm.PackageManager.PERMISSION_GRANTED)
                    ask.add("android.permission.RECORD_AUDIO");
                if (android.os.Build.VERSION.SDK_INT >= 33
                        && checkSelfPermission("android.permission.POST_NOTIFICATIONS") != android.content.pm.PackageManager.PERMISSION_GRANTED)
                    ask.add("android.permission.POST_NOTIFICATIONS");
                if (ask.isEmpty()) WakeService.start(SettingsActivity.this);
                else requestPermissions(ask.toArray(new String[0]), 9);
            }
        });
        section.addView(nebulaBox);
    }

    @Override public void onRequestPermissionsResult(int code, String[] names, int[] results) {
        super.onRequestPermissionsResult(code, names, results);
        if (code != 9 || nebulaBox == null) return;
        if (checkSelfPermission("android.permission.RECORD_AUDIO") != android.content.pm.PackageManager.PERMISSION_GRANTED) {
            nebulaBox.setChecked(false);
            toast("Mikrofon izni olmadan dinlenemez.");
        } else WakeService.start(this);
    }

    private void mail() {
        final CheckBox box = new CheckBox(this);
        box.setText("Gmail özeti (bildirimlerden gönderen ve konu)");
        box.setTextColor(theme.text);
        box.setChecked(MailListener.enabled(this));
        box.setOnCheckedChangeListener(new CompoundButton.OnCheckedChangeListener() {
            public void onCheckedChanged(CompoundButton b, boolean on) {
                prefs.edit().putBoolean("eposta", on).apply();
                if (!on || MailListener.allowed(SettingsActivity.this)) return;
                new AlertDialog.Builder(SettingsActivity.this).setTitle("Bildirim erişimi")
                        .setMessage("Bu izin teknik olarak telefondaki tüm bildirimleri gösterir. NEXUS AI yalnızca Gmail bildirimlerinin "
                                + "gönderen ve konusunu, siz özet istediğinizde okur; saklamaz ve göndermez. Açılan listede NEXUS AI'ı açın.\n\n"
                                + "Android \"kısıtlanmış ayar\" derse: Ayarlar > Uygulamalar > NEXUS AI > sağ üstteki menü > Kısıtlanmış ayarlara izin ver.")
                        .setPositiveButton("Ayarı aç", new DialogInterface.OnClickListener() {
                            public void onClick(DialogInterface d, int w) {
                                try { startActivity(new Intent("android.settings.ACTION_NOTIFICATION_LISTENER_SETTINGS")); }
                                catch (Exception e) { toast("Ayar açılamadı."); }
                            }
                        }).setNegativeButton("Vazgeç", new DialogInterface.OnClickListener() {
                            public void onClick(DialogInterface d, int w) { box.setChecked(false); }
                        }).show();
            }
        });
        section.addView(box);
    }

    private void confirm(String message, final Runnable yes) {
        new AlertDialog.Builder(this).setMessage(message).setPositiveButton("Sil", new DialogInterface.OnClickListener() {
            public void onClick(DialogInterface d, int w) { yes.run(); }
        }).setNegativeButton("Vazgeç", null).show();
    }

    private void toast(String s) { Toast.makeText(this, s, Toast.LENGTH_SHORT).show(); }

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
