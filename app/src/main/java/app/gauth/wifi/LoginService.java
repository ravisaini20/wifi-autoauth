package app.gauth.wifi;

import android.app.AlarmManager;
import android.app.Notification;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.app.Service;
import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.content.pm.ServiceInfo;
import android.net.ConnectivityManager;
import android.net.Network;
import android.net.NetworkCapabilities;
import android.net.NetworkRequest;
import android.os.Build;
import android.os.IBinder;
import android.os.PowerManager;

import java.util.Calendar;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

/** Stays in the background, checking when Wi-Fi connects and on a timer. Never turns the screen on. */
public class LoginService extends Service {
    private final ExecutorService worker = Executors.newSingleThreadExecutor();
    private ConnectivityManager.NetworkCallback callback;
    private PowerManager.WakeLock lock;

    static void start(Context c) {
        c.startForegroundService(new Intent(c, LoginService.class));
    }

    @Override
    public void onCreate() {
        super.onCreate();
        getSystemService(NotificationManager.class).createNotificationChannel(
                new NotificationChannel("status", "Status", NotificationManager.IMPORTANCE_LOW));
        lock = getSystemService(PowerManager.class)
                .newWakeLock(PowerManager.PARTIAL_WAKE_LOCK, "gauth:check");

        callback = new ConnectivityManager.NetworkCallback() {
            private boolean captive;

            @Override
            public void onAvailable(Network n) {
                captive = false;
                runCheck();
            }

            @Override
            public void onCapabilitiesChanged(Network n, NetworkCapabilities caps) {
                boolean now = caps.hasCapability(NetworkCapabilities.NET_CAPABILITY_CAPTIVE_PORTAL);
                if (now && !captive) runCheck();
                captive = now;
            }
        };
        getSystemService(ConnectivityManager.class).registerNetworkCallback(
                new NetworkRequest.Builder()
                        .addTransportType(NetworkCapabilities.TRANSPORT_WIFI).build(),
                callback);
    }

    @Override
    public int onStartCommand(Intent intent, int flags, int startId) {
        Notification n = notification("Watching Wi-Fi");
        if (Build.VERSION.SDK_INT >= 34) {
            startForeground(1, n, ServiceInfo.FOREGROUND_SERVICE_TYPE_SPECIAL_USE);
        } else {
            startForeground(1, n);
        }
        if (!Prefs.get(this).getBoolean("enabled", false)) {
            stopSelf();
            return START_NOT_STICKY;
        }
        runCheck();
        return START_STICKY;
    }

    private void runCheck() {
        lock.acquire(60_000);
        worker.execute(() -> {
            try {
                SharedPreferences p = Prefs.get(this);
                if (!p.getBoolean("enabled", false)) return;
                Calendar cal = Calendar.getInstance();
                int now = cal.get(Calendar.HOUR_OF_DAY) * 60 + cal.get(Calendar.MINUTE);
                int start = p.getInt("start", 8 * 60), end = p.getInt("end", 22 * 60);
                boolean active = !p.getBoolean("window", false) || Schedule.inside(now, start, end);
                String status;
                long wait;
                if (active) {
                    status = Portal.check(this);
                    Prefs.log(this, status);
                    wait = Math.max(1, p.getInt("interval", 5));
                } else {
                    status = "Paused outside active hours";
                    wait = Math.max(1, Schedule.minutesUntil(now, start));
                }
                if (!p.getBoolean("enabled", false)) return;
                getSystemService(NotificationManager.class).notify(1, notification(status));
                scheduleIn(wait * 60_000);
            } finally {
                if (lock.isHeld()) lock.release();
            }
        });
    }

    private static PendingIntent alarmIntent(Context c) {
        return PendingIntent.getForegroundService(c, 0, new Intent(c, LoginService.class),
                PendingIntent.FLAG_IMMUTABLE | PendingIntent.FLAG_UPDATE_CURRENT);
    }

    private void scheduleIn(long millis) {
        AlarmManager am = getSystemService(AlarmManager.class);
        long at = System.currentTimeMillis() + millis;
        if (Build.VERSION.SDK_INT < 31 || am.canScheduleExactAlarms()) {
            am.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, at, alarmIntent(this));
        } else {
            am.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, at, alarmIntent(this));
        }
    }

    static void stop(Context c) {
        c.getSystemService(AlarmManager.class).cancel(alarmIntent(c));
        c.stopService(new Intent(c, LoginService.class));
    }

    private Notification notification(String text) {
        PendingIntent open = PendingIntent.getActivity(this, 0,
                new Intent(this, MainActivity.class), PendingIntent.FLAG_IMMUTABLE);
        return new Notification.Builder(this, "status")
                .setSmallIcon(R.drawable.icon)
                .setContentTitle("WiFi AutoAuth")
                .setContentText(text)
                .setContentIntent(open)
                .setOngoing(true)
                .setOnlyAlertOnce(true)
                .build();
    }

    @Override
    public void onDestroy() {
        getSystemService(ConnectivityManager.class).unregisterNetworkCallback(callback);
        worker.shutdown();
        super.onDestroy();
    }

    @Override
    public IBinder onBind(Intent intent) {
        return null;
    }
}
