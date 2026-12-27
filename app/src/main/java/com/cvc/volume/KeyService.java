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
public class KeyService extends AccessibilityService {
    private final Handler handler = new Handler(Looper.getMainLooper());
    private int direction;
    private boolean holding;
    private final Runnable repeat = new Runnable() {
        @Override public void run() {
            if (VolumeService.instance == null) return;
            VolumeService.instance.step(direction);
            handler.postDelayed(this, 100);
        }
    };
    @Override protected boolean onKeyEvent(KeyEvent e) {
        int k = e.getKeyCode();
        if (k != KeyEvent.KEYCODE_VOLUME_UP && k != KeyEvent.KEYCODE_VOLUME_DOWN) return false;
        if (e.getAction() == KeyEvent.ACTION_UP) {
            handler.removeCallbacks(repeat);
            boolean mine = holding;
            holding = false;
            return mine;
        }
        // Calls, ringing and screen-off keep the system behaviour.
        if (VolumeService.instance == null || getSystemService(AudioManager.class).getMode() != AudioManager.MODE_NORMAL
                || !getSystemService(PowerManager.class).isInteractive()) return false;
        if (e.getRepeatCount() == 0) {
            holding = true;
            direction = k == KeyEvent.KEYCODE_VOLUME_UP ? AudioManager.ADJUST_RAISE : AudioManager.ADJUST_LOWER;
            VolumeService.instance.step(direction);
            handler.removeCallbacks(repeat);
            handler.postDelayed(repeat, 450);
        }
        return true;
    }
    @Override public void onAccessibilityEvent(AccessibilityEvent e) { }
    @Override public void onInterrupt() { handler.removeCallbacks(repeat); }
}
