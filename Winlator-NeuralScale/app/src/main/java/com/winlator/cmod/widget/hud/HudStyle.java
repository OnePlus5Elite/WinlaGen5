package com.winlator.cmod.widget.hud;

import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.RectF;
import android.graphics.drawable.Drawable;

import androidx.annotation.StringRes;

/**
 * Rendering contract for the in-game performance HUD.
 *
 * <p>Implementations only receive a {@link HudSnapshot}; they must not measure FPS,
 * read sysfs, or mutate preferences. Register new styles in {@link HudStyleFactory}.
 * The default helpers are intentionally small so a new style can start by overriding
 * only {@link #draw(Canvas, HudSnapshot)} and the two measure methods.</p>
 */
public interface HudStyle {
    String id();

    @StringRes
    int titleRes();

    void draw(Canvas canvas, HudSnapshot snapshot);

    int measureWidth(HudSnapshot snapshot, int maxWidth);

    int measureHeight(HudSnapshot snapshot, int maxWidth);

    default void drawBackground(Canvas canvas, RectF bounds, int color, float radius, Paint paint) {
        paint.setStyle(Paint.Style.FILL);
        paint.setColor(color);
        if (radius > 0f) canvas.drawRoundRect(bounds, radius, radius, paint);
        else canvas.drawRect(bounds, paint);
    }

    default void drawText(Canvas canvas, String text, float x, float y, Paint paint) {
        if (text != null && !text.isEmpty()) canvas.drawText(text, x, y, paint);
    }

    default void drawIcon(Canvas canvas, Drawable icon, RectF bounds, int tint) {
        if (icon == null) return;
        icon.setBounds((int) bounds.left, (int) bounds.top, (int) bounds.right, (int) bounds.bottom);
        icon.setTint(tint);
        icon.draw(canvas);
    }
}
