package com.winlator.cmod.widget.hud;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.graphics.RectF;
import android.graphics.Typeface;

import com.winlator.cmod.R;
import com.winlator.cmod.widget.WinlatorHUD;

import java.util.ArrayList;
import java.util.List;

/**
 * Green-phosphor terminal look. Android's monospaced face is rendered without
 * anti-aliasing plus scanlines, giving a pixel CRT feel without shipping a font.
 * A real pixel TTF can be dropped in assets/fonts and loaded here later.
 */
public final class RetroStyle implements HudStyle {
    public static final String ID = "retro";

    private final Paint textPaint = new Paint();
    private final Paint dimPaint = new Paint();
    private final Paint bgPaint = new Paint();
    private final Paint borderPaint = new Paint();
    private final Paint scanPaint = new Paint();
    private final RectF bounds = new RectF();
    private final int backgroundColor;
    private final int textColor;
    private final int borderColor;

    public RetroStyle(Context context) {
        backgroundColor = context.getColor(R.color.hud_retro_bg);
        textColor = context.getColor(R.color.hud_retro_text);
        borderColor = context.getColor(R.color.hud_retro_border);
        Typeface mono = Typeface.create(Typeface.MONOSPACE, Typeface.BOLD);
        textPaint.setTypeface(mono);
        textPaint.setColor(textColor);
        textPaint.setAntiAlias(false);
        textPaint.setDither(true);
        dimPaint.setTypeface(mono);
        dimPaint.setColor(context.getColor(R.color.hud_retro_dim));
        dimPaint.setAntiAlias(false);
        bgPaint.setStyle(Paint.Style.FILL);
        borderPaint.setStyle(Paint.Style.STROKE);
        borderPaint.setStrokeWidth(Math.max(1f, context.getResources().getDisplayMetrics().density));
        borderPaint.setColor(borderColor);
        borderPaint.setAntiAlias(false);
        scanPaint.setColor(context.getColor(R.color.hud_retro_scan));
        scanPaint.setStyle(Paint.Style.FILL);
    }

    @Override public String id() { return ID; }
    @Override public int titleRes() { return R.string.hud_style_retro; }

    private void configure(HudSnapshot s) {
        textPaint.setTextSize(s.textSize);
        dimPaint.setTextSize(s.textSize);
        borderPaint.setStrokeWidth(Math.max(1f, s.density));
    }

    private List<String> lines(HudSnapshot s) {
        List<String> lines = new ArrayList<>();
        if (s.has(WinlatorHUD.SHOW_RENDERER)) lines.add("> RENDER " + s.renderer);
        if (s.has(WinlatorHUD.SHOW_GPU_NAME) && !s.gpuName.isEmpty()) lines.add("> DEVICE " + s.gpuName);
        if (s.has(WinlatorHUD.SHOW_GPU_USAGE)) lines.add("> GPU    " + s.gpu);
        if (s.has(WinlatorHUD.SHOW_CPU_USAGE | WinlatorHUD.SHOW_CPU_TEMP)) {
            StringBuilder value = new StringBuilder("> CPU    ");
            if (s.has(WinlatorHUD.SHOW_CPU_USAGE)) value.append(s.cpuUsage);
            if (s.has(WinlatorHUD.SHOW_CPU_TEMP)) {
                if (s.has(WinlatorHUD.SHOW_CPU_USAGE)) value.append(' ');
                value.append(s.cpuTemp);
            }
            lines.add(value.toString());
        }
        if (s.has(WinlatorHUD.SHOW_RAM)) lines.add("> RAM    " + s.ram);
        if (s.has(WinlatorHUD.SHOW_POWER)) {
            String value = s.power;
            if (s.has(WinlatorHUD.SHOW_CHARGE_STATE) && s.charging) value += " CHG";
            lines.add("> PWR    " + value);
        } else if (s.has(WinlatorHUD.SHOW_CHARGE_STATE) && s.charging) {
            lines.add("> CHG    YES");
        }
        if (s.has(WinlatorHUD.SHOW_BATTERY_TEMP)) lines.add("> BAT    " + s.batteryTemp);
        if (s.has(WinlatorHUD.SHOW_FPS)) lines.add("> FPS    " + s.fps + s.generatedFps);
        return lines;
    }

    private float lineHeight(HudSnapshot s) {
        return Math.max(s.textSize * 1.35f, s.textSize + s.padding * 0.5f);
    }

    @Override
    public void draw(Canvas canvas, HudSnapshot s) {
        configure(s);
        List<String> lines = lines(s);
        if (lines.isEmpty()) return;

        float lineHeight = lineHeight(s);
        float width = measureWidth(s, s.viewWidth);
        float height = lines.size() * lineHeight + s.padding * 2f;
        bounds.set(0, 0, width, height);
        drawBackground(canvas, bounds, HudColorScale.withAlpha(backgroundColor, s.alpha), 0f, bgPaint);

        // CRT scanlines are deliberately cheap: one horizontal hairline every 3 px.
        float step = Math.max(3f, s.density * 3f);
        for (float y = 1f; y < height; y += step) {
            canvas.drawRect(0f, y, width, y + 1f, scanPaint);
        }

        borderPaint.setColor(HudColorScale.withAlpha(borderColor, s.alpha));
        canvas.drawRect(0.5f, 0.5f, width - 0.5f, height - 0.5f, borderPaint);

        for (int i = 0; i < lines.size(); i++) {
            float baseline = s.padding + s.textSize + i * lineHeight;
            drawText(canvas, lines.get(i), s.padding, baseline, textPaint);
        }
    }

    @Override
    public int measureWidth(HudSnapshot s, int maxWidth) {
        configure(s);
        float width = 0f;
        for (String line : lines(s)) width = Math.max(width, textPaint.measureText(line));
        width += s.padding * 2f;
        if (maxWidth > 0 && width > maxWidth) width = maxWidth;
        return (int) Math.ceil(Math.max(1f, width));
    }

    @Override
    public int measureHeight(HudSnapshot s, int maxWidth) {
        configure(s);
        int rows = Math.max(1, lines(s).size());
        return (int) Math.ceil(rows * lineHeight(s) + s.padding * 2f);
    }
}
