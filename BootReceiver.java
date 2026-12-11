package com.zikr.reminder;

import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import androidx.core.content.ContextCompat;

public class BootReceiver extends BroadcastReceiver {
    @Override
    public void onReceive(Context context, Intent intent) {
        boolean enabled = context.getSharedPreferences(ZikrService.PREFS, Context.MODE_PRIVATE)
                .getBoolean("enabled", false);
        if (enabled) {
            ContextCompat.startForegroundService(context, new Intent(context, ZikrService.class));
        }
    }
}
