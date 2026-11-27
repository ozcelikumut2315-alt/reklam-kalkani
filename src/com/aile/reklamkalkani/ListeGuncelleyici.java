package com.aile.reklamkalkani;

import android.content.Context;
import java.io.BufferedReader;
import java.io.File;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.InputStreamReader;
import java.net.HttpURLConnection;
import java.net.URL;
import java.nio.charset.StandardCharsets;

/** Liste adreslerini indirip birleştirir. Ağ işi içerir: ana iş parçacığından çağrılmamalı. */
final class ListeGuncelleyici {
    private static final int ZAMAN_ASIMI_MS = 20_000;
    private static final String HTTPS = "https://";

    private ListeGuncelleyici() {
    }

    /** Başarılıysa engellenen alan adı sayısını döndürür; hata olursa eski liste korunur. */
    static synchronized int guncelle(Context c) throws IOException {
        String[] adresler = Ayarlar.adresler(c).split("\\s+");
        AlanKumesi yeni = new AlanKumesi();
        int gecerliAdres = 0;
        for (String adres : adresler) {
            if (adres.isEmpty()) {
                continue;
            }
            if (!adres.startsWith(HTTPS)) {
                throw new IOException("Yalnızca https:// adresleri desteklenir: " + adres);
            }
            indir(adres, yeni);
            gecerliAdres++;
        }
        yeni.sonlandir();
        if (gecerliAdres == 0 || yeni.boyut() == 0) {
            throw new IOException("Listeden hiç alan adı okunamadı");
        }
        diskeYaz(c, yeni);
        EngelListesi.degistir(yeni);
        Ayarlar.guncellemeKaydet(c, yeni.boyut());
        return yeni.boyut();
    }

    private static void indir(String adres, AlanKumesi hedef) throws IOException {
        HttpURLConnection baglanti = (HttpURLConnection) new URL(adres).openConnection();
        baglanti.setConnectTimeout(ZAMAN_ASIMI_MS);
        baglanti.setReadTimeout(ZAMAN_ASIMI_MS);
        try {
            int kod = baglanti.getResponseCode();
            if (kod != HttpURLConnection.HTTP_OK) {
                throw new IOException("Sunucu hatası " + kod + ": " + adres);
            }
            try (BufferedReader okuyucu = new BufferedReader(
                    new InputStreamReader(baglanti.getInputStream(), StandardCharsets.UTF_8))) {
                HostsAyristirici.oku(okuyucu, hedef);
            }
        } finally {
            baglanti.disconnect();
        }
    }

    /** Önce geçici dosyaya yazıp yeniden adlandırır; yarım kalan indirme listeyi bozmaz. */
    private static void diskeYaz(Context c, AlanKumesi alanlar) throws IOException {
        File hedef = EngelListesi.dosya(c);
        File gecici = new File(hedef.getPath() + ".tmp");
        try (FileOutputStream cikis = new FileOutputStream(gecici)) {
            alanlar.yaz(cikis);
        }
        if (!gecici.renameTo(hedef)) {
            throw new IOException("Liste dosyası yazılamadı");
        }
    }
}
