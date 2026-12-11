package com.zikr.reminder;

import android.app.Notification;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.app.Service;
import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.content.pm.ServiceInfo;
import android.media.AudioAttributes;
import android.net.Uri;
import android.os.Build;
import android.os.Handler;
import android.os.IBinder;
import android.os.Looper;
import android.os.PowerManager;
import androidx.core.app.NotificationCompat;

public class ZikrService extends Service {
    static final String PREFS = "zikr";
    static final String CH_SVC = "zikr_service";
    static final String CH_MSG = "zikr_msg_v2";

    static final String[] AZKAR = {
        "سبحان الله",
        "لا إله إلا الله",
        "سبحان الله وبحمده",
        "لا حول ولا قوة إلا بالله",
        "الحمد لله كثيراً",
        "سبحان الله وبحمده سبحان الله العظيم"
    };

    private final Handler handler = new Handler(Looper.getMainLooper());
    private final Runnable tick = new Runnable() {
        @Override
        public void run() {
            PowerManager pm = (PowerManager) getSystemService(Context.POWER_SERVICE);
            // التنبيه فقط إذا كانت الشاشة مفتوحة (الهاتف قيد الاستخدام)
            if (pm != null && pm.isInteractive()) {
                postZikr(ZikrService.this);
            }
            handler.postDelayed(this, minutes(ZikrService.this) * 60_000L);
        }
    };

    static int minutes(Context c) {
        return c.getSharedPreferences(PREFS, Context.MODE_PRIVATE).getInt("minutes", 10);
    }

    static Uri soundUri(Context c) {
        return Uri.parse("android.resource://" + c.getPackageName() + "/raw/soft_chime");
    }

    static void createChannels(Context c) {
        if (Build.VERSION.SDK_INT < 26) return;
        NotificationManager nm = c.getSystemService(NotificationManager.class);
        nm.deleteNotificationChannel("zikr_msg_v1");
        nm.createNotificationChannel(
                new NotificationChannel(CH_SVC, "خدمة التذكير", NotificationManager.IMPORTANCE_MIN));
        NotificationChannel msg =
                new NotificationChannel(CH_MSG, "الأذكار", NotificationManager.IMPORTANCE_HIGH);
        msg.setSound(soundUri(c), new AudioAttributes.Builder()
                .setUsage(AudioAttributes.USAGE_NOTIFICATION)
                .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                .build());
        msg.enableVibration(false);
        nm.createNotificationChannel(msg);
    }

    static void postZikr(Context c) {
        createChannels(c);
        SharedPreferences p = c.getSharedPreferences(PREFS, Context.MODE_PRIVATE);
        int i = p.getInt("idx", 0) % AZKAR.length;
        p.edit().putInt("idx", (i + 1) % AZKAR.length).apply();
        String text = "ردد معي " + AZKAR[i];

        PendingIntent pi = PendingIntent.getActivity(c, 0, new Intent(c, MainActivity.class),
                PendingIntent.FLAG_IMMUTABLE | PendingIntent.FLAG_UPDATE_CURRENT);
        Notification n = new NotificationCompat.Builder(c, CH_MSG)
                .setSmallIcon(R.drawable.ic_stat_zikr)
                .setContentTitle("ذكّرني")
                .setContentText(text)
                .setStyle(new NotificationCompat.BigTextStyle().bigText(text))
                .setSound(soundUri(c))
                .setAutoCancel(true)
                .setContentIntent(pi)
                .setPriority(NotificationCompat.PRIORITY_HIGH)
                .setCategory(NotificationCompat.CATEGORY_REMINDER)
                .setTimeoutAfter(9 * 60_000L)
                .build();
        ((NotificationManager) c.getSystemService(Context.NOTIFICATION_SERVICE)).notify(2, n);
    }

    @Override
    public int onStartCommand(Intent intent, int flags, int startId) {
        createChannels(this);
        Notification n = new NotificationCompat.Builder(this, CH_SVC)
                .setSmallIcon(R.drawable.ic_stat_zikr)
                .setContentTitle("التذكير يعمل")
                .setContentText("تنبيه كل " + minutes(this) + " دقائق أثناء استخدام الهاتف")
                .setOngoing(true)
                .setPriority(NotificationCompat.PRIORITY_MIN)
                .build();
        if (Build.VERSION.SDK_INT >= 34) {
            startForeground(1, n, ServiceInfo.FOREGROUND_SERVICE_TYPE_SPECIAL_USE);
        } else {
            startForeground(1, n);
        }
        handler.removeCallbacks(tick);
        handler.postDelayed(tick, minutes(this) * 60_000L);
        return START_STICKY;
    }

    @Override
    public void onDestroy() {
        handler.removeCallbacks(tick);
        super.onDestroy();
    }

    @Override
    public IBinder onBind(Intent intent) {
        return null;
    }
}
