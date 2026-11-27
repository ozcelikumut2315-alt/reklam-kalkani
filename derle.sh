#!/bin/bash
# Reklam Kalkani: testleri çalıştırır, Gradle olmadan APK derler ve debug anahtarıyla imzalar.
set -e
cd "$(dirname "$0")"
SDK="/c/Users/Monster/AppData/Local/Android/Sdk"
BT="$SDK/build-tools/36.0.0"
JAR="$SDK/platforms/android-37.0/android.jar"
JDK="/c/Program Files/Android/Android Studio/jbr/bin"
ANAHTAR="$HOME/.android/debug.keystore"
OUT=build
export JAVA_HOME="C:\Program Files\Android\Android Studio\jbr"
export PATH="$JDK:$PATH"
rm -rf $OUT; mkdir -p $OUT/res $OUT/classes $OUT/dex $OUT/test

# 1) Saf mantık testleri (Android'siz)
SAF=src/com/aile/reklamkalkani
"$JDK/javac.exe" -encoding UTF-8 -d $OUT/test $SAF/DnsPaketi.java $SAF/UdpPaketi.java \
    $SAF/HostsAyristirici.java $SAF/AlanKumesi.java $SAF/Kaynaklar.java test/TestCalistir.java
"$JDK/java.exe" -Dfile.encoding=UTF-8 -cp $OUT/test com.aile.reklamkalkani.TestCalistir

# 2) APK
"$BT/aapt2.exe" compile --dir res -o $OUT/res/res.zip
"$BT/aapt2.exe" link -I "$JAR" --manifest AndroidManifest.xml -o $OUT/ham.apk \
    --java $OUT/gen $OUT/res/res.zip --auto-add-overlay
"$JDK/javac.exe" -source 8 -target 8 -bootclasspath "$JAR" -encoding UTF-8 -nowarn \
    -Xlint:-options -d $OUT/classes $(find src $OUT/gen -name '*.java')
"$BT/d8.bat" --release --min-api 26 --lib "$JAR" --output $OUT/dex $(find $OUT/classes -name '*.class')
cp $OUT/ham.apk $OUT/dexli.apk
"$JDK/jar.exe" --update --no-manifest --file $OUT/dexli.apk -C $OUT/dex classes.dex
"$BT/zipalign.exe" -f -p 4 $OUT/dexli.apk $OUT/hizali.apk
"$BT/apksigner.bat" sign --ks "$ANAHTAR" --ks-pass pass:android --key-pass pass:android \
    --out ReklamKalkani.apk $OUT/hizali.apk
"$BT/apksigner.bat" verify ReklamKalkani.apk && echo "TAMAM: ReklamKalkani.apk"
