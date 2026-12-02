package com.winlator.cmod.widget.hud;

import android.content.Context;
import android.graphics.Color;

import com.winlator.cmod.R;

/** Shared green/yellow/red thresholds used by MangoHUD and Pill. */
final class HudColorScale {
    private final int good;
    private final int warn;
    private final int bad;

    HudColorScale(Context context) {
        good = context.getColor(R.color.hud_mango_good);
        warn = context.getColor(R.color.hud_mango_warn);
        bad = context.getColor(R.color.hud_mango_bad);
    }

    int worst(int a, int b) {
        return severity(a) >= severity(b) ? a : b;
    }

    private int severity(int color) {
        if (color == bad) return 3;
        if (color == warn) return 2;
        if (color == good) return 1;
        return 0;
    }

    int good() { return good; }

    int percent(int value) {
        if (value < 0) return Color.LTGRAY;
        if (value >= 85) return bad;
        if (value >= 60) return warn;
        return good;
    }

    int temperature(int celsius) {
        if (celsius <= 0) return Color.LTGRAY;
        if (celsius >= 80) return bad;
        if (celsius >= 65) return warn;
        return good;
    }

    int fps(int value) {
        if (value <= 0) return bad;
        if (value < 30) return bad;
        if (value < 50) return warn;
        return good;
    }

    static int withAlpha(int color, float factor) {
        int alpha = Math.max(0, Math.min(255, Math.round(Color.alpha(color) * factor)));
        return Color.argb(alpha, Color.red(color), Color.green(color), Color.blue(color));
    }

    int power(int milliwatts) {
        if (milliwatts <= 0) return good;
        if (milliwatts >= 9000) return bad;
        if (milliwatts >= 6000) return warn;
        return good;
    }
}
