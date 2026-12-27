package com.winlator.inputcontrols;

import android.content.Context;
import android.os.SystemClock;
import android.view.HapticFeedbackConstants;
import android.view.View;

/** Android system haptics; never override accessibility or system vibration settings. */
public final class NexusHaptics {
    private static final String PREFS = "nexus_haptics";
    private long lastPulse;
    public static int level(Context context) {
        return Math.max(0, Math.min(3, context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).getInt("level", 2)));
    }
    public static void save(Context context, int value) {
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit().putInt("level", Math.max(0, Math.min(3, value))).apply();
    }
    public void pulse(View view) {
        int level = level(view.getContext());
        if (level == 0) return;
        long now = SystemClock.uptimeMillis();
        if (now - lastPulse < 45) return;
        lastPulse = now;
        int effect = level == 1 ? HapticFeedbackConstants.CLOCK_TICK
            : level == 2 ? HapticFeedbackConstants.VIRTUAL_KEY : HapticFeedbackConstants.LONG_PRESS;
        view.performHapticFeedback(effect);
    }
}
