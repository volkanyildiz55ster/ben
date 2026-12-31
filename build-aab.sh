#!/bin/sh
# Google Play paketi (AAB). Kullanım: KS_PASS=... BUNDLETOOL=/yol/bundletool.jar sh build-aab.sh
# Önce build.sh çalıştırılmalıdır (classes.dex).
set -e
SDK=/usr/lib/android-sdk/platforms/android-23/android.jar
B=build/aab; rm -rf $B; mkdir -p $B/module/manifest $B/module/dex
aapt2 compile --dir res -o $B/res.zip
aapt2 link --proto-format -o $B/proto.apk -I $SDK --manifest AndroidManifest.xml -A assets $B/res.zip
(cd $B && unzip -q proto.apk -d proto)
cp $B/proto/AndroidManifest.xml $B/module/manifest/
cp -r $B/proto/res $B/proto/assets $B/proto/resources.pb $B/module/
cp build/classes.dex $B/module/dex/
(cd $B/module && zip -qr ../base.zip .)
java -jar "$BUNDLETOOL" build-bundle --modules=$B/base.zip --output=build/YildizAsistan.aab
jarsigner -keystore yildiz.keystore -storepass:env KS_PASS -sigalg SHA256withRSA -digestalg SHA-256 build/YildizAsistan.aab yildiz >/dev/null
