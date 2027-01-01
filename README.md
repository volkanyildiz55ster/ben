# Yıldız Asistan

Türkçe sesli Android asistanı. Kurucu: Volkan Yıldız.

- İndir: `YildizAsistan.apk`
- Güncelleme: `version.json` (uygulama açılışta bunu kontrol eder)

Yeni sürüm: `AndroidManifest.xml` içinde sürümü artırın, derleyin, APK'yı ve `version.json` dosyasını birlikte güncelleyin.
Derleme için kendi `yildiz.keystore` dosyanız ve `KS_PASS` gerekir. **Anahtarı depoya koymayın.**

## Serbest cümleyle komut

Komutu önce `Brain.java` içindeki sabit kalıplar çözer. Kalıba uymayan cümle, API anahtarı varsa Gemini'ye `Actions.java`
içindeki eylem listesiyle gider; Gemini ya yanıt verir ya da bir eylem seçer. Parametreler `Actions.resolve` içinde denetlenir,
eylemi `MainActivity` çalıştırır ve sonuç Gemini'ye geri gönderilmez.

Yeni eylem eklemek için: `Actions.tools` içinde bildirin, `Actions.fill` içinde çözün. Geri alınamıyorsa `confirm` alanını doldurun;
kullanıcı onaylamadan çalışmaz. Testler: `sh run-tests.sh` (Debian/Ubuntu: `apt install libandroid-json-org-java`).

## Ana ekran teması: Robot

Varsayılan görünüm `FxSkin.ARMOR`; eski temalara Ayarlar > Görünüm > Ana ekran teması bölümünden dönülür. Yerleşim `StageLayout.armor`,
sahne `ArmorScene`, paneller `ArmorPanels` içindedir. Robot görseli `tasarim/robot.py` (Blender) ile çizilir, `tasarim/parilti.py` ile
`res/drawable-nodpi/robot.webp` dosyasına yazılır.
