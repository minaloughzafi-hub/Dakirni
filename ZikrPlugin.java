package com.zikr.reminder;

import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import androidx.core.content.ContextCompat;
import com.getcapacitor.JSObject;
import com.getcapacitor.Plugin;
import com.getcapacitor.PluginCall;
import com.getcapacitor.PluginMethod;
import com.getcapacitor.annotation.CapacitorPlugin;

@CapacitorPlugin(name = "Zikr")
public class ZikrPlugin extends Plugin {

    private SharedPreferences prefs() {
        return getContext().getSharedPreferences(ZikrService.PREFS, Context.MODE_PRIVATE);
    }

    @PluginMethod
    public void start(PluginCall call) {
        int minutes = call.getInt("minutes", 10);
        prefs().edit().putBoolean("enabled", true).putInt("minutes", minutes).apply();
        ContextCompat.startForegroundService(getContext(), new Intent(getContext(), ZikrService.class));
        call.resolve();
    }

    @PluginMethod
    public void stop(PluginCall call) {
        prefs().edit().putBoolean("enabled", false).apply();
        getContext().stopService(new Intent(getContext(), ZikrService.class));
        call.resolve();
    }

    @PluginMethod
    public void status(PluginCall call) {
        JSObject r = new JSObject();
        r.put("enabled", prefs().getBoolean("enabled", false));
        r.put("minutes", prefs().getInt("minutes", 10));
        call.resolve(r);
    }

    @PluginMethod
    public void test(PluginCall call) {
        ZikrService.postZikr(getContext());
        call.resolve();
    }
}
