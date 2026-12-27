package com.cvc.volume;

import android.animation.*;
import android.app.NotificationManager;
import android.content.*;
import android.graphics.*;
import android.graphics.drawable.Drawable;
import android.media.AudioManager;
import android.os.Build;
import android.util.AttributeSet;
import android.view.*;
import android.view.animation.*;
import android.widget.Toast;

public class EdgePanel extends View {
    private static final int[] STREAMS = {AudioManager.STREAM_MUSIC, AudioManager.STREAM_RING, AudioManager.STREAM_NOTIFICATION, AudioManager.STREAM_ALARM};
    private static final int[] STREAM_ICONS = {R.drawable.ic_speaker, R.drawable.ic_ring, R.drawable.ic_bell, R.drawable.ic_alarm};
    private static final String[] STREAM_NAMES = {"MEDIA", "RINGTONE", "NOTIFICATION", "ALARM"};
    private static final int[] RINGER = {AudioManager.RINGER_MODE_SILENT, AudioManager.RINGER_MODE_NORMAL, AudioManager.RINGER_MODE_VIBRATE};
    private static final String[][] NAMES = {{"SILENT", "RING", "VIBRATE"}, {"OFF", "DO NOT DISTURB", "WORK", "MEETING", "SLEEP"}};
    private static final int[][] ICONS = {{R.drawable.ic_bell, R.drawable.ic_bell, R.drawable.ic_vibrate},
            {R.drawable.ic_block, R.drawable.ic_moon, R.drawable.ic_person, R.drawable.ic_badge, R.drawable.ic_bed}};
    private static final int[][] COLORS = {{0xFFFF453A, 0xFF8E8E93, 0xFFFF9F0A}, {0xFF8E8E93, 0xFF5E5CE6, 0xFFBF5AF2, 0xFF40C8E0, 0xFF63E6BE}};
    private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private float d;
    private AudioManager am;
    private SharedPreferences sp;
    private Runnable poke, dismiss;
    private ValueAnimator grow, move;
    private int page, stream, axis;
    private float reveal, width = 78, shown, pos, x0, y0, start;

    public EdgePanel(Context c, AttributeSet a) { super(c, a); }

    void attach(AudioManager a, SharedPreferences s, Runnable onUse, Runnable onDismiss) {
        am = a; sp = s; poke = onUse; dismiss = onDismiss;
        d = getResources().getDisplayMetrics().density * s.getInt("scale", 75) / 100f;
    }

    void open() { slide(1, 380, new OvershootInterpolator(1.2f), null); refresh(); }
    void close(Runnable done) { slide(0, 220, new DecelerateInterpolator(), done); }
    void showMedia() { page = 0; stream = 0; refresh(); }

    private void slide(float to, int ms, TimeInterpolator curve, Runnable done) {
        if (grow != null) grow.cancel();
        grow = ValueAnimator.ofFloat(reveal, to).setDuration(ms);
        grow.setInterpolator(curve);
        grow.addUpdateListener(a -> {
            reveal = (float) a.getAnimatedValue();
            invalidate();
            if (done != null && a.getAnimatedFraction() >= 1) post(done);
        });
        grow.start();
    }

    private void refresh() {
        int m = am.getRingerMode();
        float to = page == 0 ? (float) am.getStreamVolume(STREAMS[stream]) / am.getStreamMaxVolume(STREAMS[stream])
                : page == 2 ? sp.getInt("focus", 0)
                : m == AudioManager.RINGER_MODE_SILENT ? 0 : m == AudioManager.RINGER_MODE_NORMAL ? 1 : 2;
        if (move != null) move.cancel();
        final boolean volume = page == 0;
        move = ValueAnimator.ofFloat(volume ? shown : pos, to).setDuration(220);
        move.addUpdateListener(a -> {
            if (volume) shown = (float) a.getAnimatedValue(); else pos = (float) a.getAnimatedValue();
            invalidate();
        });
        move.start();
    }

    private void icon(Canvas c, int id, float cx, float cy, int color, int alpha) {
        Drawable i = getContext().getDrawable(id).mutate();
        i.setTint(color);
        i.setAlpha(alpha);
        i.setBounds((int) cx - 14, (int) cy - 14, (int) cx + 14, (int) cy + 14);
        i.draw(c);
    }

    private void label(Canvas c, String text) {
        paint.setColor(Color.WHITE);
        paint.setTextSize(Math.max(15, 12 * getResources().getDisplayMetrics().density / d));
        paint.setFakeBoldText(true);
        paint.setShadowLayer(5, 0, 1, 0xAA000000);
        c.drawText(text, width + 14, 157, paint);
        paint.clearShadowLayer();
    }

    @Override protected void onDraw(Canvas c) {
        boolean dark = sp.getBoolean("dark", true);
        int bg = dark ? Color.BLACK : Color.WHITE;
        float target = page == 0 ? 78 : 58;
        width += (target - width) * .25f;
        if (Math.abs(target - width) > .5f) postInvalidateOnAnimation();
        c.scale(d, d);
        float x = width * reveal;
        Path p = new Path();
        p.moveTo(0, 0);
        p.cubicTo(0, 46, x, 12, x, 58);
        p.lineTo(x, 246);
        p.cubicTo(x, 292, 0, 258, 0, 304);
        p.close();
        paint.setColor(bg);
        c.drawPath(p, paint);
        c.translate((reveal - 1) * width, 0);
        if (page == 0) {
            int fill = sp.getInt("accent", 0xFFF2F2F2);
            float r = sp.getInt("radius", 21);
            Path pill = new Path();
            pill.addRoundRect(4, 52, 70, 252, r, r, Path.Direction.CW);
            c.save();
            c.clipPath(pill);
            c.drawColor(dark ? 0xFF3A3A3C : 0xFFD5D6DA);
            paint.setColor(fill);
            c.drawRect(4, 252 - 200 * shown, 70, 252, paint);
            int tint = shown < .14f ? 0xFF8E8E93 : Color.luminance(fill) < .4f ? Color.WHITE : 0xFF636366;
            icon(c, STREAM_ICONS[stream], 37, 228, tint, 255);
            c.restore();
            label(c, STREAM_NAMES[stream]);
            return;
        }
        int w = page - 1;
        for (int i = 0; i < ICONS[w].length; i++) {
            float y = 152 + (i - pos) * 72;
            if (y < 30 || y > 274) continue;
            boolean selected = i == Math.round(pos);
            int color = w == 0 && !selected ? 0xFF8E8E93 : COLORS[w][i];
            icon(c, ICONS[w][i], 27, y, color, Math.abs(i - pos) > 1.2f ? 60 : 255);
            if (w == 0 && i == 0) {
                paint.setStrokeWidth(5);
                paint.setColor(bg);
                c.drawLine(16, y - 13, 40, y + 11, paint);
                paint.setStrokeWidth(2.5f);
                paint.setColor(color);
                c.drawLine(15, y - 12, 39, y + 12, paint);
            }
        }
        label(c, NAMES[w][Math.round(pos)]);
    }

    private void level(float y) {
        int s = STREAMS[stream], max = am.getStreamMaxVolume(s);
        int min = Build.VERSION.SDK_INT >= 28 ? am.getStreamMinVolume(s) : 0;
        int v = Math.max(min, Math.min(max, Math.round((252 - y) / 200 * max)));
        if (move != null) move.cancel();
        try { am.setStreamVolume(s, v, 0); shown = (float) v / max; } catch (SecurityException e) { needDnd(); }
        invalidate();
    }

    private void choose(int i) {
        try {
            if (page == 1) am.setRingerMode(RINGER[i]);
            else {
                NotificationManager nm = getContext().getSystemService(NotificationManager.class);
                if (!nm.isNotificationPolicyAccessGranted()) { needDnd(); refresh(); return; }
                nm.setInterruptionFilter(i == 1 ? NotificationManager.INTERRUPTION_FILTER_PRIORITY
                        : i == 4 ? NotificationManager.INTERRUPTION_FILTER_ALARMS : NotificationManager.INTERRUPTION_FILTER_ALL);
                if (i == 0) am.setRingerMode(AudioManager.RINGER_MODE_NORMAL);
                if (i == 2) am.setRingerMode(AudioManager.RINGER_MODE_VIBRATE);
                if (i == 3) am.setRingerMode(AudioManager.RINGER_MODE_SILENT);
                sp.edit().putInt("focus", i).apply();
            }
        } catch (SecurityException e) { needDnd(); }
        refresh();
    }

    private void needDnd() {
        Toast.makeText(getContext(), "Allow Do Not Disturb access in the app settings", Toast.LENGTH_LONG).show();
    }

    @Override protected void onLayout(boolean changed, int l, int t, int r, int b) {
        if (Build.VERSION.SDK_INT >= 29) setSystemGestureExclusionRects(java.util.Collections.singletonList(
                new Rect(0, (int) (52 * d), (int) (78 * d), (int) (252 * d))));
    }

    @Override public boolean onTouchEvent(MotionEvent e) {
        float x = e.getX() / d, y = e.getY() / d;
        int action = e.getActionMasked();
        if (action == MotionEvent.ACTION_OUTSIDE || (action == MotionEvent.ACTION_DOWN && x > width + 6)) {
            dismiss.run();
            return true;
        }
        poke.run();
        int count = page == 0 ? 0 : ICONS[page - 1].length;
        if (action == MotionEvent.ACTION_DOWN) {
            x0 = x; y0 = y; start = pos; axis = 0;
            if (move != null) move.cancel();
        } else if (action == MotionEvent.ACTION_MOVE) {
            if (axis == 0 && Math.hypot(x - x0, y - y0) > 10) axis = Math.abs(x - x0) > Math.abs(y - y0) ? 1 : 2;
            if (axis == 2 && page == 0) level(y);
            else if (axis == 2) { pos = Math.max(0, Math.min(count - 1, start - (y - y0) / 72)); invalidate(); }
        } else if (action == MotionEvent.ACTION_UP) {
            // Sideways swipe, or a tap on the curved top or bottom, changes the page.
            if (axis == 1 || (axis == 0 && (y0 < 52 || y0 > 252))) {
                page = (page + (axis == 1 && x < x0 ? 2 : 1)) % 3;
                refresh();
            } else if (page == 0) {
                if (axis == 0 && y0 > 205) { stream = (stream + 1) % 4; refresh(); }
                else if (axis == 0) level(y0);
            } else {
                choose(axis == 2 ? Math.round(pos) : Math.max(0, Math.min(count - 1, Math.round(pos + (y0 - 152) / 72))));
            }
        }
        return true;
    }
}
