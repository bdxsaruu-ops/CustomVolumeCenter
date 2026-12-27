package com.cvc.volume;
import android.accessibilityservice.AccessibilityService;
import android.accessibilityservice.AccessibilityServiceInfo;
import android.animation.ValueAnimator;
import android.app.*;
import android.content.*;
import android.content.res.ColorStateList;
import android.graphics.*;
import android.graphics.drawable.*;
import android.media.AudioManager;
import android.net.Uri;
import android.os.*;
import android.provider.Settings;
import android.util.AttributeSet;
import android.view.*;
import android.view.accessibility.AccessibilityEvent;
import android.view.animation.DecelerateInterpolator;
import android.widget.*;
public class MainActivity extends Activity {
    private SharedPreferences sp;

    @Override protected void onCreate(Bundle b) {
        sp = getSharedPreferences("cvc", MODE_PRIVATE);
        boolean dark = sp.getBoolean("dark", true);
        setTheme(dark ? android.R.style.Theme_Material_NoActionBar : android.R.style.Theme_Material_Light_NoActionBar);
        super.onCreate(b);
        setContentView(R.layout.main);
        if (Build.VERSION.SDK_INT >= 33) requestPermissions(new String[]{"android.permission.POST_NOTIFICATIONS"}, 1);
        click(R.id.overlay, () -> startActivity(new Intent(Settings.ACTION_MANAGE_OVERLAY_PERMISSION, Uri.parse("package:" + getPackageName()))));
        click(R.id.dnd, () -> startActivity(new Intent(Settings.ACTION_NOTIFICATION_POLICY_ACCESS_SETTINGS)));
        click(R.id.keys, () -> new AlertDialog.Builder(this).setTitle("Volume button access")
                .setMessage("The accessibility service reads only the volume keys, to show this panel instead of the system one. It reads no screen content and sends nothing.")
                .setPositiveButton("Open settings", (d, w) -> startActivity(new Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS)))
                .setNegativeButton("Cancel", null).show());
        click(R.id.start, this::start);
        click(R.id.preview, () -> {
            if (VolumeService.instance != null) VolumeService.instance.showPanel();
            else Toast.makeText(this, "Start the floating control first", Toast.LENGTH_SHORT).show();
        });
        click(R.id.stop, () -> stopService(new Intent(this, VolumeService.class)));
        Switch sw = findViewById(R.id.dark);
        sw.setChecked(dark);
        sw.setOnCheckedChangeListener((v, on) -> { sp.edit().putBoolean("dark", on).apply(); restart(); recreate(); });
        SeekBar radius = findViewById(R.id.radius);
        radius.setProgress(sp.getInt("radius", 21));
        radius.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener() {
            public void onProgressChanged(SeekBar s, int v, boolean user) { sp.edit().putInt("radius", v).apply(); }
            public void onStartTrackingTouch(SeekBar s) { }
            public void onStopTrackingTouch(SeekBar s) { restart(); }
        });
        sizeBar(R.id.panelSize, "scale", 50, 75);
        sizeBar(R.id.iconSize, "bubble", 32, 44);
        LinearLayout colors = findViewById(R.id.colors);
        for (int color : new int[]{0xFFF5F5F5, 0xFF5E5CE6, 0xFFBF5AF2, 0xFF40C8E0, 0xFFFF453A}) {
            Button button = new Button(this);
            button.setBackgroundTintList(ColorStateList.valueOf(color));
            button.setContentDescription("Accent " + Integer.toHexString(color));
            button.setOnClickListener(v -> { sp.edit().putInt("accent", color).apply(); restart(); });
            colors.addView(button, new LinearLayout.LayoutParams(0, -2, 1));
        }
    }

    private void sizeBar(int id, String key, int min, int fallback) {
        SeekBar bar = findViewById(id);
        bar.setProgress(sp.getInt(key, fallback) - min);
        bar.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener() {
            public void onProgressChanged(SeekBar s, int v, boolean user) { sp.edit().putInt(key, min + v).apply(); }
            public void onStartTrackingTouch(SeekBar s) { }
            public void onStopTrackingTouch(SeekBar s) {
                if (VolumeService.instance != null) VolumeService.instance.resize();
            }
        });
    }

    private void click(int id, Runnable r) { findViewById(id).setOnClickListener(v -> r.run()); }

    private void start() {
        if (!Settings.canDrawOverlays(this)) { Toast.makeText(this, "Allow display over other apps first", Toast.LENGTH_SHORT).show(); return; }
        startForegroundService(new Intent(this, VolumeService.class));
    }

    private void restart() {
        if (VolumeService.instance == null) return;
        stopService(new Intent(this, VolumeService.class));
        new Handler(Looper.getMainLooper()).postDelayed(() -> startForegroundService(new Intent(getApplicationContext(), VolumeService.class)), 300);
    }
}
