package com.winlator.inputcontrols;

import android.content.Context;
import android.content.SharedPreferences;

/** Local touch-only calibration keyed by the active controls profile. */
public final class NexusTouchTuning {
    private static final String PREFS = "nexus_touch_tuning";
    public final float sensitivity, deadzone, dpadThreshold;
    public final boolean configured;

    private NexusTouchTuning(float sensitivity, float deadzone, float dpadThreshold, boolean configured) {
        this.sensitivity = sensitivity;
        this.deadzone = deadzone;
        this.dpadThreshold = dpadThreshold;
        this.configured = configured;
    }

    public static NexusTouchTuning load(Context context, ControlsProfile profile) {
        if (profile == null) return new NexusTouchTuning(1f, 0.15f, 0.30f, false);
        SharedPreferences prefs = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE);
        String key = profile.id + ":";
        return new NexusTouchTuning(
            clamp(prefs.getFloat(key + "sensitivity", 1f), 0.5f, 2f, 1f),
            clamp(prefs.getFloat(key + "deadzone", 0.15f), 0f, 0.4f, 0.15f),
            clamp(prefs.getFloat(key + "dpad", 0.30f), 0.10f, 0.60f, 0.30f),
            prefs.getBoolean(key + "configured", false)
        );
    }

    public static void save(Context context, ControlsProfile profile, float sensitivity, float deadzone, float dpadThreshold) {
        if (profile == null) return;
        String key = profile.id + ":";
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit()
            .putFloat(key + "sensitivity", clamp(sensitivity, 0.5f, 2f, 1f))
            .putFloat(key + "deadzone", clamp(deadzone, 0f, 0.4f, 0.15f))
            .putFloat(key + "dpad", clamp(dpadThreshold, 0.10f, 0.60f, 0.30f))
            .putBoolean(key + "configured", true).apply();
    }

    public float axis(float value) {
        float magnitude = Math.abs(value);
        if (magnitude <= deadzone) return 0f;
        return Math.copySign(Math.min(1f, (magnitude - deadzone) / (1f - deadzone) * sensitivity), value);
    }

    public boolean dpad(float value, boolean wasActive) {
        return value >= (wasActive ? Math.max(0.05f, dpadThreshold - 0.05f) : dpadThreshold);
    }

    private static float clamp(float value, float min, float max, float fallback) {
        return Float.isFinite(value) ? Math.max(min, Math.min(max, value)) : fallback;
    }
}
