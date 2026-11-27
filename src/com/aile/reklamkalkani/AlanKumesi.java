package com.aile.reklamkalkani;

import java.io.DataInputStream;
import java.io.DataOutputStream;
import java.io.EOFException;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.io.BufferedInputStream;
import java.io.BufferedOutputStream;
import java.util.Arrays;

/**
 * Alan adı kümesi; her ad 64-bit özet olarak sıralı bir long[] içinde tutulur (ad başına 8 bayt).
 * HashSet<String>'e göre onlarca kat az bellek kullanır. 64 bitte 300 bin adet için yanlış eşleşme
 * olasılığı ~1e-9 olduğundan pratikte yok sayılır. Android'e bağımlı değildir.
 */
final class AlanKumesi {
    private static final int BASLANGIC_KAPASITESI = 1 << 16;
    private static final long FNV_BASLANGIC = 0xcbf29ce484222325L;
    private static final long FNV_CARPAN = 0x100000001b3L;

    private long[] veri = new long[BASLANGIC_KAPASITESI];
    private int boyut = 0;

    static long ozet(String ad) {
        long h = FNV_BASLANGIC;
        for (int i = 0; i < ad.length(); i++) {
            h ^= ad.charAt(i);
            h *= FNV_CARPAN;
        }
        return h;
    }

    /** Sıralama öncesi eklemeler; yinelenenler sonlandir() ile temizlenir. */
    void ekle(String ad) {
        if (boyut == veri.length) {
            veri = Arrays.copyOf(veri, veri.length * 2);
        }
        veri[boyut++] = ozet(ad);
    }

    /** Ekleme bittikten sonra bir kez çağrılır: sıralar, yinelenenleri atar, fazla belleği bırakır. */
    void sonlandir() {
        Arrays.sort(veri, 0, boyut);
        int yeniBoyut = 0;
        for (int i = 0; i < boyut; i++) {
            if (i == 0 || veri[i] != veri[i - 1]) {
                veri[yeniBoyut++] = veri[i];
            }
        }
        boyut = yeniBoyut;
        veri = Arrays.copyOf(veri, boyut);
    }

    int boyut() {
        return boyut;
    }

    /** Yalnızca sonlandir() sonrası geçerlidir. */
    boolean icerir(String ad) {
        return Arrays.binarySearch(veri, 0, boyut, ozet(ad)) >= 0;
    }

    void yaz(OutputStream cikis) throws IOException {
        DataOutputStream yazici = new DataOutputStream(new BufferedOutputStream(cikis));
        for (int i = 0; i < boyut; i++) {
            yazici.writeLong(veri[i]);
        }
        yazici.flush();
    }

    /** yaz() ile yazılmış, zaten sıralı ve yinelenmesiz içeriği okur. */
    static AlanKumesi oku(InputStream giris, long baytSayisi) throws IOException {
        AlanKumesi kume = new AlanKumesi();
        int adet = (int) (baytSayisi / Long.BYTES);
        kume.veri = new long[adet];
        DataInputStream okuyucu = new DataInputStream(new BufferedInputStream(giris));
        try {
            for (int i = 0; i < adet; i++) {
                kume.veri[i] = okuyucu.readLong();
            }
        } catch (EOFException e) {
            throw new IOException("Liste dosyası bozuk", e);
        }
        kume.boyut = adet;
        return kume;
    }
}
