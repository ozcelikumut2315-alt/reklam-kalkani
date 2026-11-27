package com.aile.reklamkalkani;

import android.app.job.JobInfo;
import android.app.job.JobParameters;
import android.app.job.JobScheduler;
import android.app.job.JobService;
import android.content.ComponentName;
import android.content.Context;
import java.io.IOException;
import java.util.concurrent.TimeUnit;

/** Seçilen sıklıkta, yalnızca sınırsız (Wi-Fi) ağda çalışan otomatik liste güncellemesi. */
public class GuncellemeIsi extends JobService {
    private static final int IS_KIMLIGI = 1;

    /** Ayardaki sıklığa göre işi planlar; sıklık değişmediyse mevcut zamanlamayı bozmaz. */
    static void planla(Context c) {
        JobScheduler zamanlayici = c.getSystemService(JobScheduler.class);
        int gun = Ayarlar.guncellemeGunu(c);
        if (gun <= 0) {
            zamanlayici.cancel(IS_KIMLIGI);
            return;
        }
        long periyot = TimeUnit.DAYS.toMillis(gun);
        JobInfo mevcut = zamanlayici.getPendingJob(IS_KIMLIGI);
        if (mevcut != null && mevcut.getIntervalMillis() == periyot) {
            return;
        }
        JobInfo is = new JobInfo.Builder(IS_KIMLIGI, new ComponentName(c, GuncellemeIsi.class))
            .setRequiredNetworkType(JobInfo.NETWORK_TYPE_UNMETERED)
            .setPeriodic(periyot)
            .setPersisted(true)
            .build();
        zamanlayici.schedule(is);
    }

    @Override
    public boolean onStartJob(final JobParameters parametreler) {
        new Thread(new Runnable() {
            @Override
            public void run() {
                boolean tekrarDene = false;
                try {
                    ListeGuncelleyici.guncelle(getApplicationContext());
                } catch (IOException e) {
                    tekrarDene = true;
                }
                jobFinished(parametreler, tekrarDene);
            }
        }).start();
        return true;
    }

    @Override
    public boolean onStopJob(JobParameters parametreler) {
        return true;
    }
}
