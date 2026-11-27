package com.aile.reklamkalkani;

import android.app.Activity;
import android.app.AlertDialog;
import android.content.DialogInterface;
import android.content.Intent;
import android.net.VpnService;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.text.format.DateUtils;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.CompoundButton;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.Switch;
import android.widget.TextView;
import java.io.IOException;

/** Tek ekran: korumayı aç/kapat, listeyi güncelle, liste adreslerini düzenle. */
public class MainActivity extends Activity {
    private static final int ISTEK_VPN_IZNI = 1;
    private static final long YENILEME_MS = 1000;
    private static final int KENAR_DP = 16;

    private static final int[] GUN_SECENEKLERI = {0, 1, 3, 7};
    private static final String[] GUN_ETIKETLERI = {"Kapalı", "Her gün", "3 günde bir", "Haftada bir"};

    private final Handler arayuz = new Handler(Looper.getMainLooper());
    private TextView durum;
    private Button anahtar;
    private Button guncelle;
    private Button sikilikDugmesi;
    private EditText adresKutusu;
    private boolean guncelleniyor = false;

    private final Runnable yenile = new Runnable() {
        @Override
        public void run() {
            ekraniYenile();
            arayuz.postDelayed(this, YENILEME_MS);
        }
    };

    @Override
    protected void onCreate(Bundle durumPaketi) {
        super.onCreate(durumPaketi);
        setContentView(arayuzKur());
        GuncellemeIsi.planla(this);
        sikligiGoster();
        if (!EngelListesi.dosya(this).exists()) {
            listeyiGuncelle();
        }
    }

    private View arayuzKur() {
        int kenar = (int) (KENAR_DP * getResources().getDisplayMetrics().density);
        LinearLayout kok = new LinearLayout(this);
        kok.setOrientation(LinearLayout.VERTICAL);
        kok.setPadding(kenar, kenar, kenar, kenar);

        durum = new TextView(this);
        durum.setTextSize(16);
        kok.addView(durum);

        anahtar = new Button(this);
        anahtar.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                korumayiDegistir();
            }
        });
        kok.addView(anahtar, new LinearLayout.LayoutParams(
            ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));

        guncelle = new Button(this);
        guncelle.setText("Listeyi şimdi güncelle");
        guncelle.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                listeyiGuncelle();
            }
        });
        kok.addView(guncelle, new LinearLayout.LayoutParams(
            ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));

        kok.addView(dugmeOlustur("Hazır kaynakları seç", new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                kaynaklariSec();
            }
        }));

        sikilikDugmesi = dugmeOlustur("", new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                sikligiSec();
            }
        });
        kok.addView(sikilikDugmesi);

        Switch otomatik = new Switch(this);
        otomatik.setText("Açılışta otomatik başlat");
        otomatik.setChecked(Ayarlar.otomatikBaslat(this));
        otomatik.setOnCheckedChangeListener(new CompoundButton.OnCheckedChangeListener() {
            @Override
            public void onCheckedChanged(CompoundButton dugme, boolean secili) {
                Ayarlar.otomatikBaslatYap(MainActivity.this, secili);
            }
        });
        kok.addView(otomatik);

        TextView baslik = new TextView(this);
        baslik.setText("Liste adresleri (her satırda bir https:// adresi)");
        kok.addView(baslik);

        adresKutusu = new EditText(this);
        adresKutusu.setText(Ayarlar.adresler(this));
        adresKutusu.setSingleLine(false);
        kok.addView(adresKutusu);

        ScrollView kaydirma = new ScrollView(this);
        kaydirma.addView(kok);
        return kaydirma;
    }

    private Button dugmeOlustur(String metin, View.OnClickListener dinleyici) {
        Button dugme = new Button(this);
        dugme.setText(metin);
        dugme.setOnClickListener(dinleyici);
        dugme.setLayoutParams(new LinearLayout.LayoutParams(
            ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));
        return dugme;
    }

    private void kaynaklariSec() {
        final String metin = adresKutusu.getText().toString();
        final boolean[] secili = new boolean[Kaynaklar.KATALOG.length];
        String[] etiketler = new String[secili.length];
        for (int i = 0; i < secili.length; i++) {
            secili[i] = Kaynaklar.secili(metin, Kaynaklar.KATALOG[i]);
            etiketler[i] = Kaynaklar.KATALOG[i].etiket();
        }
        new AlertDialog.Builder(this)
            .setTitle("Filtre kaynakları")
            .setMultiChoiceItems(etiketler, secili, new DialogInterface.OnMultiChoiceClickListener() {
                @Override
                public void onClick(DialogInterface d, int sira, boolean isaretli) {
                    secili[sira] = isaretli;
                }
            })
            .setPositiveButton("Kaydet ve güncelle", new DialogInterface.OnClickListener() {
                @Override
                public void onClick(DialogInterface d, int dugme) {
                    adresKutusu.setText(Kaynaklar.adresMetniKur(metin, secili));
                    listeyiGuncelle();
                }
            })
            .setNegativeButton("Vazgeç", null)
            .show();
    }

    private void sikligiSec() {
        int secili = 0;
        for (int i = 0; i < GUN_SECENEKLERI.length; i++) {
            if (GUN_SECENEKLERI[i] == Ayarlar.guncellemeGunu(this)) {
                secili = i;
            }
        }
        new AlertDialog.Builder(this)
            .setTitle("Otomatik güncelleme (yalnızca Wi-Fi)")
            .setSingleChoiceItems(GUN_ETIKETLERI, secili, new DialogInterface.OnClickListener() {
                @Override
                public void onClick(DialogInterface d, int sira) {
                    Ayarlar.guncellemeGunuYap(MainActivity.this, GUN_SECENEKLERI[sira]);
                    GuncellemeIsi.planla(MainActivity.this);
                    sikligiGoster();
                    d.dismiss();
                }
            })
            .show();
    }

    private void sikligiGoster() {
        for (int i = 0; i < GUN_SECENEKLERI.length; i++) {
            if (GUN_SECENEKLERI[i] == Ayarlar.guncellemeGunu(this)) {
                sikilikDugmesi.setText("Otomatik güncelleme: " + GUN_ETIKETLERI[i]);
            }
        }
    }

    private void korumayiDegistir() {
        if (DnsVpnServisi.calisiyor) {
            Ayarlar.aktifYap(this, false);
            Intent durdur = new Intent(this, DnsVpnServisi.class);
            durdur.setAction(DnsVpnServisi.EYLEM_DURDUR);
            startService(durdur);
            return;
        }
        Intent izin = VpnService.prepare(this);
        if (izin != null) {
            startActivityForResult(izin, ISTEK_VPN_IZNI);
        } else {
            korumayiBaslat();
        }
    }

    private void korumayiBaslat() {
        Ayarlar.aktifYap(this, true);
        startForegroundService(new Intent(this, DnsVpnServisi.class));
    }

    @Override
    protected void onActivityResult(int istek, int sonuc, Intent veri) {
        if (istek == ISTEK_VPN_IZNI && sonuc == RESULT_OK) {
            korumayiBaslat();
        }
    }

    private void listeyiGuncelle() {
        if (guncelleniyor) {
            return;
        }
        guncelleniyor = true;
        Ayarlar.adresleriKaydet(this, adresKutusu.getText().toString().trim());
        guncelle.setEnabled(false);
        guncelle.setText("Güncelleniyor…");
        new Thread(new Runnable() {
            @Override
            public void run() {
                final String hata = guncellemeyiYap();
                arayuz.post(new Runnable() {
                    @Override
                    public void run() {
                        guncellemeBitti(hata);
                    }
                });
            }
        }).start();
    }

    /** Başarıda null, hatada kullanıcıya gösterilecek mesaj döner. */
    private String guncellemeyiYap() {
        try {
            ListeGuncelleyici.guncelle(getApplicationContext());
            return null;
        } catch (IOException e) {
            return "Güncelleme başarısız: " + e.getMessage();
        }
    }

    private void guncellemeBitti(String hata) {
        guncelleniyor = false;
        guncelle.setEnabled(true);
        guncelle.setText("Listeyi şimdi güncelle");
        if (hata != null) {
            durum.setText(hata);
        }
    }

    private void ekraniYenile() {
        if (guncelleniyor) {
            return;
        }
        boolean acik = DnsVpnServisi.calisiyor;
        anahtar.setText(acik ? "Korumayı kapat" : "Korumayı aç");
        long son = Ayarlar.sonGuncelleme(this);
        String sonMetni = son == 0
            ? "henüz güncellenmedi"
            : DateUtils.getRelativeTimeSpanString(son).toString();
        durum.setText((acik ? "Koruma AÇIK" : "Koruma kapalı")
            + "\nEngel listesi: " + Ayarlar.alanSayisi(this) + " alan adı (" + sonMetni + ")"
            + "\nBu oturumda engellenen sorgu: " + DnsVpnServisi.ENGELLENEN.get());
    }

    @Override
    protected void onResume() {
        super.onResume();
        arayuz.post(yenile);
    }

    @Override
    protected void onPause() {
        arayuz.removeCallbacks(yenile);
        super.onPause();
    }
}
