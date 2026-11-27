# Reklam Kalkanı

Hafif, root gerektirmeyen DNS tabanlı reklam/izleyici engelleyici (Android 8+).

- Yerel VPN yalnızca DNS sorgularını yakalar; diğer trafik tünele girmez, pil ve işlemci yükü düşüktür.
- AdGuard DNS filtresi, StevenBlack, HaGeZi, OISD, Türkçe listeler vb. hazır kaynaklardan seçilebilir; kendi https liste adresini de ekleyebilirsin. AdGuard `||alan^` ve `@@` istisna kuralları desteklenir.
- Listeler seçtiğin sıklıkta (her gün / 3 günde bir / haftada bir, yalnızca Wi-Fi) otomatik güncellenir. Açılışta otomatik başlar.
- Engel listesi alan adı başına 64-bit özet olarak tutulur (~600 bin alan adı için ~5 MB).

## İndir
[Son sürüm (APK)](https://github.com/ozcelikumut2315-alt/reklam-kalkani/releases/latest/download/ReklamKalkani.apk) — "Bilinmeyen kaynaklardan kur" iznini vermen gerekir. APK debug anahtarıyla imzalıdır (kişisel kullanım).

## Sınırlar
- Telefonda "Özel DNS" açıksa DNS tünele uğramaz; kapatılmalı.
- DNS ile engelleme, reklamı ana içerikle aynı alan adından sunan uygulamalarda işe yaramaz.
- Derleme: `bash derle.sh` (Gradle yok; Android SDK build-tools + JDK gerekir, yolları betikte).

