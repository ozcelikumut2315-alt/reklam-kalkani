package com.aile.reklamkalkani;

import android.content.Context;
import android.content.SharedPreferences;

/** Kalıcı ayarlar: koruma açık mı, liste adresleri, son güncelleme. */
final class Ayarlar {
    static final String VARSAYILAN_LISTE = "https://adguardteam.github.io/HostlistsRegistry/assets/filter_1.txt\n"
        +"https://raw.githubusercontent.com/StevenBlack/hosts/master/hosts";

    private static final String DOSYA = "ayarlar";
    private static final String ANAHTAR_AKTIF = "aktif";
    private static final String ANAHTAR_ADRESLER = "adresler";
    private static final String ANAHTAR_SON_GUNCELLEME = "son_guncelleme";
    private static final String ANAHTAR_ALAN_SAYISI = "alan_sayisi";
    private static final String ANAHTAR_OTOMATIK_BASLAT = "otomatik_baslat";
    private static final String ANAHTAR_GUNCELLEME_GUNU = "guncelleme_gunu";
    private static final int VARSAYILAN_GUNCELLEME_GUNU = 7;

    private Ayarlar() {
    }

    private static SharedPreferences tercihler(Context c) {
        return c.getSharedPreferences(DOSYA, Context.MODE_PRIVATE);
    }

    static boolean aktif(Context c) {
        return tercihler(c).getBoolean(ANAHTAR_AKTIF, false);
    }

    static void aktifYap(Context c, boolean deger) {
        tercihler(c).edit().putBoolean(ANAHTAR_AKTIF, deger).apply();
    }

    /** Her satırda bir adres. */
    static String adresler(Context c) {
        return tercihler(c).getString(ANAHTAR_ADRESLER, VARSAYILAN_LISTE);
    }

    static void adresleriKaydet(Context c, String metin) {
        tercihler(c).edit().putString(ANAHTAR_ADRESLER, metin).apply();
    }

    /** Telefon açılınca (ve uygulama güncellenince) koruma kapatılmadıysa otomatik başlasın mı. */
    static boolean otomatikBaslat(Context c) {
        return tercihler(c).getBoolean(ANAHTAR_OTOMATIK_BASLAT, true);
    }

    static void otomatikBaslatYap(Context c, boolean deger) {
        tercihler(c).edit().putBoolean(ANAHTAR_OTOMATIK_BASLAT, deger).apply();
    }

    /** Liste güncelleme sıklığı gün olarak; 0 = otomatik güncelleme kapalı. */
    static int guncellemeGunu(Context c) {
        return tercihler(c).getInt(ANAHTAR_GUNCELLEME_GUNU, VARSAYILAN_GUNCELLEME_GUNU);
    }

    static void guncellemeGunuYap(Context c, int gun) {
        tercihler(c).edit().putInt(ANAHTAR_GUNCELLEME_GUNU, gun).apply();
    }

    static long sonGuncelleme(Context c) {
        return tercihler(c).getLong(ANAHTAR_SON_GUNCELLEME, 0L);
    }

    static int alanSayisi(Context c) {
        return tercihler(c).getInt(ANAHTAR_ALAN_SAYISI, 0);
    }

    static void guncellemeKaydet(Context c, int alanSayisi) {
        tercihler(c).edit()
            .putLong(ANAHTAR_SON_GUNCELLEME, System.currentTimeMillis())
            .putInt(ANAHTAR_ALAN_SAYISI, alanSayisi)
            .apply();
    }
}
