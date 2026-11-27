package com.aile.reklamkalkani;

import android.content.Context;
import java.io.File;
import java.io.FileInputStream;
import java.io.IOException;

/** Bellekteki engel listesi; diskteki ikili özet dosyasından yüklenir, güncellemede atomik olarak değiştirilir. */
final class EngelListesi {
    private static final String DOSYA_ADI = "engel.bin";

    private static volatile AlanKumesi liste = new AlanKumesi();

    private EngelListesi() {
    }

    static File dosya(Context c) {
        return new File(c.getFilesDir(), DOSYA_ADI);
    }

    static void diskten(Context c) throws IOException {
        File f = dosya(c);
        if (!f.exists()) {
            return;
        }
        try (FileInputStream giris = new FileInputStream(f)) {
            liste = AlanKumesi.oku(giris, f.length());
        }
    }

    static void degistir(AlanKumesi yeni) {
        liste = yeni;
    }

    static boolean engelli(String alanAdi) {
        return HostsAyristirici.engelli(liste, alanAdi);
    }
}
