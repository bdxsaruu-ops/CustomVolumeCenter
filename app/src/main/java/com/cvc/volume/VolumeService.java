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
public class VolumeService extends Service {
    static VolumeService instance;
    private final Handler handler = new Handler(Looper.getMainLooper());
    private final Runnable hide = this::hidePanel;
    private WindowManager wm;
    private AudioManager am;
    private SharedPreferences sp;
    private ImageView bubble;
    private EdgePanel panel;

    @Override public IBinder onBind(Intent i) { return null; }

    @Override public void onCreate() {
        super.onCreate();
        NotificationManager nm = getSystemService(NotificationManager.class);
        nm.createNotificationChannel(new NotificationChannel("v", "Volume control", NotificationManager.IMPORTANCE_LOW));
        PendingIntent open = PendingIntent.getActivity(this, 0, new Intent(this, MainActivity.class), PendingIntent.FLAG_IMMUTABLE);
        startForeground(1, new Notification.Builder(this, "v").setSmallIcon(R.drawable.ic_media)
                .setContentTitle("Volume control is running").setContentIntent(open).build());
        if (!Settings.canDrawOverlays(this)) { stopSelf(); return; }
        wm = getSystemService(WindowManager.class);
        am = getSystemService(AudioManager.class);
        sp = getSharedPreferences("cvc", MODE_PRIVATE);
        instance = this;
        addBubble();
    }

    @Override public int onStartCommand(Intent i, int flags, int id) { return START_STICKY; }

    private int dp(int v) { return Math.round(v * getResources().getDisplayMetrics().density); }

    private WindowManager.LayoutParams params(int extra) {
        return new WindowManager.LayoutParams(-2, -2, WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY,
                WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE | extra, PixelFormat.TRANSLUCENT);
    }

    private void addBubble() {
        bubble = new ImageView(this);
        bubble.setImageResource(R.drawable.ic_media);
        int size = dp(sp.getInt("bubble", 44)), pad = size / 4;
        bubble.setPadding(pad, pad, pad, pad);
        bubble.setContentDescription("Open volume panel");
        GradientDrawable bg = new GradientDrawable();
        bg.setShape(GradientDrawable.OVAL);
        bg.setColor(sp.getBoolean("dark", true) ? Color.BLACK : Color.WHITE);
        bg.setStroke(dp(2), sp.getInt("accent", 0xFFF2F2F2));
        bubble.setBackground(bg);
        WindowManager.LayoutParams lp = params(0);
        lp.width = lp.height = size;
        lp.gravity = Gravity.TOP | Gravity.LEFT;
        lp.x = sp.getInt("x", 0);
        lp.y = sp.getInt("y", dp(120));
        final float[] d = new float[4];
        final boolean[] moved = {false};
        bubble.setOnTouchListener((v, e) -> {
            if (e.getAction() == MotionEvent.ACTION_DOWN) {
                d[0] = e.getRawX(); d[1] = e.getRawY(); d[2] = lp.x; d[3] = lp.y; moved[0] = false;
            } else if (e.getAction() == MotionEvent.ACTION_MOVE) {
                float dx = e.getRawX() - d[0], dy = e.getRawY() - d[1];
                if (Math.hypot(dx, dy) > dp(8)) moved[0] = true;
                if (moved[0]) { lp.x = (int) (d[2] + dx); lp.y = (int) (d[3] + dy); wm.updateViewLayout(bubble, lp); }
            } else if (e.getAction() == MotionEvent.ACTION_UP) {
                if (moved[0]) sp.edit().putInt("x", lp.x).putInt("y", lp.y).apply();
                else showPanel();
            }
            return true;
        });
        wm.addView(bubble, lp);
    }

    void showPanel() {
        poke();
        if (panel != null) { panel.open(); return; }
        panel = (EdgePanel) LayoutInflater.from(this).inflate(R.layout.panel, null);
        panel.attach(am, sp, this::poke, this::hidePanel);
        WindowManager.LayoutParams lp = params(WindowManager.LayoutParams.FLAG_NOT_TOUCH_MODAL
                | WindowManager.LayoutParams.FLAG_WATCH_OUTSIDE_TOUCH);
        int scale = sp.getInt("scale", 75);
        lp.width = dp(Math.max(220, 220 * scale / 100));
        lp.height = dp(304 * scale / 100);
        lp.gravity = Gravity.LEFT | Gravity.CENTER_VERTICAL;
        wm.addView(panel, lp);
        panel.open();
    }

    void resize() {
        if (panel != null) { wm.removeView(panel); panel = null; }
        wm.removeView(bubble);
        addBubble();
        showPanel();
    }

    private void poke() {
        handler.removeCallbacks(hide);
        handler.postDelayed(hide, 3000);
    }

    void step(int direction) {
        am.adjustStreamVolume(AudioManager.STREAM_MUSIC, direction, 0);
        showPanel();
        panel.showMedia();
    }

    private void hidePanel() {
        handler.removeCallbacks(hide);
        if (panel == null) return;
        final EdgePanel p = panel;
        p.close(() -> {
            if (panel == p) { wm.removeView(p); panel = null; }
        });
    }

    @Override public void onDestroy() {
        handler.removeCallbacksAndMessages(null);
        if (panel != null) { wm.removeView(panel); panel = null; }
        if (bubble != null) wm.removeView(bubble);
        instance = null;
        super.onDestroy();
    }
}
