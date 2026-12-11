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
import java.text.SimpleDateFormat;
import java.util.Calendar;
import java.util.Date;
import java.util.Locale;
import org.json.JSONArray;

public class ZikrService extends Service {
    static final String PREFS = "zikr";
    static final String CH_SVC = "zikr_service";
    static final String CH_MSG = "zikr_msg_v2";

    static final String[] DEFAULTS = {
        "سبحان الله",
        "لا إله إلا الله",
        "سبحان الله وبحمده",
        "لا حول ولا قوة إلا بالله",
        "الحمد لله كثيراً",
        "سبحان الله وبحمده سبحان الله العظيم",
        "أستغفر الله",
        "اللهم صل على محمد وعلى آل محمد"
    };

    private final Handler handler = new Handler(Looper.getMainLooper());
    private final Runnable tick = new Runnable() {
        @Override
        public void run() {
            PowerManager pm = (PowerManager) getSystemService(Context.POWER_SERVICE);
            // التنبيه فقط إذا كانت الشاشة مفتوحة وليس وقت الصمت
            if (pm != null && pm.isInteractive() && !inQuietHours(ZikrService.this)) {
                postZikr(ZikrService.this, true);
            }
            handler.postDelayed(this, minutes(ZikrService.this) * 60_000L);
        }
    };

    static SharedPreferences prefs(Context c) {
        return c.getSharedPreferences(PREFS, Context.MODE_PRIVATE);
    }

    static int minutes(Context c) {
        return prefs(c).getInt("minutes", 10);
    }

    static String today() {
        return new SimpleDateFormat("yyyyMMdd", Locale.US).format(new Date());
    }

    static void addDone(Context c) {
        SharedPreferences p = prefs(c);
        String k = "done_" + today();
        p.edit().putInt(k, p.getInt(k, 0) + 1)
                .putInt("done_total", p.getInt("done_total", 0) + 1).apply();
    }

    static boolean inQuietHours(Context c) {
        SharedPreferences p = prefs(c);
        if (!p.getBoolean("quietEnabled", false)) return false;
        int from = p.getInt("quietFrom", 23 * 60), to = p.getInt("quietTo", 5 * 60);
        if (from == to) return false;
        Calendar now = Calendar.getInstance();
        int m = now.get(Calendar.HOUR_OF_DAY) * 60 + now.get(Calendar.MINUTE);
        return from < to ? (m >= from && m < to) : (m >= from || m < to);
    }

    static String[] azkar(Context c) {
        String j = prefs(c).getString("azkar", null);
        if (j != null) {
            try {
                JSONArray a = new JSONArray(j);
                if (a.length() > 0) {
                    String[] r = new String[a.length()];
                    for (int i = 0; i < r.length; i++) r[i] = a.getString(i);
                    return r;
                }
            } catch (Exception ignored) { }
        }
        return DEFAULTS;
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

    static void postZikr(Context c, boolean count) {
        createChannels(c);
        SharedPreferences p = prefs(c);
        String[] list = azkar(c);
        int i = p.getInt("idx", 0) % list.length;
        SharedPreferences.Editor e = p.edit().putInt("idx", (i + 1) % list.length);
        if (count) {
            String k = "shown_" + today();
            e.putInt(k, p.getInt(k, 0) + 1);
        }
        e.apply();
        String text = "ردد معي " + list[i];

        PendingIntent open = PendingIntent.getActivity(c, 0, new Intent(c, MainActivity.class),
                PendingIntent.FLAG_IMMUTABLE | PendingIntent.FLAG_UPDATE_CURRENT);
        PendingIntent done = PendingIntent.getBroadcast(c, 1,
                new Intent(c, DoneReceiver.class).putExtra("count", count),
                PendingIntent.FLAG_IMMUTABLE | PendingIntent.FLAG_UPDATE_CURRENT);

        Notification n = new NotificationCompat.Builder(c, CH_MSG)
                .setSmallIcon(R.drawable.ic_stat_zikr)
                .setContentTitle("ذكّرني")
                .setContentText(text)
                .setStyle(new NotificationCompat.BigTextStyle().bigText(text))
                .setSound(soundUri(c))
                .setAutoCancel(true)
                .setContentIntent(open)
                .addAction(0, "تم ✔", done)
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
