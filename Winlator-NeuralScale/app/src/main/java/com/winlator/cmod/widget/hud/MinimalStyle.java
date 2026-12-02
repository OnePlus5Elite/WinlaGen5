package com.winlator.cmod.widget.hud;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.graphics.Typeface;

import com.winlator.cmod.R;
import com.winlator.cmod.widget.WinlatorHUD;

/** Only the FPS counter, large and without a panel. */
public final class MinimalStyle implements HudStyle {
    public static final String ID = "minimal";

    private final Paint fpsPaint = new Paint(Paint.ANTI_ALIAS_FLAG | Paint.SUBPIXEL_TEXT_FLAG);
    private final Paint labelPaint = new Paint(Paint.ANTI_ALIAS_FLAG | Paint.SUBPIXEL_TEXT_FLAG);
    private final float configuredFpsSize;

    public MinimalStyle(Context context) {
        configuredFpsSize = context.getResources().getDimension(R.dimen.hud_minimal_fps_text_size);
        Typeface mono = Typeface.create(Typeface.MONOSPACE, Typeface.BOLD);
        fpsPaint.setTypeface(mono);
        fpsPaint.setColor(context.getColor(R.color.hud_minimal_fps));
        labelPaint.setTypeface(mono);
        labelPaint.setColor(context.getColor(R.color.hud_minimal_label));
        fpsPaint.setShadowLayer(4f, 0f, 1f, Color.BLACK);
        labelPaint.setShadowLayer(3f, 0f, 1f, Color.BLACK);
    }

    @Override public String id() { return ID; }
    @Override public int titleRes() { return R.string.hud_style_minimal; }

    private void configure(HudSnapshot s) {
        float size = Math.max(configuredFpsSize, s.textSize * 2.4f);
        fpsPaint.setTextSize(size);
        labelPaint.setTextSize(size * 0.32f);
    }

    @Override
    public void draw(Canvas canvas, HudSnapshot s) {
        if (!s.has(WinlatorHUD.SHOW_FPS)) return;
        configure(s);
        float top = Math.max(s.padding, -fpsPaint.ascent());
        drawText(canvas, s.fps, 0f, top, fpsPaint);
        float labelX = fpsPaint.measureText(s.fps) + s.textSize * 0.25f;
        drawText(canvas, "FPS", labelX, top, labelPaint);
    }

    @Override
    public int measureWidth(HudSnapshot s, int maxWidth) {
        if (!s.has(WinlatorHUD.SHOW_FPS)) return 1;
        configure(s);
        return (int) Math.ceil(fpsPaint.measureText(s.fps) + s.textSize * 0.25f
                + labelPaint.measureText("FPS"));
    }

    @Override
    public int measureHeight(HudSnapshot s, int maxWidth) {
        if (!s.has(WinlatorHUD.SHOW_FPS)) return 1;
        configure(s);
        return (int) Math.ceil(fpsPaint.descent() - fpsPaint.ascent() + s.padding);
    }
}
