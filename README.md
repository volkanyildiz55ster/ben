# NEXUS AI (Yıldız Asistan)

Türkçe sesli Android asistanı. Kurucu: Volkan Yıldız.

- İndir: `YildizAsistan.apk`
- Güncelleme: `version.json` (uygulama açılışta bunu kontrol eder)

Yeni sürüm: `AndroidManifest.xml` içinde sürümü artırın, derleyin, APK'yı ve `version.json` dosyasını birlikte güncelleyin.
Derleme için kendi `yildiz.keystore` dosyanız ve `KS_PASS` gerekir. **Anahtarı depoya koymayın.**

## Arayüz

Ana ekran `MainActivity.build()` içinde kurulur: `NexusShell` üç bölümü (sol menü `NexusSidebar`, orta alan `NexusStage`, sağ panel
`NexusInfo`) ekran genişliğine göre dizer. 600 dp altında yan bölümler üstten açılır, 1000 dp ve üstünde üçü birden görünür.
Orta alanın dört görünümü vardır: karşılama, sohbet, ses ve keşfet. Karşılamada robot sahnesi (`RobotScene`, `assets/robot-sahne.webp`)
ve `NexusHome` kartları yer alır; robot Ayarlar > Görünüm'den kapatılınca yerine küre gelir. Küre (`OrbView`) ve arka plan kodla çizilir; kürenin beş hâli
(bekleme, dinleme, düşünme, konuşma, hata) `FxState` üzerinden uygulamanın gerçek durumuna bağlıdır. Renkler `FxSkin` ve `Theme`,
ortak yazı, düğme ve kartlar `Nexus` sınıfındadır. Yazı tipi Rubik'tir (SIL OFL, `assets/rubik-OFL.txt`).

## Serbest cümleyle komut

Komutu önce `Brain.java` içindeki sabit kalıplar çözer. Kalıba uymayan cümle, API anahtarı varsa Gemini'ye `Actions.java`
içindeki eylem listesiyle gider; Gemini ya yanıt verir ya da bir eylem seçer. Parametreler `Actions.resolve` içinde denetlenir,
eylemi `MainActivity` çalıştırır ve sonuç Gemini'ye geri gönderilmez.

Yeni eylem eklemek için: `Actions.tools` içinde bildirin, `Actions.fill` içinde çözün. Geri alınamıyorsa `confirm` alanını doldurun;
kullanıcı onaylamadan çalışmaz. Testler: `sh run-tests.sh` (Debian/Ubuntu: `apt install libandroid-json-org-java`).
