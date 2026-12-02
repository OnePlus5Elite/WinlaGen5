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

/** MangoHUD-like compact horizontal strip with green/yellow/red values. */
public final class MangoHudStyle implements HudStyle {
    public static final String ID = "mangohud";

    private static final class Item {
        final String label;
        final String value;
        final int color;
        Item(String label, String value, int color) {
            this.label = label;
            this.value = value;
            this.color = color;
        }
    }

    private final Paint labelPaint = new Paint(Paint.ANTI_ALIAS_FLAG | Paint.SUBPIXEL_TEXT_FLAG);
    private final Paint valuePaint = new Paint(Paint.ANTI_ALIAS_FLAG | Paint.SUBPIXEL_TEXT_FLAG);
    private final Paint bgPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final RectF bounds = new RectF();
    private final HudColorScale scale;
    private final int backgroundColor;

    public MangoHudStyle(Context context) {
        scale = new HudColorScale(context);
        backgroundColor = context.getColor(R.color.hud_mango_bg);
        labelPaint.setColor(context.getColor(R.color.hud_mango_label));
        Typeface mono = Typeface.create(Typeface.MONOSPACE, Typeface.BOLD);
        labelPaint.setTypeface(mono);
        valuePaint.setTypeface(mono);
        bgPaint.setStyle(Paint.Style.FILL);
    }

    @Override public String id() { return ID; }
    @Override public int titleRes() { return R.string.hud_style_mangohud; }

    private void configure(HudSnapshot s) {
        labelPaint.setTextSize(s.textSize);
        valuePaint.setTextSize(s.textSize);
    }

    private List<Item> items(HudSnapshot s) {
        List<Item> items = new ArrayList<>();
        if (s.has(WinlatorHUD.SHOW_RENDERER)) items.add(new Item("RENDER", s.renderer, labelPaint.getColor()));
        if (s.has(WinlatorHUD.SHOW_GPU_NAME) && !s.gpuName.isEmpty()) {
            items.add(new Item("DEVICE", s.gpuName, labelPaint.getColor()));
        }
        if (s.has(WinlatorHUD.SHOW_GPU_USAGE)) {
            items.add(new Item("GPU", s.gpu, scale.percent(s.gpuPercent)));
        }
        if (s.has(WinlatorHUD.SHOW_CPU_USAGE | WinlatorHUD.SHOW_CPU_TEMP)) {
            StringBuilder value = new StringBuilder();
            int color = labelPaint.getColor();
            if (s.has(WinlatorHUD.SHOW_CPU_USAGE)) {
                value.append(s.cpuUsage);
                color = scale.percent(s.cpuPercent);
            }
            if (s.has(WinlatorHUD.SHOW_CPU_TEMP)) {
                if (value.length() > 0) value.append(' ');
                value.append(s.cpuTemp);
                color = scale.worst(color, scale.temperature(s.cpuTempC));
            }
            items.add(new Item("CPU", value.toString(), color));
        }
        if (s.has(WinlatorHUD.SHOW_RAM)) items.add(new Item("RAM", s.ram, scale.percent(s.ramPercent)));
        if (s.has(WinlatorHUD.SHOW_POWER)) {
            String value = s.power;
            if (s.has(WinlatorHUD.SHOW_CHARGE_STATE) && s.charging) value += " CHG";
            items.add(new Item("PWR", value, scale.power(s.powerMw)));
        } else if (s.has(WinlatorHUD.SHOW_CHARGE_STATE) && s.charging) {
            items.add(new Item("CHG", "YES", scale.good()));
        }
        if (s.has(WinlatorHUD.SHOW_BATTERY_TEMP)) {
            items.add(new Item("BAT", s.batteryTemp, scale.temperature(s.batteryTempC)));
        }
        if (s.has(WinlatorHUD.SHOW_FPS)) items.add(new Item("FPS", s.fps + s.generatedFps, scale.fps(s.fpsValue)));
        return items;
    }

    private float lineHeight(HudSnapshot s) {
        return Math.max(s.textSize * 1.45f, s.textSize + s.padding);
    }

    private float itemWidth(Item item, HudSnapshot s) {
        return labelPaint.measureText(item.label) + s.textSize * 0.45f
                + valuePaint.measureText(item.value);
    }

    private List<List<Item>> lines(HudSnapshot s, int maxWidth) {
        List<Item> items = items(s);
        List<List<Item>> result = new ArrayList<>();
        List<Item> current = new ArrayList<>();
        float available = maxWidth > 0 ? Math.max(1f, maxWidth - s.padding * 2f) : Float.MAX_VALUE;
        float gap = s.textSize * 1.15f;
        float used = 0f;
        for (Item item : items) {
            float width = itemWidth(item, s);
            float next = current.isEmpty() ? width : used + gap + width;
            if (!current.isEmpty() && next > available) {
                result.add(current);
                current = new ArrayList<>();
                used = width;
            } else {
                used = next;
            }
            current.add(item);
        }
        if (!current.isEmpty()) result.add(current);
        return result;
    }

    @Override
    public void draw(Canvas canvas, HudSnapshot s) {
        configure(s);
        List<List<Item>> lines = lines(s, s.viewWidth);
        if (lines.isEmpty()) return;

        float lineHeight = lineHeight(s);
        float width = measureWidth(s, s.viewWidth);
        float height = lines.size() * lineHeight + s.padding * 2f;
        bounds.set(0, 0, width, height);
        drawBackground(canvas, bounds, HudColorScale.withAlpha(backgroundColor, s.alpha),
                s.corner + 1f, bgPaint);

        float gap = s.textSize * 1.15f;
        float valueGap = s.textSize * 0.45f;
        for (int row = 0; row < lines.size(); row++) {
            float x = s.padding;
            float baseline = s.padding + s.textSize + row * lineHeight;
            for (Item item : lines.get(row)) {
                drawText(canvas, item.label, x, baseline, labelPaint);
                x += labelPaint.measureText(item.label) + valueGap;
                valuePaint.setColor(item.color);
                drawText(canvas, item.value, x, baseline, valuePaint);
                x += valuePaint.measureText(item.value) + gap;
            }
        }
    }

    @Override
    public int measureWidth(HudSnapshot s, int maxWidth) {
        configure(s);
        List<List<Item>> lines = lines(s, maxWidth);
        float width = 0f;
        float gap = s.textSize * 1.15f;
        for (List<Item> line : lines) {
            float lineWidth = 0f;
            for (int i = 0; i < line.size(); i++) {
                if (i > 0) lineWidth += gap;
                lineWidth += itemWidth(line.get(i), s);
            }
            width = Math.max(width, lineWidth);
        }
        width += s.padding * 2f;
        if (maxWidth > 0) width = Math.min(width, maxWidth);
        return (int) Math.ceil(Math.max(1f, width));
    }

    @Override
    public int measureHeight(HudSnapshot s, int maxWidth) {
        configure(s);
        int lines = Math.max(1, lines(s, maxWidth).size());
        return (int) Math.ceil(lines * lineHeight(s) + s.padding * 2f);
    }
}
