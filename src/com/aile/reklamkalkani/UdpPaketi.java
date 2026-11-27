package com.aile.reklamkalkani;

/** Tünelden gelen IPv4/UDP paketlerini çözer ve yanıt paketi kurar. Android'e bağımlı değildir. */
final class UdpPaketi {
    static final int DNS_PORTU = 53;
    private static final int PROTOKOL_UDP = 17;
    private static final int UDP_BASLIK_UZUNLUGU = 8;
    private static final int VARSAYILAN_TTL = 64;

    private UdpPaketi() {
    }

    /** Paket, hedefi verilen IP'nin 53. portuna giden IPv4/UDP ise IP başlık uzunluğunu, değilse -1 döndürür. */
    static int dnsSorgusuBaslikUzunlugu(byte[] p, int uzunluk, byte[] hedefIp) {
        if (uzunluk < 20 || (p[0] >> 4) != 4) {
            return -1;
        }
        int ihl = (p[0] & 0x0f) * 4;
        if (ihl < 20 || uzunluk < ihl + UDP_BASLIK_UZUNLUGU || (p[9] & 0xff) != PROTOKOL_UDP) {
            return -1;
        }
        for (int i = 0; i < 4; i++) {
            if (p[16 + i] != hedefIp[i]) {
                return -1;
            }
        }
        int hedefPort = ((p[ihl + 2] & 0xff) << 8) | (p[ihl + 3] & 0xff);
        return hedefPort == DNS_PORTU ? ihl : -1;
    }

    /** UDP yükünün (DNS verisi) uzunluğu; paket boyuyla sınırlanır. */
    static int yukUzunlugu(byte[] p, int uzunluk, int ihl) {
        int udpUzunlugu = ((p[ihl + 4] & 0xff) << 8) | (p[ihl + 5] & 0xff);
        int yuk = udpUzunlugu - UDP_BASLIK_UZUNLUGU;
        return Math.max(0, Math.min(yuk, uzunluk - ihl - UDP_BASLIK_UZUNLUGU));
    }

    /** İstek paketinin adres ve portlarını ters çevirip verilen DNS yükünü içeren yanıt paketi kurar. */
    static byte[] yanit(byte[] istek, int ihl, byte[] yuk, int yukUzunlugu) {
        int toplam = ihl + UDP_BASLIK_UZUNLUGU + yukUzunlugu;
        byte[] r = new byte[toplam];
        System.arraycopy(istek, 0, r, 0, ihl);
        r[2] = (byte) (toplam >> 8);
        r[3] = (byte) toplam;
        r[6] = 0;
        r[7] = 0;
        r[8] = (byte) VARSAYILAN_TTL;
        System.arraycopy(istek, 16, r, 12, 4); // yeni kaynak = eski hedef
        System.arraycopy(istek, 12, r, 16, 4); // yeni hedef = eski kaynak
        r[10] = 0;
        r[11] = 0;
        int saglama = ipSaglama(r, ihl);
        r[10] = (byte) (saglama >> 8);
        r[11] = (byte) saglama;

        r[ihl] = 0;
        r[ihl + 1] = (byte) DNS_PORTU;
        r[ihl + 2] = istek[ihl];
        r[ihl + 3] = istek[ihl + 1];
        int udpUzunlugu = UDP_BASLIK_UZUNLUGU + yukUzunlugu;
        r[ihl + 4] = (byte) (udpUzunlugu >> 8);
        r[ihl + 5] = (byte) udpUzunlugu;
        r[ihl + 6] = 0; // IPv4'te UDP sağlaması 0 olabilir
        r[ihl + 7] = 0;
        System.arraycopy(yuk, 0, r, ihl + UDP_BASLIK_UZUNLUGU, yukUzunlugu);
        return r;
    }

    static int ipSaglama(byte[] p, int ihl) {
        int toplam = 0;
        for (int i = 0; i < ihl; i += 2) {
            toplam += ((p[i] & 0xff) << 8) | (p[i + 1] & 0xff);
        }
        while ((toplam >> 16) != 0) {
            toplam = (toplam & 0xffff) + (toplam >> 16);
        }
        return ~toplam & 0xffff;
    }
}
