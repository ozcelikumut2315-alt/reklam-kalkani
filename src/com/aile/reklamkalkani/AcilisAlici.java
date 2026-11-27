package com.aile.reklamkalkani;

import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.net.VpnService;

/**
 * Açılışta ve uygulama güncellenince: güncelleme işini yeniden planlar; koruma açıktı, otomatik başlatma
 * seçiliyse ve VPN izni verilmişse korumayı başlatır.
 */
public class AcilisAlici extends BroadcastReceiver {
    @Override
    public void onReceive(Context c, Intent intent) {
        GuncellemeIsi.planla(c);
        boolean izinVar = VpnService.prepare(c) == null;
        if (Ayarlar.aktif(c) && Ayarlar.otomatikBaslat(c) && izinVar) {
            korumayiBaslat(c);
        }
    }

    private void korumayiBaslat(Context c) {
        try {
            c.startForegroundService(new Intent(c, DnsVpnServisi.class));
        } catch (IllegalStateException e) {
            // Yeni Android sürümleri bazı yayınlarda arka plandan servis başlatmayı reddeder;
            // koruma kullanıcı uygulamayı açınca başlatılır.
        }
    }
}
