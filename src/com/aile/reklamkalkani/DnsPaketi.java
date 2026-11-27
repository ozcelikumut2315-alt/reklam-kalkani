package com.aile.reklamkalkani;

/** DNS sorgusunu çözümler ve engelleme yanıtı üretir. Android'e bağımlı değildir (test edilebilir). */
final class DnsPaketi {
    private static final int BASLIK_UZUNLUGU = 12;
    private static final int SORGU_SONU_BAYT = 4; // QTYPE + QCLASS
    private static final int ETIKET_ISARETCI_MASKESI = 0xC0;
    private static final int NXDOMAIN_YANIT_BAYRAKLARI = 0x8183; // QR, RD, RA, NXDOMAIN

    private DnsPaketi() {
    }

    /** Tek soruluk bir sorgunun alan adını küçük harfle döndürür; geçersizse null. */
    static String sorguAdi(byte[] veri, int bas, int uzunluk) {
        if (uzunluk < BASLIK_UZUNLUGU + 1) {
            return null;
        }
        boolean yanitMi = (veri[bas + 2] & 0x80) != 0;
        int soruSayisi = ((veri[bas + 4] & 0xff) << 8) | (veri[bas + 5] & 0xff);
        if (yanitMi || soruSayisi != 1) {
            return null;
        }
        StringBuilder ad = new StringBuilder();
        int konum = bas + BASLIK_UZUNLUGU;
        int son = bas + uzunluk;
        while (konum < son) {
            int etiketUzunlugu = veri[konum] & 0xff;
            if (etiketUzunlugu == 0) {
                return ad.length() == 0 ? null : ad.toString();
            }
            if ((etiketUzunlugu & ETIKET_ISARETCI_MASKESI) != 0 || konum + 1 + etiketUzunlugu >= son) {
                return null;
            }
            if (ad.length() > 0) {
                ad.append('.');
            }
            for (int i = 1; i <= etiketUzunlugu; i++) {
                ad.append(Character.toLowerCase((char) (veri[konum + i] & 0xff)));
            }
            konum += 1 + etiketUzunlugu;
        }
        return null;
    }

    /** Sorunun (QTYPE/QCLASS dahil) bitiş uzunluğu; çözümlenemezse -1. */
    static int sorguUzunlugu(byte[] veri, int bas, int uzunluk) {
        int konum = bas + BASLIK_UZUNLUGU;
        int son = bas + uzunluk;
        while (konum < son) {
            int etiketUzunlugu = veri[konum] & 0xff;
            if (etiketUzunlugu == 0) {
                int bitis = konum + 1 + SORGU_SONU_BAYT;
                return bitis <= son ? bitis - bas : -1;
            }
            konum += 1 + etiketUzunlugu;
        }
        return -1;
    }

    /** Sorguyu NXDOMAIN yanıtına çevirir (yalnızca soru bölümü kalır). */
    static byte[] engelYaniti(byte[] veri, int bas, int uzunluk) {
        int sorguUz = sorguUzunlugu(veri, bas, uzunluk);
        if (sorguUz < 0) {
            return null;
        }
        byte[] yanit = new byte[sorguUz];
        System.arraycopy(veri, bas, yanit, 0, sorguUz);
        yanit[2] = (byte) (NXDOMAIN_YANIT_BAYRAKLARI >> 8);
        yanit[3] = (byte) NXDOMAIN_YANIT_BAYRAKLARI;
        for (int i = 6; i < BASLIK_UZUNLUGU; i++) {
            yanit[i] = 0; // ANCOUNT, NSCOUNT, ARCOUNT
        }
        return yanit;
    }
}
