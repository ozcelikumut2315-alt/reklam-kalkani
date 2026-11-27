package com.aile.reklamkalkani;

import android.app.Notification;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.content.Intent;
import android.net.VpnService;
import android.os.ParcelFileDescriptor;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.IOException;
import java.net.DatagramPacket;
import java.net.DatagramSocket;
import java.net.InetAddress;
import java.util.concurrent.ArrayBlockingQueue;
import java.util.concurrent.ThreadPoolExecutor;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicLong;

/**
 * Yalnızca DNS trafiğini yakalayan yerel VPN. Tünele sadece sahte DNS adresi yönlendirilir;
 * diğer tüm trafik doğrudan ağdan geçtiği için pil ve işlemci yükü çok düşüktür.
 */
public class DnsVpnServisi extends VpnService {
    static final String EYLEM_DURDUR = "com.aile.reklamkalkani.DURDUR";
    static final AtomicLong ENGELLENEN = new AtomicLong();
    static volatile boolean calisiyor = false;

    private static final String TUNEL_ADRESI = "10.111.222.1";
    private static final byte[] SAHTE_DNS = {10, 111, (byte) 222, 2};
    private static final String SAHTE_DNS_METNI = "10.111.222.2";
    // Sistem DNS'i ağ değişince (Wi-Fi/mobil) geçersizleşir; sabit genel DNS kullanmak daha güvenilir.
    private static final String ASIL_DNS = "1.1.1.1";
    private static final int PAKET_TAMPONU = 32 * 1024;
    private static final int DNS_YANIT_TAMPONU = 4096;
    private static final int ZAMAN_ASIMI_MS = 3000;
    private static final int BILDIRIM_KIMLIGI = 1;
    private static final String KANAL_KIMLIGI = "koruma";

    private ParcelFileDescriptor tunel;
    private Thread okuyucu;
    private ThreadPoolExecutor havuz;
    private FileOutputStream tunelCikis;
    private InetAddress asilDns;

    @Override
    public int onStartCommand(Intent intent, int bayraklar, int baslangicKimligi) {
        if (intent != null && EYLEM_DURDUR.equals(intent.getAction())) {
            durdur();
            return START_NOT_STICKY;
        }
        startForeground(BILDIRIM_KIMLIGI, bildirimOlustur());
        if (!calisiyor) {
            baslat();
        }
        return START_STICKY;
    }

    private void baslat() {
        try {
            asilDns = InetAddress.getByName(ASIL_DNS);
            tunel = new Builder()
                .setSession("Reklam Kalkanı")
                .addAddress(TUNEL_ADRESI, 32)
                .addDnsServer(SAHTE_DNS_METNI)
                .addRoute(SAHTE_DNS_METNI, 32)
                .establish();
        } catch (IOException e) {
            tunel = null;
        }
        if (tunel == null) {
            durdur();
            return;
        }
        tunelCikis = new FileOutputStream(tunel.getFileDescriptor());
        havuz = new ThreadPoolExecutor(2, 6, 10, TimeUnit.SECONDS,
            new ArrayBlockingQueue<Runnable>(64), new ThreadPoolExecutor.DiscardPolicy());
        calisiyor = true;
        okuyucu = new Thread(new Runnable() {
            @Override
            public void run() {
                paketleriOku();
            }
        }, "dns-okuyucu");
        okuyucu.start();
    }

    private void paketleriOku() {
        listeyiYukle();
        FileInputStream giris = new FileInputStream(tunel.getFileDescriptor());
        byte[] tampon = new byte[PAKET_TAMPONU];
        try {
            while (calisiyor) {
                int uzunluk = giris.read(tampon);
                if (uzunluk > 0) {
                    paketIsle(tampon, uzunluk);
                }
            }
        } catch (IOException e) {
            // Tünel kapatılınca okuma hata verir; normal çıkış yolu.
        }
    }

    /** Ana iş parçacığını bloklamamak için okuyucu iş parçacığında yüklenir; o ana dek sorgular geçer. */
    private void listeyiYukle() {
        try {
            EngelListesi.diskten(this);
        } catch (IOException e) {
            Ayarlar.aktifYap(this, false);
            durdur();
        }
    }

    private void paketIsle(byte[] tampon, int uzunluk) {
        int ihl = UdpPaketi.dnsSorgusuBaslikUzunlugu(tampon, uzunluk, SAHTE_DNS);
        if (ihl < 0) {
            return;
        }
        final byte[] istek = new byte[uzunluk];
        System.arraycopy(tampon, 0, istek, 0, uzunluk);
        final int yukBasi = ihl + 8;
        final int yukUzunlugu = UdpPaketi.yukUzunlugu(istek, uzunluk, ihl);
        final int ipBaslik = ihl;
        String ad = DnsPaketi.sorguAdi(istek, yukBasi, yukUzunlugu);
        if (ad != null && EngelListesi.engelli(ad)) {
            ENGELLENEN.incrementAndGet();
            engelYanitiYaz(istek, ipBaslik, yukBasi, yukUzunlugu);
            return;
        }
        havuz.execute(new Runnable() {
            @Override
            public void run() {
                asilaIlet(istek, ipBaslik, yukBasi, yukUzunlugu);
            }
        });
    }

    private void engelYanitiYaz(byte[] istek, int ihl, int yukBasi, int yukUzunlugu) {
        byte[] dns = DnsPaketi.engelYaniti(istek, yukBasi, yukUzunlugu);
        if (dns != null) {
            tunelYaz(UdpPaketi.yanit(istek, ihl, dns, dns.length));
        }
    }

    private void asilaIlet(byte[] istek, int ihl, int yukBasi, int yukUzunlugu) {
        try (DatagramSocket soket = new DatagramSocket()) {
            protect(soket); // Kendi sorgumuz tünele geri dönüp döngü oluşturmasın.
            soket.setSoTimeout(ZAMAN_ASIMI_MS);
            soket.send(new DatagramPacket(istek, yukBasi, yukUzunlugu, asilDns, UdpPaketi.DNS_PORTU));
            byte[] yanitTamponu = new byte[DNS_YANIT_TAMPONU];
            DatagramPacket yanit = new DatagramPacket(yanitTamponu, yanitTamponu.length);
            soket.receive(yanit);
            tunelYaz(UdpPaketi.yanit(istek, ihl, yanitTamponu, yanit.getLength()));
        } catch (IOException e) {
            // Zaman aşımı/ağ yok: sorgu yanıtsız kalır, istemci kendisi yeniden dener.
        }
    }

    private void tunelYaz(byte[] paket) {
        synchronized (this) {
            try {
                tunelCikis.write(paket);
            } catch (IOException e) {
                // Tünel kapanmış; durdurma akışı temizler.
            }
        }
    }

    private void durdur() {
        calisiyor = false;
        if (havuz != null) {
            havuz.shutdownNow();
        }
        if (tunel != null) {
            try {
                tunel.close();
            } catch (IOException e) {
                // Zaten kapalı.
            }
            tunel = null;
        }
        stopForeground(true);
        stopSelf();
    }

    @Override
    public void onRevoke() {
        Ayarlar.aktifYap(this, false);
        durdur();
    }

    @Override
    public void onDestroy() {
        calisiyor = false;
        super.onDestroy();
    }

    private Notification bildirimOlustur() {
        NotificationManager yonetici = getSystemService(NotificationManager.class);
        yonetici.createNotificationChannel(new NotificationChannel(
            KANAL_KIMLIGI, "Koruma durumu", NotificationManager.IMPORTANCE_MIN));
        Intent ac = new Intent(this, MainActivity.class);
        PendingIntent dokunma = PendingIntent.getActivity(this, 0, ac, PendingIntent.FLAG_IMMUTABLE);
        return new Notification.Builder(this, KANAL_KIMLIGI)
            .setSmallIcon(R.drawable.ic_launcher)
            .setContentTitle("Reklam Kalkanı açık")
            .setContentIntent(dokunma)
            .setOngoing(true)
            .build();
    }
}
