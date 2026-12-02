package com.winlator.cmod.widget.hud;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.RectF;
import android.graphics.Typeface;

import com.winlator.cmod.R;
import com.winlator.cmod.widget.WinlatorHUD;

import java.util.ArrayList;
import java.util.List;

/** MSI Afterburner OSD: black panel, monospaced white values, rows aligned right. */
public final class AfterburnerStyle implements HudStyle {
    public static final String ID = "afterburner";

    private static final class Row {
        final String label;
        final String value;
        Row(String label, String value) { this.label = label; this.value = value; }
    }

    private final Paint labelPaint = new Paint(Paint.ANTI_ALIAS_FLAG | Paint.SUBPIXEL_TEXT_FLAG);
    private final Paint valuePaint = new Paint(Paint.ANTI_ALIAS_FLAG | Paint.SUBPIXEL_TEXT_FLAG);
    private final Paint bgPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final RectF bounds = new RectF();
    private final int backgroundColor;

    public AfterburnerStyle(Context context) {
        backgroundColor = context.getColor(R.color.hud_afterburner_bg);
        labelPaint.setColor(context.getColor(R.color.hud_afterburner_label));
        valuePaint.setColor(context.getColor(R.color.hud_afterburner_text));
        Typeface mono = Typeface.create(Typeface.MONOSPACE, Typeface.NORMAL);
        labelPaint.setTypeface(mono);
        valuePaint.setTypeface(mono);
        bgPaint.setStyle(Paint.Style.FILL);
    }

    @Override public String id() { return ID; }
    @Override public int titleRes() { return R.string.hud_style_afterburner; }

    private void configure(HudSnapshot s) {
        labelPaint.setTextSize(s.textSize);
        valuePaint.setTextSize(s.textSize);
    }

    private List<Row> rows(HudSnapshot s) {
        List<Row> rows = new ArrayList<>();
        if (s.has(WinlatorHUD.SHOW_RENDERER)) rows.add(new Row("RENDER", s.renderer));
        if (s.has(WinlatorHUD.SHOW_GPU_NAME) && !s.gpuName.isEmpty()) rows.add(new Row("GPU NAME", s.gpuName));
        if (s.has(WinlatorHUD.SHOW_GPU_USAGE)) rows.add(new Row("GPU", s.gpu));
        if (s.has(WinlatorHUD.SHOW_CPU_USAGE | WinlatorHUD.SHOW_CPU_TEMP)) {
            StringBuilder value = new StringBuilder();
            if (s.has(WinlatorHUD.SHOW_CPU_USAGE)) value.append(s.cpuUsage);
            if (s.has(WinlatorHUD.SHOW_CPU_TEMP)) {
                if (value.length() > 0) value.append(' ');
                value.append(s.cpuTemp);
            }
            rows.add(new Row("CPU", value.toString()));
        }
        if (s.has(WinlatorHUD.SHOW_RAM)) rows.add(new Row("RAM", s.ram));
        if (s.has(WinlatorHUD.SHOW_POWER)) {
            String value = s.power;
            if (s.has(WinlatorHUD.SHOW_CHARGE_STATE) && s.charging) value += " CHG";
            rows.add(new Row("PWR", value));
        } else if (s.has(WinlatorHUD.SHOW_CHARGE_STATE) && s.charging) {
            rows.add(new Row("CHG", "YES"));
        }
        if (s.has(WinlatorHUD.SHOW_BATTERY_TEMP)) rows.add(new Row("BAT", s.batteryTemp));
        if (s.has(WinlatorHUD.SHOW_FPS)) rows.add(new Row("FPS", s.fps + s.generatedFps));
        return rows;
    }

    private float lineHeight(HudSnapshot s) {
        return Math.max(s.textSize * 1.45f, s.textSize + s.padding);
    }

    @Override
    public void draw(Canvas canvas, HudSnapshot s) {
        configure(s);
        List<Row> rows = rows(s);
        if (rows.isEmpty()) return;

        float lineHeight = lineHeight(s);
        float width = measureWidth(s, s.viewWidth);
        float height = rows.size() * lineHeight + s.padding * 2f;
        bounds.set(0, 0, width, height);
        drawBackground(canvas, bounds, HudColorScale.withAlpha(backgroundColor, s.alpha), 0f, bgPaint);

        float right = width - s.padding;
        for (int i = 0; i < rows.size(); i++) {
            Row row = rows.get(i);
            float baseline = s.padding + s.textSize + i * lineHeight;
            drawText(canvas, row.label, s.padding, baseline, labelPaint);
            float valueX = right - valuePaint.measureText(row.value);
            drawText(canvas, row.value, valueX, baseline, valuePaint);
        }
    }

    @Override
    public int measureWidth(HudSnapshot s, int maxWidth) {
        configure(s);
        List<Row> rows = rows(s);
        float labelWidth = 0f;
        float valueWidth = 0f;
        for (Row row : rows) {
            labelWidth = Math.max(labelWidth, labelPaint.measureText(row.label));
            valueWidth = Math.max(valueWidth, valuePaint.measureText(row.value));
        }
        float gap = Math.max(s.textSize * 0.9f, s.padding);
        float width = s.padding * 2f + labelWidth + gap + valueWidth;
        return (int) Math.ceil(Math.max(1f, width));
    }

    @Override
    public int measureHeight(HudSnapshot s, int maxWidth) {
        configure(s);
        int rows = Math.max(1, rows(s).size());
        return (int) Math.ceil(rows * lineHeight(s) + s.padding * 2f);
    }
}
