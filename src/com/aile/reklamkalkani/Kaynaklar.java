package com.aile.reklamkalkani;

/** Seçilebilir hazır filtre listeleri (AdGuard HostlistsRegistry ve StevenBlack). Adresler yalnızca https. */
final class Kaynaklar {
    private static final String KAYIT = "https://adguardteam.github.io/HostlistsRegistry/assets/";

    static final class Kaynak {
        final String ad;
        final String aciklama;
        final String adres;

        Kaynak(String ad, String aciklama, String adres) {
            this.ad = ad;
            this.aciklama = aciklama;
            this.adres = adres;
        }

        String etiket() {
            return ad + " — " + aciklama;
        }
    }

    // Sayılar yaklaşık alan adı adedidir; büyük liste daha çok bellek kullanır.
    static final Kaynak[] KATALOG = {
        new Kaynak("AdGuard DNS filtresi", "genel, ~195 bin", KAYIT + "filter_1.txt"),
        new Kaynak("StevenBlack", "genel, ~82 bin",
            "https://raw.githubusercontent.com/StevenBlack/hosts/master/hosts"),
        new Kaynak("HaGeZi Pro", "genel, geniş, ~239 bin", KAYIT + "filter_48.txt"),
        new Kaynak("OISD Small", "genel, az yanlış engel, ~63 bin", KAYIT + "filter_5.txt"),
        new Kaynak("1Hosts Lite", "genel, ~102 bin", KAYIT + "filter_24.txt"),
        new Kaynak("Peter Lowe", "reklam sunucuları, ~3,5 bin", KAYIT + "filter_3.txt"),
        new Kaynak("Dan Pollock", "genel, ~13 bin", KAYIT + "filter_4.txt"),
        new Kaynak("Türk reklam listesi (turk-adlist)", "Türkiye, ~1,2 bin", KAYIT + "filter_26.txt"),
        new Kaynak("Turkish Ad Hosts", "Türkiye, ~2 bin", KAYIT + "filter_40.txt"),
        new Kaynak("URLHaus", "zararlı siteler, ~2 bin", KAYIT + "filter_11.txt"),
        new Kaynak("Phishing Army", "oltalama, büyük ~147 bin", KAYIT + "filter_18.txt"),
        new Kaynak("Stalkerware", "gözetleme yazılımları, ~1 bin", KAYIT + "filter_31.txt"),
        new Kaynak("Akıllı TV", "TV takipçileri, küçük", KAYIT + "filter_7.txt"),
        new Kaynak("Samsung takipçileri", "cihaz, küçük", KAYIT + "filter_61.txt"),
        new Kaynak("Xiaomi takipçileri", "cihaz, küçük", KAYIT + "filter_60.txt"),
    };

    private Kaynaklar() {
    }

    /** Katalogdaki bir adresin metinde (satır olarak) geçip geçmediği. */
    static boolean secili(String adresMetni, Kaynak kaynak) {
        for (String satir : adresMetni.split("\\s+")) {
            if (satir.equals(kaynak.adres)) {
                return true;
            }
        }
        return false;
    }

    /** Katalog dışı (kullanıcının elle eklediği) adresleri korur, seçili katalog adreslerini ekler. */
    static String adresMetniKur(String eskiMetin, boolean[] secili) {
        StringBuilder yeni = new StringBuilder();
        for (String satir : eskiMetin.split("\\s+")) {
            if (!satir.isEmpty() && !katalogdaVar(satir)) {
                yeni.append(satir).append('\n');
            }
        }
        for (int i = 0; i < KATALOG.length; i++) {
            if (secili[i]) {
                yeni.append(KATALOG[i].adres).append('\n');
            }
        }
        return yeni.toString().trim();
    }

    private static boolean katalogdaVar(String adres) {
        for (Kaynak kaynak : KATALOG) {
            if (kaynak.adres.equals(adres)) {
                return true;
            }
        }
        return false;
    }
}
