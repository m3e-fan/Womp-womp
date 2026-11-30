package com.example.pixelbar;

import android.Manifest;
import android.app.Activity;
import android.content.Intent;
import android.content.SharedPreferences;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.provider.Settings;
import android.widget.LinearLayout;
import android.widget.Switch;
import android.widget.TextView;

public class MainActivity extends Activity {
    private SharedPreferences prefs;
    private Switch sOn, sBg, sDark;
    private TextView note;
    private boolean sync = false;
    private float d;

    private Switch sw(LinearLayout root, String text) {
        Switch s = new Switch(this);
        s.setText(text);
        s.setTextSize(18);
        s.setPadding(0, (int) (14 * d), 0, (int) (14 * d));
        root.addView(s);
        return s;
    }

    @Override
    protected void onCreate(Bundle b) {
        super.onCreate(b);
        d = getResources().getDisplayMetrics().density;
        prefs = getSharedPreferences("bar", MODE_PRIVATE);

        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        int pad = (int) (24 * d);
        root.setPadding(pad, (int) (64 * d), pad, pad);

        TextView title = new TextView(this);
        title.setText("Pixel status bar");
        title.setTextSize(26);
        root.addView(title);

        note = new TextView(this);
        note.setTextSize(14);
        note.setPadding(0, (int) (8 * d), 0, (int) (16 * d));
        root.addView(note);

        sOn = sw(root, "Show overlay");
        sBg = sw(root, "Background");
        sDark = sw(root, "Dark icons and text");
        setContentView(root);

        sBg.setOnCheckedChangeListener((v, c) -> { if (!sync) prefs.edit().putBoolean("bg", c).apply(); });
        sDark.setOnCheckedChangeListener((v, c) -> { if (!sync) prefs.edit().putBoolean("dark", c).apply(); });
        sOn.setOnCheckedChangeListener((v, c) -> {
            if (sync) return;
            if (c) {
                if (!Settings.canDrawOverlays(this)) {
                    sync = true; sOn.setChecked(false); sync = false;
                    startActivity(new Intent(Settings.ACTION_MANAGE_OVERLAY_PERMISSION,
                            Uri.parse("package:" + getPackageName())));
                    return;
                }
                if (Build.VERSION.SDK_INT >= 33
                        && checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS) != android.content.pm.PackageManager.PERMISSION_GRANTED) {
                    requestPermissions(new String[]{Manifest.permission.POST_NOTIFICATIONS}, 1);
                }
                prefs.edit().putBoolean("on", true).apply();
                startForegroundService(new Intent(this, OverlayService.class));
            } else {
                prefs.edit().putBoolean("on", false).apply();
                stopService(new Intent(this, OverlayService.class));
            }
        });
    }

    @Override
    protected void onResume() {
        super.onResume();
        boolean can = Settings.canDrawOverlays(this);
        sync = true;
        sOn.setChecked(prefs.getBoolean("on", false) && can);
        sBg.setChecked(prefs.getBoolean("bg", true));
        sDark.setChecked(prefs.getBoolean("dark", false));
        sync = false;
        note.setText(can ? "Overlay permission is on."
                : "Turn on \"Show overlay\" to allow drawing over other apps.");
    }
} 
