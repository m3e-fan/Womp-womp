package com.example.pixelbar;

import android.app.Notification;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.Service;
import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.content.IntentFilter;
import android.content.SharedPreferences;
import android.content.pm.ServiceInfo;
import android.graphics.PixelFormat;
import android.net.ConnectivityManager;
import android.net.Network;
import android.net.NetworkCapabilities;
import android.os.BatteryManager;
import android.os.Build;
import android.os.IBinder;
import android.provider.Settings;
import android.view.Gravity;
import android.view.WindowManager;

import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.Locale;
import java.util.TimeZone;

public class OverlayService extends Service {
    private WindowManager wm;
    private BarView view;
    private SharedPreferences prefs;
    private ConnectivityManager cm;
    private ConnectivityManager.NetworkCallback cb;
    private final SimpleDateFormat fmt = new SimpleDateFormat("h:mm EEE, MMM d", Locale.US);

    private final BroadcastReceiver rx = new BroadcastReceiver() {
        @Override public void onReceive(Context c, Intent i) { handle(i); }
    };
    private final SharedPreferences.OnSharedPreferenceChangeListener pl = (sp, k) -> applyPrefs();

    private void handle(Intent i) {
        if (i != null && Intent.ACTION_BATTERY_CHANGED.equals(i.getAction())) {
            int l = i.getIntExtra(BatteryManager.EXTRA_LEVEL, -1);
            int s = i.getIntExtra(BatteryManager.EXTRA_SCALE, 100);
            if (l >= 0) view.battery = l * 100 / s;
        }
        fmt.setTimeZone(TimeZone.getDefault());
        view.time = fmt.format(new Date());
        view.invalidate();
    }

    private void applyPrefs() {
        if (view == null) return;
        view.bg = prefs.getBoolean("bg", true);
        view.dark = prefs.getBoolean("dark", false);
        view.invalidate();
    }

    @Override
    public int onStartCommand(Intent intent, int flags, int startId) {
        NotificationManager nm = getSystemService(NotificationManager.class);
        nm.createNotificationChannel(new NotificationChannel("bar", "Status bar overlay", NotificationManager.IMPORTANCE_MIN));
        Notification n = new Notification.Builder(this, "bar")
                .setContentTitle("Pixel status bar")
                .setContentText("Overlay is running")
                .setSmallIcon(android.R.drawable.ic_dialog_info)
                .build();
        if (Build.VERSION.SDK_INT >= 34) {
            startForeground(1, n, ServiceInfo.FOREGROUND_SERVICE_TYPE_SPECIAL_USE);
        } else {
            startForeground(1, n);
        }
        if (view == null) setup();
        return START_STICKY;
    }

    private void setup() {
        if (!Settings.canDrawOverlays(this)) { stopSelf(); return; }
        prefs = getSharedPreferences("bar", MODE_PRIVATE);
        wm = (WindowManager) getSystemService(WINDOW_SERVICE);
        view = new BarView(this);
        applyPrefs();

        int id = getResources().getIdentifier("status_bar_height", "dimen", "android");
        int h = id > 0 ? getResources().getDimensionPixelSize(id)
                : (int) (28 * getResources().getDisplayMetrics().density);
        WindowManager.LayoutParams lp = new WindowManager.LayoutParams(
                WindowManager.LayoutParams.MATCH_PARENT, h,
                WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY,
                WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE
                        | WindowManager.LayoutParams.FLAG_NOT_TOUCHABLE
                        | WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN
                        | WindowManager.LayoutParams.FLAG_LAYOUT_NO_LIMITS,
                PixelFormat.TRANSLUCENT);
        lp.gravity = Gravity.TOP | Gravity.START;
        lp.y = h;
        if (Build.VERSION.SDK_INT >= 28) {
            lp.layoutInDisplayCutoutMode = WindowManager.LayoutParams.LAYOUT_IN_DISPLAY_CUTOUT_MODE_SHORT_EDGES;
        }
        wm.addView(view, lp);

        IntentFilter f = new IntentFilter();
        f.addAction(Intent.ACTION_TIME_TICK);
        f.addAction(Intent.ACTION_TIME_CHANGED);
        f.addAction(Intent.ACTION_TIMEZONE_CHANGED);
        f.addAction(Intent.ACTION_BATTERY_CHANGED);
        Intent sticky = registerReceiver(rx, f);
        handle(sticky);

        prefs.registerOnSharedPreferenceChangeListener(pl);

        cm = (ConnectivityManager) getSystemService(CONNECTIVITY_SERVICE);
        cb = new ConnectivityManager.NetworkCallback() {
            @Override public void onCapabilitiesChanged(Network net, NetworkCapabilities caps) {
                view.wifi = caps.hasTransport(NetworkCapabilities.TRANSPORT_WIFI);
                view.postInvalidate();
            }
            @Override public void onLost(Network net) {
                view.wifi = false;
                view.postInvalidate();
            }
        };
        cm.registerDefaultNetworkCallback(cb);
    }

    @Override
    public void onDestroy() {
        try { unregisterReceiver(rx); } catch (Exception ignored) {}
        if (prefs != null) prefs.unregisterOnSharedPreferenceChangeListener(pl);
        if (cm != null && cb != null) { try { cm.unregisterNetworkCallback(cb); } catch (Exception ignored) {} }
        if (wm != null && view != null) { try { wm.removeView(view); } catch (Exception ignored) {} }
        view = null;
        super.onDestroy();
    }

    @Override public IBinder onBind(Intent intent) { return null; }
} 
