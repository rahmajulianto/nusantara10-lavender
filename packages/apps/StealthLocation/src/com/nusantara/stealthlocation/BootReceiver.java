package com.nusantara.stealthlocation;

import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;

public final class BootReceiver extends BroadcastReceiver {
    @Override
    public void onReceive(Context context, Intent intent) {
        if (context == null || intent == null) return;
        SharedPreferences sp = context.getSharedPreferences(MockLocationService.PREFS_MOCK, Context.MODE_PRIVATE);
        if (sp.getBoolean(MockLocationService.KEY_ACTIVE, false)) {
            double lat = Double.longBitsToDouble(sp.getLong(MockLocationService.KEY_LAT, Double.doubleToRawLongBits(-7.566600)));
            double lng = Double.longBitsToDouble(sp.getLong(MockLocationService.KEY_LNG, Double.doubleToRawLongBits(110.816700)));
            String lbl = sp.getString(MockLocationService.KEY_LABEL, "");
            boolean drift = sp.getBoolean(MockLocationService.KEY_DRIFT, true);
            Intent svc = new Intent(context, MockLocationService.class);
            svc.setAction(MockLocationService.ACTION_START);
            svc.putExtra(MockLocationService.EXTRA_LAT, lat);
            svc.putExtra(MockLocationService.EXTRA_LNG, lng);
            svc.putExtra(MockLocationService.EXTRA_LABEL, lbl);
            svc.putExtra(MockLocationService.EXTRA_DRIFT, drift);
            try {
                context.startForegroundService(svc);
            } catch (Throwable ignored) {}
        }
    }
}
