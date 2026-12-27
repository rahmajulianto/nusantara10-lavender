package com.nusantara.stealthlocation;

import android.app.AlarmManager;
import android.app.Notification;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.app.Service;
import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.location.Criteria;
import android.location.Location;
import android.location.LocationManager;
import android.os.Handler;
import android.os.HandlerThread;
import android.os.IBinder;
import android.os.SystemClock;
import android.util.Log;
import java.util.Locale;
import java.util.Random;

public final class MockLocationService extends Service {
    private static final String TAG = "StealthGPS";
    private static final String CHANNEL_ID = "stealth_gps_mock";
    private static final int NOTIF_ID = 5825;

    public static final String PREFS_MOCK = "stealth_gps_service_state";
    public static final String KEY_ACTIVE = "mock_active";
    public static final String KEY_LAT = "mock_lat";
    public static final String KEY_LNG = "mock_lng";
    public static final String KEY_LABEL = "mock_label";
    public static final String KEY_DRIFT = "mock_drift";

    public static final String ACTION_START = "com.nusantara.stealthlocation.START";
    public static final String ACTION_UPDATE = "com.nusantara.stealthlocation.UPDATE";
    public static final String ACTION_STOP = "com.nusantara.stealthlocation.STOP";
    public static final String ACTION_STATUS = "com.nusantara.stealthlocation.STATUS";

    public static final String EXTRA_LAT = "lat";
    public static final String EXTRA_LNG = "lng";
    public static final String EXTRA_LABEL = "label";
    public static final String EXTRA_DRIFT = "drift";

    private static final String[] PROVIDERS = new String[] {
            LocationManager.GPS_PROVIDER,
            LocationManager.NETWORK_PROVIDER,
            LocationManager.FUSED_PROVIDER
    };

    public static volatile boolean sRunning = false;
    public static volatile double sActiveLat = -7.566600;
    public static volatile double sActiveLng = 110.816700;
    public static volatile String sActiveLabel = "";
    public static volatile boolean sDriftEnabled = true;

    private LocationManager mLm;
    private HandlerThread mThread;
    private Handler mHandler;
    private final Random mRand = new Random();
    private volatile boolean mProvidersRegistered = false;

    private final Runnable mPushTick = new Runnable() {
        @Override
        public void run() {
            if (!sRunning) return;
            pushLocationOnce();
            if (mHandler != null) {
                mHandler.postDelayed(this, 1000L);
            }
        }
    };

    public static boolean isPersistedActive(Context ctx) {
        if (sRunning) return true;
        try {
            SharedPreferences sp = ctx.getSharedPreferences(PREFS_MOCK, MODE_PRIVATE);
            return sp.getBoolean(KEY_ACTIVE, false);
        } catch (Throwable ignored) {
            return false;
        }
    }

    private void saveState(boolean active) {
        try {
            getSharedPreferences(PREFS_MOCK, MODE_PRIVATE).edit()
                    .putBoolean(KEY_ACTIVE, active)
                    .putLong(KEY_LAT, Double.doubleToRawLongBits(sActiveLat))
                    .putLong(KEY_LNG, Double.doubleToRawLongBits(sActiveLng))
                    .putString(KEY_LABEL, sActiveLabel != null ? sActiveLabel : "")
                    .putBoolean(KEY_DRIFT, sDriftEnabled)
                    .apply();
        } catch (Throwable ignored) {}
    }

    private void loadPersistedState() {
        try {
            SharedPreferences sp = getSharedPreferences(PREFS_MOCK, MODE_PRIVATE);
            sActiveLat = Double.longBitsToDouble(sp.getLong(KEY_LAT, Double.doubleToRawLongBits(sActiveLat)));
            sActiveLng = Double.longBitsToDouble(sp.getLong(KEY_LNG, Double.doubleToRawLongBits(sActiveLng)));
            sActiveLabel = sp.getString(KEY_LABEL, sActiveLabel);
            sDriftEnabled = sp.getBoolean(KEY_DRIFT, sDriftEnabled);
        } catch (Throwable ignored) {}
    }

    @Override
    public void onCreate() {
        super.onCreate();
        mLm = (LocationManager) getSystemService(Context.LOCATION_SERVICE);
        mThread = new HandlerThread("StealthGpsTicker");
        mThread.start();
        mHandler = new Handler(mThread.getLooper());
        ensureNotificationChannel();
        loadPersistedState();
    }

    @Override
    public int onStartCommand(Intent intent, int flags, int startId) {
        if (intent != null && ACTION_STOP.equals(intent.getAction())) {
            saveState(false);
            stopMocking();
            stopForeground(true);
            stopSelf();
            return START_NOT_STICKY;
        }
        if (intent != null && (ACTION_START.equals(intent.getAction()) || ACTION_UPDATE.equals(intent.getAction()))) {
            sActiveLat = intent.getDoubleExtra(EXTRA_LAT, sActiveLat);
            sActiveLng = intent.getDoubleExtra(EXTRA_LNG, sActiveLng);
            String lbl = intent.getStringExtra(EXTRA_LABEL);
            if (lbl != null) sActiveLabel = lbl;
            sDriftEnabled = intent.getBooleanExtra(EXTRA_DRIFT, sDriftEnabled);
        } else {
            // Restarted by system after kill/task-remove (intent == null): restore persisted coords!
            loadPersistedState();
            if (!getSharedPreferences(PREFS_MOCK, MODE_PRIVATE).getBoolean(KEY_ACTIVE, false)) {
                stopSelf();
                return START_NOT_STICKY;
            }
        }
        boolean updateOnly = sRunning && mProvidersRegistered
                && intent != null && ACTION_UPDATE.equals(intent.getAction());
        saveState(true);
        startForeground(NOTIF_ID, buildNotification());
        if (updateOnly) {
            updateMockingInPlace();
        } else {
            startMocking();
        }
        return START_REDELIVER_INTENT;
    }

    @Override
    public void onTaskRemoved(Intent rootIntent) {
        // Anti-Kill: swiping app from Recents MUST NEVER stop mock location!
        if (sRunning || getSharedPreferences(PREFS_MOCK, MODE_PRIVATE).getBoolean(KEY_ACTIVE, false)) {
            Intent restart = new Intent(getApplicationContext(), MockLocationService.class);
            restart.setAction(ACTION_START);
            restart.putExtra(EXTRA_LAT, sActiveLat);
            restart.putExtra(EXTRA_LNG, sActiveLng);
            restart.putExtra(EXTRA_LABEL, sActiveLabel);
            restart.putExtra(EXTRA_DRIFT, sDriftEnabled);
            try {
                startForegroundService(restart);
            } catch (Throwable ignored) {}
            try {
                PendingIntent pi = PendingIntent.getForegroundService(
                        getApplicationContext(), 5826, restart, PendingIntent.FLAG_UPDATE_CURRENT);
                AlarmManager am = (AlarmManager) getSystemService(Context.ALARM_SERVICE);
                if (am != null) {
                    am.setExactAndAllowWhileIdle(AlarmManager.ELAPSED_REALTIME_WAKEUP,
                            SystemClock.elapsedRealtime() + 500L, pi);
                }
            } catch (Throwable ignored) {}
        }
        super.onTaskRemoved(rootIntent);
    }

    private void startMocking() {
        sRunning = true;
        mHandler.removeCallbacks(mPushTick);
        mHandler.post(() -> {
            if (!mProvidersRegistered) {
                registerProviders();
            }
            pushLocationOnce();
            mHandler.postDelayed(mPushTick, 1000L);
        });
        broadcastStatus();
    }

    private void updateMockingInPlace() {
        sRunning = true;
        mHandler.removeCallbacks(mPushTick);
        mHandler.post(() -> {
            pushLocationOnce();
            mHandler.postDelayed(mPushTick, 1000L);
        });
        broadcastStatus();
    }

    private void stopMocking() {
        sRunning = false;
        mProvidersRegistered = false;
        if (mHandler != null) {
            mHandler.removeCallbacks(mPushTick);
            mHandler.post(this::unregisterProviders);
        }
        broadcastStatus();
    }

    private void registerProviders() {
        if (mLm == null) return;
        for (String p : PROVIDERS) {
            try {
                try {
                    mLm.removeTestProvider(p);
                } catch (Throwable ignored) {}
                int pwr = LocationManager.GPS_PROVIDER.equals(p) ? Criteria.POWER_HIGH : Criteria.POWER_LOW;
                boolean hasAlt = !LocationManager.NETWORK_PROVIDER.equals(p);
                boolean hasSpd = !LocationManager.NETWORK_PROVIDER.equals(p);
                boolean hasBear = !LocationManager.NETWORK_PROVIDER.equals(p);
                mLm.addTestProvider(
                        p,
                        false, false, false, false,
                        hasAlt, hasSpd, hasBear,
                        pwr,
                        Criteria.ACCURACY_FINE);
                mLm.setTestProviderEnabled(p, true);
            } catch (Throwable t) {
                Log.w(TAG, "addTestProvider(" + p + ") error: " + t.getMessage());
            }
        }
        mProvidersRegistered = true;
    }

    private void unregisterProviders() {
        mProvidersRegistered = false;
        if (mLm == null) return;
        for (String p : PROVIDERS) {
            try {
                mLm.setTestProviderEnabled(p, false);
            } catch (Throwable ignored) {}
            try {
                mLm.removeTestProvider(p);
            } catch (Throwable ignored) {}
        }
    }

    private void pushLocationOnce() {
        if (mLm == null) return;
        double baseLat = sActiveLat;
        double baseLng = sActiveLng;
        if (sDriftEnabled) {
            baseLat += (mRand.nextDouble() - 0.5) * 0.000014;
            baseLng += (mRand.nextDouble() - 0.5) * 0.000014;
        }
        long nowMs = System.currentTimeMillis();
        long nowNanos = SystemClock.elapsedRealtimeNanos();
        for (String p : PROVIDERS) {
            try {
                Location loc = new Location(p);
                if (LocationManager.NETWORK_PROVIDER.equals(p)) {
                    // Network provider: coarser accuracy (14-26m), slight spatial/time offset, no alt/speed/bearing
                    double netLat = baseLat + (mRand.nextDouble() - 0.5) * 0.000045;
                    double netLng = baseLng + (mRand.nextDouble() - 0.5) * 0.000045;
                    long dtMs = 90L + mRand.nextInt(140);
                    loc.setLatitude(netLat);
                    loc.setLongitude(netLng);
                    loc.setAccuracy(14.0f + mRand.nextFloat() * 12.0f);
                    loc.setTime(nowMs - dtMs);
                    loc.setElapsedRealtimeNanos(Math.max(1L, nowNanos - dtMs * 1_000_000L));
                } else {
                    boolean isFused = LocationManager.FUSED_PROVIDER.equals(p);
                    double j = isFused ? 0.000004 : 0.0;
                    long dtMs = isFused ? (15L + mRand.nextInt(30)) : 0L;
                    loc.setLatitude(baseLat + (mRand.nextDouble() - 0.5) * j);
                    loc.setLongitude(baseLng + (mRand.nextDouble() - 0.5) * j);
                    loc.setAltitude(18.0 + (mRand.nextDouble() - 0.5) * 0.8);
                    loc.setAccuracy((isFused ? 3.8f : 3.2f) + mRand.nextFloat() * 2.6f);
                    loc.setVerticalAccuracyMeters((isFused ? 4.5f : 3.6f) + mRand.nextFloat() * 4.0f);
                    loc.setSpeed(0.02f + mRand.nextFloat() * 0.12f);
                    loc.setSpeedAccuracyMetersPerSecond(0.25f + mRand.nextFloat() * 0.45f);
                    loc.setBearing(mRand.nextFloat() * 360f);
                    loc.setBearingAccuracyDegrees(6.5f + mRand.nextFloat() * 9.0f);
                    loc.setElapsedRealtimeUncertaintyNanos(25000.0 + mRand.nextDouble() * 55000.0);
                    loc.setTime(nowMs - dtMs);
                    loc.setElapsedRealtimeNanos(Math.max(1L, nowNanos - dtMs * 1_000_000L));
                }
                loc.setIsFromMockProvider(false);
                mLm.setTestProviderLocation(p, loc);
            } catch (Throwable t) {
                try {
                    registerProviders();
                } catch (Throwable ignored) {}
            }
        }
    }

    private void broadcastStatus() {
        Intent i = new Intent(ACTION_STATUS);
        i.setPackage(getPackageName());
        sendBroadcast(i);
    }

    private void ensureNotificationChannel() {
        NotificationManager nm = (NotificationManager) getSystemService(Context.NOTIFICATION_SERVICE);
        if (nm != null) {
            NotificationChannel ch = new NotificationChannel(
                    CHANNEL_ID, "Stealth GPS Active", NotificationManager.IMPORTANCE_LOW);
            ch.setDescription("Status mock location aktif (Anti-Kill & tanpa opsi pengembang)");
            nm.createNotificationChannel(ch);
        }
    }

    private Notification buildNotification() {
        Intent openIntent = new Intent(this, MainActivity.class);
        PendingIntent piOpen = PendingIntent.getActivity(this, 0, openIntent, PendingIntent.FLAG_UPDATE_CURRENT);

        Intent stopIntent = new Intent(this, MockLocationService.class);
        stopIntent.setAction(ACTION_STOP);
        PendingIntent piStop = PendingIntent.getService(this, 1, stopIntent, PendingIntent.FLAG_UPDATE_CURRENT);

        String title = "Stealth GPS Aktif • Anti-Kill";
        String coords = String.format(Locale.US, "%.6f, %.6f", sActiveLat, sActiveLng);
        String body = (sActiveLabel != null && !sActiveLabel.isEmpty()) ? (sActiveLabel + " (" + coords + ")") : coords;

        return new Notification.Builder(this, CHANNEL_ID)
                .setSmallIcon(android.R.drawable.ic_menu_mylocation)
                .setContentTitle(title)
                .setContentText(body)
                .setOngoing(true)
                .setContentIntent(piOpen)
                .addAction(new Notification.Action.Builder(
                        android.R.drawable.ic_media_pause, "Stop Mock", piStop).build())
                .build();
    }

    @Override
    public void onDestroy() {
        // IMPORTANT: Do NOT unregisterProviders() on unexpected process destroy!
        // Only ACTION_STOP unregisters providers & releases LocationManagerService Anti-Kill lock!
        if (mHandler != null) mHandler.removeCallbacks(mPushTick);
        if (mThread != null) mThread.quitSafely();
        super.onDestroy();
    }

    @Override
    public IBinder onBind(Intent intent) {
        return null;
    }
}
