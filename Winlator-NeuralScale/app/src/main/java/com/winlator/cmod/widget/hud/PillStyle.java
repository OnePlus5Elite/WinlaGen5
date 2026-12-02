package com.winlator.cmod.widget.hud;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.RectF;
import android.graphics.Typeface;
import android.graphics.drawable.Drawable;

import com.winlator.cmod.R;
import com.winlator.cmod.widget.WinlatorHUD;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/** Modern capsule with vector icons and compact values. */
public final class PillStyle implements HudStyle {
    public static final String ID = "pill";

    private static final class Item {
        final int icon;
        final String value;
        final int color;
        Item(int icon, String value, int color) {
            this.icon = icon;
            this.value = value;
            this.color = color;
        }
    }

    private final Paint valuePaint = new Paint(Paint.ANTI_ALIAS_FLAG | Paint.SUBPIXEL_TEXT_FLAG);
    private final Paint bgPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint strokePaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final RectF bounds = new RectF();
    private final RectF iconBounds = new RectF();
    private final HudColorScale scale;
    private final int backgroundColor;
    private final int strokeColor;
    private final int textColor;
    private final Map<Integer, Drawable> icons = new LinkedHashMap<>();

    public PillStyle(Context context) {
        scale = new HudColorScale(context);
        backgroundColor = context.getColor(R.color.hud_pill_bg);
        strokeColor = context.getColor(R.color.hud_pill_stroke);
        textColor = context.getColor(R.color.hud_pill_text);
        valuePaint.setTypeface(Typeface.create(Typeface.MONOSPACE, Typeface.BOLD));
        bgPaint.setStyle(Paint.Style.FILL);
        strokePaint.setStyle(Paint.Style.STROKE);
        strokePaint.setStrokeWidth(Math.max(1f, context.getResources().getDisplayMetrics().density));
        loadIcon(context, R.drawable.hud_ic_fps);
        loadIcon(context, R.drawable.hud_ic_gpu);
        loadIcon(context, R.drawable.hud_ic_cpu);
        loadIcon(context, R.drawable.hud_ic_ram);
        loadIcon(context, R.drawable.hud_ic_power);
        loadIcon(context, R.drawable.hud_ic_temp);
    }

    private void loadIcon(Context context, int res) {
        Drawable drawable = context.getDrawable(res);
        if (drawable != null) icons.put(res, drawable.mutate());
    }

    @Override public String id() { return ID; }
    @Override public int titleRes() { return R.string.hud_style_pill; }

    private void configure(HudSnapshot s) {
        valuePaint.setTextSize(s.textSize * 0.95f);
    }

    private List<Item> items(HudSnapshot s) {
        List<Item> items = new ArrayList<>();
        if (s.has(WinlatorHUD.SHOW_RENDERER)) items.add(new Item(0, s.renderer, textColor));
        if (s.has(WinlatorHUD.SHOW_GPU_NAME) && !s.gpuName.isEmpty()) {
            items.add(new Item(R.drawable.hud_ic_gpu, s.gpuName, textColor));
        }
        if (s.has(WinlatorHUD.SHOW_GPU_USAGE)) {
            items.add(new Item(R.drawable.hud_ic_gpu, s.gpu, scale.percent(s.gpuPercent)));
        }
        if (s.has(WinlatorHUD.SHOW_CPU_USAGE | WinlatorHUD.SHOW_CPU_TEMP)) {
            StringBuilder value = new StringBuilder();
            int color = textColor;
            if (s.has(WinlatorHUD.SHOW_CPU_USAGE)) {
                value.append(s.cpuUsage);
                color = scale.percent(s.cpuPercent);
            }
            if (s.has(WinlatorHUD.SHOW_CPU_TEMP)) {
                if (value.length() > 0) value.append(' ');
                value.append(s.cpuTemp);
                color = scale.worst(color, scale.temperature(s.cpuTempC));
            }
            items.add(new Item(R.drawable.hud_ic_cpu, value.toString(), color));
        }
        if (s.has(WinlatorHUD.SHOW_RAM)) {
            items.add(new Item(R.drawable.hud_ic_ram, s.ram, scale.percent(s.ramPercent)));
        }
        if (s.has(WinlatorHUD.SHOW_POWER)) {
            String value = s.power;
            if (s.has(WinlatorHUD.SHOW_CHARGE_STATE) && s.charging) value += " CHG";
            items.add(new Item(R.drawable.hud_ic_power, value, scale.power(s.powerMw)));
        } else if (s.has(WinlatorHUD.SHOW_CHARGE_STATE) && s.charging) {
            items.add(new Item(R.drawable.hud_ic_power, "CHG", scale.good()));
        }
        if (s.has(WinlatorHUD.SHOW_BATTERY_TEMP)) {
            items.add(new Item(R.drawable.hud_ic_temp, s.batteryTemp, scale.temperature(s.batteryTempC)));
        }
        if (s.has(WinlatorHUD.SHOW_FPS)) {
            items.add(new Item(R.drawable.hud_ic_fps, s.fps + s.generatedFps, scale.fps(s.fpsValue)));
        }
        return items;
    }

    private float iconSize(HudSnapshot s) {
        return s.textSize * 1.15f;
    }

    private float iconGap(HudSnapshot s) {
        return s.textSize * 0.35f;
    }

    private float itemGap(HudSnapshot s) {
        return s.textSize * 0.9f;
    }

    private float lineHeight(HudSnapshot s) {
        return Math.max(iconSize(s), valuePaint.descent() - valuePaint.ascent()) + s.padding * 0.5f;
    }

    private float itemWidth(Item item, HudSnapshot s) {
        float width = valuePaint.measureText(item.value);
        if (item.icon != 0 && icons.containsKey(item.icon)) {
            width += iconSize(s) + iconGap(s);
        }
        return width;
    }

    private List<List<Item>> lines(HudSnapshot s, int maxWidth) {
        List<Item> items = items(s);
        List<List<Item>> result = new ArrayList<>();
        List<Item> current = new ArrayList<>();
        float available = maxWidth > 0 ? Math.max(1f, maxWidth - s.padding * 2f) : Float.MAX_VALUE;
        float gap = itemGap(s);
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
        float radius = Math.min(height / 2f, s.textSize * 1.35f);
        bounds.set(0, 0, width, height);
        drawBackground(canvas, bounds, HudColorScale.withAlpha(backgroundColor, s.alpha), radius, bgPaint);
        strokePaint.setColor(HudColorScale.withAlpha(strokeColor, s.alpha));
        canvas.drawRoundRect(bounds, radius, radius, strokePaint);

        float gap = itemGap(s);
        float iconGap = iconGap(s);
        float iconSize = iconSize(s);
        for (int row = 0; row < lines.size(); row++) {
            float x = s.padding;
            float lineTop = s.padding + row * lineHeight;
            float iconTop = lineTop + (lineHeight - iconSize) / 2f;
            float baseline = lineTop + (lineHeight + valuePaint.descent() - valuePaint.ascent()) / 2f
                    - valuePaint.descent();
            for (Item item : lines.get(row)) {
                if (item.icon != 0) {
                    Drawable icon = icons.get(item.icon);
                    if (icon != null) {
                        iconBounds.set(x, iconTop, x + iconSize, iconTop + iconSize);
                        drawIcon(canvas, icon, iconBounds, item.color);
                        x += iconSize + iconGap;
                    }
                }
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
        float gap = itemGap(s);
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
