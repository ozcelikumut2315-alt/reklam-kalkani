package com.aile.reklamkalkani;

import java.io.BufferedReader;
import java.io.IOException;
import java.util.regex.Pattern;

/** Hosts / AdGuard / düz alan adı listelerini ayrıştırır ve alan adı eşleştirir. Android'e bağımlı değildir. */
final class HostsAyristirici {
    private static final int EN_FAZLA_ALAN_ADI = 2_000_000;
    private static final String ADBLOCK_ONEKI = "||";
    static final String ISTISNA_ONEKI = "@@";
    private static final String ONEMLI_DEGISTIRICI = "$important";
    private static final Pattern BOSLUK = Pattern.compile("\\s+");
    private static final String[] YOK_SAYILAN = {
        "localhost", "localhost.localdomain", "local", "broadcasthost",
        "ip6-localhost", "ip6-loopback", "ip6-localnet", "ip6-mcastprefix",
        "ip6-allnodes", "ip6-allrouters", "ip6-allhosts", "0.0.0.0"
    };

    private HostsAyristirici() {
    }

    /** Okuyucudaki alan adlarını kümeye ekler (sonlandir() çağıran sorumludur); kabul edilen kural sayısını döndürür. */
    static int oku(BufferedReader okuyucu, AlanKumesi hedef) throws IOException {
        int eklenen = 0;
        String satir = okuyucu.readLine();
        while (satir != null && hedef.boyut() < EN_FAZLA_ALAN_ADI) {
            eklenen += satirdanEkle(satir, hedef);
            satir = okuyucu.readLine();
        }
        return eklenen;
    }

    static int satirdanEkle(String satir, AlanKumesi hedef) {
        int yorum = satir.indexOf('#');
        String temiz = (yorum >= 0 ? satir.substring(0, yorum) : satir).trim();
        if (temiz.isEmpty() || temiz.startsWith("!")) {
            return 0;
        }
        if (temiz.startsWith(ISTISNA_ONEKI)) {
            return istisnaEkle(temiz.substring(ISTISNA_ONEKI.length()), hedef);
        }
        if (temiz.startsWith(ADBLOCK_ONEKI)) {
            return adblockSatiriEkle(temiz, "", hedef);
        }
        if (temiz.startsWith("/") || temiz.startsWith("|")) {
            return 0; // regex ve desteklenmeyen kural biçimleri
        }
        String[] parcalar = BOSLUK.split(temiz);
        int baslangic = ipMi(parcalar[0]) ? 1 : 0;
        int eklenen = 0;
        for (int i = baslangic; i < parcalar.length; i++) {
            String ad = parcalar[i].toLowerCase();
            if (alanAdiGecerli(ad)) {
                hedef.ekle(ad);
                eklenen++;
            }
        }
        return eklenen;
    }

    /** İstisna kuralı: AdGuard "@@||alan^" ya da düz "@@alan". Kümede "@@alan" olarak özetlenir. */
    private static int istisnaEkle(String kural, AlanKumesi hedef) {
        if (kural.startsWith(ADBLOCK_ONEKI)) {
            return adblockSatiriEkle(kural, ISTISNA_ONEKI, hedef);
        }
        String ad = kural.toLowerCase();
        if (!alanAdiGecerli(ad)) {
            return 0;
        }
        hedef.ekle(ISTISNA_ONEKI + ad);
        return 1;
    }

    /**
     * AdGuard DNS biçimi "||alan.adi^". Yalnızca $important değiştiricisi kabul edilir; $client, $dnsrewrite gibi
     * kapsamı daraltan/değiştiren kurallar yanlış engel ya da istisna doğurmasın diye atlanır.
     */
    private static int adblockSatiriEkle(String satir, String onek, AlanKumesi hedef) {
        int bitis = satir.indexOf('^');
        if (bitis < 0) {
            return 0;
        }
        String degistirici = satir.substring(bitis + 1);
        if (!degistirici.isEmpty() && !degistirici.equals(ONEMLI_DEGISTIRICI)) {
            return 0;
        }
        String ad = satir.substring(ADBLOCK_ONEKI.length(), bitis).toLowerCase();
        if (!alanAdiGecerli(ad)) {
            return 0;
        }
        hedef.ekle(onek + ad);
        return 1;
    }

    /** Alan adı (ya da üst alanı) istisnada değilse ve alan adı/üst alanı listede ise true. */
    static boolean engelli(AlanKumesi liste, String alanAdi) {
        return !eslesir(liste, ISTISNA_ONEKI, alanAdi) && eslesir(liste, "", alanAdi);
    }

    /** Alan adını ve üst alanlarını (en az 2 etiket kalana dek) önekle kümede arar. */
    private static boolean eslesir(AlanKumesi liste, String onek, String alanAdi) {
        String aday = alanAdi;
        while (true) {
            if (liste.icerir(onek + aday)) {
                return true;
            }
            int nokta = aday.indexOf('.');
            if (nokta < 0 || aday.indexOf('.', nokta + 1) < 0) {
                return false;
            }
            aday = aday.substring(nokta + 1);
        }
    }

    private static boolean ipMi(String s) {
        return s.indexOf(':') >= 0 || karakterlerGecerli(s, "0123456789.");
    }

    private static boolean alanAdiGecerli(String ad) {
        for (String yok : YOK_SAYILAN) {
            if (yok.equals(ad)) {
                return false;
            }
        }
        return ad.indexOf('.') > 0 && karakterlerGecerli(ad, "abcdefghijklmnopqrstuvwxyz0123456789._-");
    }

    // Regex yerine elle denetim: yüz binlerce satırlık listede çok daha hızlı.
    private static boolean karakterlerGecerli(String s, String izinli) {
        for (int i = 0; i < s.length(); i++) {
            if (izinli.indexOf(s.charAt(i)) < 0) {
                return false;
            }
        }
        return true;
    }
}
