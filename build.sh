#!/bin/sh
# Kullanım: KS_PASS=... sh build.sh  (imza anahtarı yildiz.keystore)
set -e
SDK=/usr/lib/android-sdk/platforms/android-23/android.jar
# foregroundServiceType android-23'te yok: kaynak/manifest için Android 11+ çerçeve kaynakları gerekir
# (Debian/Ubuntu: apt install android-framework-res; ya da RES_JAR=platforms/android-34/android.jar)
RES_JAR=${RES_JAR:-/usr/share/android-framework-res/framework-res.apk}
[ -f "$RES_JAR" ] || { echo "RES_JAR bulunamadı: $RES_JAR" >&2; exit 1; }
rm -rf build; mkdir -p build/classes
mkdir -p build/gen
aapt package -f -m -J build/gen -M AndroidManifest.xml -S res -I "$RES_JAR"
javac -encoding utf-8 --release 8 -cp $SDK -d build/classes src/com/volkanyildiz/asistan/*.java build/gen/com/volkanyildiz/asistan/R.java
dalvik-exchange --dex --min-sdk-version=26 --output=build/classes.dex build/classes
aapt package -f -M AndroidManifest.xml -S res -A assets -I "$RES_JAR" -F build/unsigned.apk
(cd build && aapt add unsigned.apk classes.dex >/dev/null)
zipalign -f -p 4 build/unsigned.apk build/aligned.apk
apksigner sign --ks yildiz.keystore --ks-pass env:KS_PASS --out build/YildizAsistan.apk build/aligned.apk
