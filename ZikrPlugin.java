package com.zikr.reminder;

import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import androidx.core.content.ContextCompat;
import com.getcapacitor.JSArray;
import com.getcapacitor.JSObject;
import com.getcapacitor.Plugin;
import com.getcapacitor.PluginCall;
import com.getcapacitor.PluginMethod;
import com.getcapacitor.annotation.CapacitorPlugin;

@CapacitorPlugin(name = "Zikr")
public class ZikrPlugin extends Plugin {

    private SharedPreferences prefs() {
        return ZikrService.prefs(getContext());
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
    public void setConfig(PluginCall call) {
        SharedPreferences.Editor e = prefs().edit();
        JSArray list = call.getArray("azkar");
        if (list != null && list.length() > 0) e.putString("azkar", list.toString());
        e.putBoolean("quietEnabled", Boolean.TRUE.equals(call.getBoolean("quietEnabled", false)));
        e.putInt("quietFrom", call.getInt("quietFrom", 23 * 60));
        e.putInt("quietTo", call.getInt("quietTo", 5 * 60));
        e.apply();
        call.resolve();
    }

    @PluginMethod
    public void stats(PluginCall call) {
        SharedPreferences p = prefs();
        String t = ZikrService.today();
        JSObject r = new JSObject();
        r.put("shown", p.getInt("shown_" + t, 0));
        r.put("done", p.getInt("done_" + t, 0));
        r.put("total", p.getInt("done_total", 0));
        call.resolve(r);
    }

    @PluginMethod
    public void test(PluginCall call) {
        ZikrService.postZikr(getContext(), false);
        call.resolve();
    }
}
