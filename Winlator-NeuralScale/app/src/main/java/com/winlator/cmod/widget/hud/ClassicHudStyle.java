package com.winlator.cmod.widget.hud;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.graphics.RectF;
import android.graphics.Typeface;

import com.winlator.cmod.R;
import com.winlator.cmod.widget.WinlatorHUD;

/**
 * The HUD shipped by Winlator/Ludashi. It stays the default fallback so existing
 * users keep the same compact coloured, single-line (or tap-rotated) presentation.
 */
public final class ClassicHudStyle implements HudStyle {
    public static final String ID = "classic";

    private static final int C_BG = Color.argb(180, 0, 0, 0);
    private static final int C_WHITE = Color.WHITE;
    private static final int C_GPU_NAME = Color.rgb(0xA9, 0xD6, 0xFF);
    private static final int C_GPU_USAGE = Color.rgb(0xE0, 0x40, 0xFB);
    private static final int C_CPU = Color.rgb(0x00, 0xE5, 0xFF);
    private static final int C_BATT = Color.rgb(0xFF, 0x80, 0x00);
    private static final int C_CHG = Color.rgb(0x40, 0xC4, 0x40);
    private static final int C_TEMP = Color.rgb(0xEF, 0x53, 0x50);
    private static final int C_FPS = Color.rgb(0x76, 0xFF, 0x03);
    private static final int C_REND = Color.rgb(0xFF, 0xEA, 0x00);
    private static final int C_RAM = Color.rgb(0xB0, 0xFF, 0xB0);
    private static final int C_SEP = Color.rgb(0x60, 0x60, 0x60);

    private static final int TEXT_FLAGS = Paint.ANTI_ALIAS_FLAG
            | Paint.SUBPIXEL_TEXT_FLAG | Paint.LINEAR_TEXT_FLAG;

    private final Paint pBg = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint pVal = new Paint(TEXT_FLAGS);
    private final Paint pGpuName = new Paint(TEXT_FLAGS);
    private final Paint pGpuUsage = new Paint(TEXT_FLAGS);
    private final Paint pCpu = new Paint(TEXT_FLAGS);
    private final Paint pBat = new Paint(TEXT_FLAGS);
    private final Paint pTmp = new Paint(TEXT_FLAGS);
    private final Paint pFps = new Paint(TEXT_FLAGS);
    private final Paint pRend = new Paint(TEXT_FLAGS);
    private final Paint pRam = new Paint(TEXT_FLAGS);
    private final Paint pSep = new Paint(TEXT_FLAGS);
    private final Paint pChg = new Paint(TEXT_FLAGS);
    private final Paint pGenerated = new Paint(TEXT_FLAGS);
    private final RectF bgRect = new RectF();

    private float wLabelGpu, wLabelCpu, wLabelRam, wLabelPwr, wLabelTmp, wLabelFps, wSep;
    private float wVal100pct, wValCpuTemp, wValFps, wValWatt, wValTemp, wChg, wChgStandalone;
    private float wInnerSpace;
    private float wDynGpu, wDynCpuUsage, wDynCpuTemp, wDynRam, wDynPwr;
    private float wDynTmp, wDynFps, wDynRend, wDynGpuName;

    public ClassicHudStyle(Context context) {
        pBg.setStyle(Paint.Style.FILL);
        // Resource-backed defaults keep the classic palette available to themes.
        pVal.setColor(context.getColor(R.color.hud_classic_text));
        pGpuName.setColor(C_GPU_NAME);
        pGpuUsage.setColor(C_GPU_USAGE);
        pCpu.setColor(C_CPU);
        pBat.setColor(C_BATT);
        pTmp.setColor(C_TEMP);
        pFps.setColor(C_FPS);
        pRend.setColor(C_REND);
        pRam.setColor(C_RAM);
        pSep.setColor(C_SEP);
        pChg.setColor(C_CHG);
        pGenerated.setColor(Color.rgb(176, 255, 176));
    }

    @Override public String id() { return ID; }
    @Override public int titleRes() { return R.string.hud_style_classic; }

    private void configure(HudSnapshot s) {
        Typeface mono = Typeface.create(Typeface.MONOSPACE, Typeface.BOLD);
        pVal.setTextSize(s.textSize); pVal.setTypeface(mono); pVal.setColor(C_WHITE);
        pGpuName.setTextSize(s.textSize); pGpuName.setTypeface(mono);
        pGpuUsage.setTextSize(s.textSize); pGpuUsage.setTypeface(mono);
        pCpu.setTextSize(s.textSize); pCpu.setTypeface(mono);
        pBat.setTextSize(s.textSize); pBat.setTypeface(mono);
        pTmp.setTextSize(s.textSize); pTmp.setTypeface(mono);
        pFps.setTextSize(s.textSize); pFps.setTypeface(mono); pFps.setColor(C_FPS);
        pRend.setTextSize(s.smallTextSize); pRend.setTypeface(mono);
        pRam.setTextSize(s.textSize); pRam.setTypeface(mono);
        pSep.setTextSize(s.textSize); pSep.setTypeface(mono);
        pChg.setTextSize(s.textSize); pChg.setTypeface(mono);
        pGenerated.setTextSize(s.textSize); pGenerated.setTypeface(mono);

        wLabelGpu = pGpuUsage.measureText("GPU ");
        wLabelCpu = pCpu.measureText("CPU ");
        wLabelRam = pRam.measureText("RAM ");
        wLabelPwr = pBat.measureText("PWR ");
        wLabelTmp = pTmp.measureText("BAT ");
        wLabelFps = pFps.measureText("FPS ");
        wSep = pSep.measureText(" | ");
        wInnerSpace = pVal.measureText(" ");

        wVal100pct = pVal.measureText("100%");
        wValCpuTemp = pVal.measureText("150°C");
        wValFps = pVal.measureText("9999") + 2f * s.density;
        wValWatt = pVal.measureText("99.9W");
        wValTemp = pVal.measureText("150°C");
        wChg = pChg.measureText(" CHG");
        wChgStandalone = pChg.measureText("CHG");

        wDynGpu = pVal.measureText(s.gpu);
        wDynCpuUsage = pVal.measureText(s.cpuUsage);
        wDynCpuTemp = pVal.measureText(s.cpuTemp);
        wDynRam = pVal.measureText(s.ram);
        wDynPwr = pVal.measureText(s.power);
        wDynTmp = pVal.measureText(s.batteryTemp);
        wDynFps = pVal.measureText(s.fps + s.generatedFps);
        wDynRend = pRend.measureText(s.renderer);
        wDynGpuName = pGpuName.measureText(s.gpuName);
    }

    @Override
    public void draw(Canvas canvas, HudSnapshot s) {
        configure(s);
        if (s.vertical) drawVertical(canvas, s);
        else drawHorizontal(canvas, s);
    }

    @Override
    public int measureWidth(HudSnapshot s, int maxWidth) {
        configure(s);
        return (int) Math.ceil(s.vertical ? measureVerticalReserved(s) : measureHorizontalReserved(s));
    }

    @Override
    public int measureHeight(HudSnapshot s, int maxWidth) {
        configure(s);
        float lineH = s.textSize + s.padding * 2f;
        return (int) Math.ceil(s.vertical ? countVerticalRows(s) * lineH + s.padding : lineH);
    }

    private void drawHorizontal(Canvas canvas, HudSnapshot s) {
        float lineH = s.textSize + s.padding * 2f;
        float x = s.padding;
        float baseline = s.padding + s.textSize;
        float content = measureHorizontalContent(s);
        float width = s.viewWidth > 0 ? Math.min(s.viewWidth, content) : content;

        bgRect.set(0, 0, width, lineH);
        pBg.setColor(Color.argb((int) (180 * s.alpha), 0, 0, 0));
        canvas.drawRoundRect(bgRect, s.corner, s.corner, pBg);

        boolean hasGroup = false;
        if (s.has(WinlatorHUD.SHOW_RENDERER)) {
            drawText(canvas, s.renderer, x, baseline, pRend);
            x += wDynRend;
            hasGroup = true;
        }
        if (s.has(WinlatorHUD.SHOW_GPU_NAME) && !s.gpuName.isEmpty()) {
            if (hasGroup) x += drawSep(canvas, x, baseline);
            drawText(canvas, s.gpuName, x, baseline, pGpuName);
            x += wDynGpuName;
            hasGroup = true;
        }
        if (s.has(WinlatorHUD.SHOW_GPU_USAGE)) {
            if (hasGroup) x += drawSep(canvas, x, baseline);
            drawText(canvas, "GPU ", x, baseline, pGpuUsage);
            x += wLabelGpu;
            drawText(canvas, s.gpu, x, baseline, pVal);
            x += wDynGpu;
            hasGroup = true;
        }
        if (s.has(WinlatorHUD.SHOW_CPU_USAGE | WinlatorHUD.SHOW_CPU_TEMP)) {
            if (hasGroup) x += drawSep(canvas, x, baseline);
            drawText(canvas, "CPU ", x, baseline, pCpu);
            x += wLabelCpu;
            if (s.has(WinlatorHUD.SHOW_CPU_USAGE)) {
                drawText(canvas, s.cpuUsage, x, baseline, pVal);
                x += wDynCpuUsage;
            }
            if (s.has(WinlatorHUD.SHOW_CPU_TEMP)) {
                if (s.has(WinlatorHUD.SHOW_CPU_USAGE)) x += wInnerSpace;
                drawText(canvas, s.cpuTemp, x, baseline, pVal);
                x += wDynCpuTemp;
            }
            hasGroup = true;
        }
        if (s.has(WinlatorHUD.SHOW_RAM)) {
            if (hasGroup) x += drawSep(canvas, x, baseline);
            drawText(canvas, "RAM ", x, baseline, pRam);
            x += wLabelRam;
            drawText(canvas, s.ram, x, baseline, pVal);
            hasGroup = true;
        }
        if (s.has(WinlatorHUD.SHOW_POWER)) {
            if (hasGroup) x += drawSep(canvas, x, baseline);
            drawText(canvas, "PWR ", x, baseline, pBat);
            x += wLabelPwr;
            drawText(canvas, s.power, x, baseline, pVal);
            x += wDynPwr;
            if (s.has(WinlatorHUD.SHOW_CHARGE_STATE) && s.charging) {
                drawText(canvas, " CHG", x, baseline, pChg);
            }
            hasGroup = true;
        } else if (s.has(WinlatorHUD.SHOW_CHARGE_STATE) && s.charging) {
            if (hasGroup) x += drawSep(canvas, x, baseline);
            drawText(canvas, "CHG", x, baseline, pChg);
            hasGroup = true;
        }
        if (s.has(WinlatorHUD.SHOW_BATTERY_TEMP)) {
            if (hasGroup) x += drawSep(canvas, x, baseline);
            drawText(canvas, "BAT ", x, baseline, pTmp);
            x += wLabelTmp;
            drawText(canvas, s.batteryTemp, x, baseline, pVal);
            hasGroup = true;
        }
        if (s.has(WinlatorHUD.SHOW_FPS)) {
            if (hasGroup) x += drawSep(canvas, x, baseline);
            drawText(canvas, "FPS ", x, baseline, pFps);
            x += wLabelFps;
            drawFps(canvas, s, x, baseline);
        }
    }

    private void drawVertical(Canvas canvas, HudSnapshot s) {
        float lineH = s.textSize + s.padding * 2f;
        float content = measureVerticalContent(s);
        float width = s.viewWidth > 0 ? Math.min(s.viewWidth, content) : content;
        float height = countVerticalRows(s) * lineH + s.padding;

        bgRect.set(0, 0, width, height);
        pBg.setColor(Color.argb((int) (180 * s.alpha), 0, 0, 0));
        canvas.drawRoundRect(bgRect, s.corner, s.corner, pBg);

        float y = s.padding;
        if (s.has(WinlatorHUD.SHOW_RENDERER)) {
            drawText(canvas, s.renderer, s.padding, y + s.textSize, pRend);
            y += lineH;
        }
        if (s.has(WinlatorHUD.SHOW_GPU_NAME) && !s.gpuName.isEmpty()) {
            drawText(canvas, s.gpuName, s.padding, y + s.textSize, pGpuName);
            y += lineH;
        }
        if (s.has(WinlatorHUD.SHOW_GPU_USAGE)) {
            drawText(canvas, "GPU ", s.padding, y + s.textSize, pGpuUsage);
            drawText(canvas, s.gpu, s.padding + wLabelGpu, y + s.textSize, pVal);
            y += lineH;
        }
        if (s.has(WinlatorHUD.SHOW_CPU_USAGE | WinlatorHUD.SHOW_CPU_TEMP)) {
            float x = s.padding;
            drawText(canvas, "CPU ", x, y + s.textSize, pCpu);
            x += wLabelCpu;
            if (s.has(WinlatorHUD.SHOW_CPU_USAGE)) {
                drawText(canvas, s.cpuUsage, x, y + s.textSize, pVal);
                x += wDynCpuUsage;
            }
            if (s.has(WinlatorHUD.SHOW_CPU_TEMP)) {
                if (s.has(WinlatorHUD.SHOW_CPU_USAGE)) x += wInnerSpace;
                drawText(canvas, s.cpuTemp, x, y + s.textSize, pVal);
            }
            y += lineH;
        }
        if (s.has(WinlatorHUD.SHOW_RAM)) {
            drawText(canvas, "RAM ", s.padding, y + s.textSize, pRam);
            drawText(canvas, s.ram, s.padding + wLabelRam, y + s.textSize, pVal);
            y += lineH;
        }
        if (s.has(WinlatorHUD.SHOW_POWER)) {
            drawText(canvas, "PWR ", s.padding, y + s.textSize, pBat);
            float x = s.padding + wLabelPwr;
            drawText(canvas, s.power, x, y + s.textSize, pVal);
            x += wDynPwr;
            if (s.has(WinlatorHUD.SHOW_CHARGE_STATE) && s.charging) {
                drawText(canvas, " CHG", x, y + s.textSize, pChg);
            }
            y += lineH;
        } else if (s.has(WinlatorHUD.SHOW_CHARGE_STATE) && s.charging) {
            drawText(canvas, "CHG", s.padding, y + s.textSize, pChg);
            y += lineH;
        }
        if (s.has(WinlatorHUD.SHOW_BATTERY_TEMP)) {
            drawText(canvas, "BAT ", s.padding, y + s.textSize, pTmp);
            drawText(canvas, s.batteryTemp, s.padding + wLabelTmp, y + s.textSize, pVal);
            y += lineH;
        }
        if (s.has(WinlatorHUD.SHOW_FPS)) {
            drawText(canvas, "FPS ", s.padding, y + s.textSize, pFps);
            drawFps(canvas, s, s.padding + wLabelFps, y + s.textSize);
        }
    }

    private void drawFps(Canvas canvas, HudSnapshot s, float x, float y) {
        drawText(canvas, s.fps, x, y, pVal);
        if (!s.generatedFps.isEmpty()) {
            drawText(canvas, s.generatedFps, x + pVal.measureText(s.fps), y, pGenerated);
        }
    }

    private float drawSep(Canvas canvas, float x, float baseline) {
        drawText(canvas, " | ", x, baseline, pSep);
        return wSep;
    }

    private float measureHorizontalContent(HudSnapshot s) {
        float width = s.padding * 2;
        int groups = 0;
        if (s.has(WinlatorHUD.SHOW_RENDERER)) { width += wDynRend; groups++; }
        if (s.has(WinlatorHUD.SHOW_GPU_NAME) && !s.gpuName.isEmpty()) { width += wDynGpuName; groups++; }
        if (s.has(WinlatorHUD.SHOW_GPU_USAGE)) { width += wLabelGpu + wDynGpu; groups++; }
        if (s.has(WinlatorHUD.SHOW_CPU_USAGE | WinlatorHUD.SHOW_CPU_TEMP)) {
            width += wLabelCpu;
            if (s.has(WinlatorHUD.SHOW_CPU_USAGE)) width += wDynCpuUsage;
            if (s.has(WinlatorHUD.SHOW_CPU_TEMP)) {
                if (s.has(WinlatorHUD.SHOW_CPU_USAGE)) width += wInnerSpace;
                width += wDynCpuTemp;
            }
            groups++;
        }
        if (s.has(WinlatorHUD.SHOW_RAM)) { width += wLabelRam + wDynRam; groups++; }
        if (s.has(WinlatorHUD.SHOW_POWER)) {
            width += wLabelPwr + wDynPwr;
            if (s.has(WinlatorHUD.SHOW_CHARGE_STATE) && s.charging) width += wChg;
            groups++;
        } else if (s.has(WinlatorHUD.SHOW_CHARGE_STATE) && s.charging) {
            width += wChgStandalone;
            groups++;
        }
        if (s.has(WinlatorHUD.SHOW_BATTERY_TEMP)) { width += wLabelTmp + wDynTmp; groups++; }
        if (s.has(WinlatorHUD.SHOW_FPS)) { width += wLabelFps + wDynFps; groups++; }
        if (groups > 1) width += (groups - 1) * wSep;
        return width;
    }

    private float measureHorizontalReserved(HudSnapshot s) {
        float width = s.padding * 2;
        int groups = 0;
        if (s.has(WinlatorHUD.SHOW_RENDERER)) { width += wDynRend; groups++; }
        if (s.has(WinlatorHUD.SHOW_GPU_NAME) && !s.gpuName.isEmpty()) { width += wDynGpuName; groups++; }
        if (s.has(WinlatorHUD.SHOW_GPU_USAGE)) {
            width += wLabelGpu + Math.max(wVal100pct, wDynGpu);
            groups++;
        }
        if (s.has(WinlatorHUD.SHOW_CPU_USAGE | WinlatorHUD.SHOW_CPU_TEMP)) {
            width += wLabelCpu;
            if (s.has(WinlatorHUD.SHOW_CPU_USAGE)) width += Math.max(wVal100pct, wDynCpuUsage);
            if (s.has(WinlatorHUD.SHOW_CPU_TEMP)) {
                if (s.has(WinlatorHUD.SHOW_CPU_USAGE)) width += wInnerSpace;
                width += Math.max(wValCpuTemp, wDynCpuTemp);
            }
            groups++;
        }
        if (s.has(WinlatorHUD.SHOW_RAM)) {
            width += wLabelRam + Math.max(wVal100pct, wDynRam);
            groups++;
        }
        if (s.has(WinlatorHUD.SHOW_POWER)) {
            width += wLabelPwr + Math.max(wValWatt, wDynPwr);
            if (s.has(WinlatorHUD.SHOW_CHARGE_STATE)) width += wChg;
            groups++;
        } else if (s.has(WinlatorHUD.SHOW_CHARGE_STATE)) {
            width += wChgStandalone;
            groups++;
        }
        if (s.has(WinlatorHUD.SHOW_BATTERY_TEMP)) {
            width += wLabelTmp + Math.max(wValTemp, wDynTmp);
            groups++;
        }
        if (s.has(WinlatorHUD.SHOW_FPS)) {
            width += wLabelFps + Math.max(wValFps, wDynFps);
            groups++;
        }
        if (groups > 1) width += (groups - 1) * wSep;
        return width;
    }

    private float measureVerticalContent(HudSnapshot s) {
        float width = s.padding * 2;
        if (s.has(WinlatorHUD.SHOW_RENDERER)) width = Math.max(width, s.padding * 2 + wDynRend);
        if (s.has(WinlatorHUD.SHOW_GPU_NAME) && !s.gpuName.isEmpty()) {
            width = Math.max(width, s.padding * 2 + wDynGpuName);
        }
        if (s.has(WinlatorHUD.SHOW_GPU_USAGE)) {
            width = Math.max(width, s.padding * 2 + wLabelGpu + wDynGpu);
        }
        if (s.has(WinlatorHUD.SHOW_CPU_USAGE | WinlatorHUD.SHOW_CPU_TEMP)) {
            float row = wLabelCpu;
            if (s.has(WinlatorHUD.SHOW_CPU_USAGE)) row += wDynCpuUsage;
            if (s.has(WinlatorHUD.SHOW_CPU_TEMP)) {
                if (s.has(WinlatorHUD.SHOW_CPU_USAGE)) row += wInnerSpace;
                row += wDynCpuTemp;
            }
            width = Math.max(width, s.padding * 2 + row);
        }
        if (s.has(WinlatorHUD.SHOW_RAM)) width = Math.max(width, s.padding * 2 + wLabelRam + wDynRam);
        if (s.has(WinlatorHUD.SHOW_POWER)) {
            float row = wLabelPwr + wDynPwr;
            if (s.has(WinlatorHUD.SHOW_CHARGE_STATE) && s.charging) row += wChg;
            width = Math.max(width, s.padding * 2 + row);
        } else if (s.has(WinlatorHUD.SHOW_CHARGE_STATE) && s.charging) {
            width = Math.max(width, s.padding * 2 + wChgStandalone);
        }
        if (s.has(WinlatorHUD.SHOW_BATTERY_TEMP)) {
            width = Math.max(width, s.padding * 2 + wLabelTmp + wDynTmp);
        }
        if (s.has(WinlatorHUD.SHOW_FPS)) width = Math.max(width, s.padding * 2 + wLabelFps + wDynFps);
        return width;
    }

    private float measureVerticalReserved(HudSnapshot s) {
        float width = s.padding * 2;
        if (s.has(WinlatorHUD.SHOW_RENDERER)) width = Math.max(width, s.padding * 2 + wDynRend);
        if (s.has(WinlatorHUD.SHOW_GPU_NAME) && !s.gpuName.isEmpty()) {
            width = Math.max(width, s.padding * 2 + wDynGpuName);
        }
        if (s.has(WinlatorHUD.SHOW_GPU_USAGE)) {
            width = Math.max(width, s.padding * 2 + wLabelGpu + Math.max(wVal100pct, wDynGpu));
        }
        if (s.has(WinlatorHUD.SHOW_CPU_USAGE | WinlatorHUD.SHOW_CPU_TEMP)) {
            float row = wLabelCpu;
            if (s.has(WinlatorHUD.SHOW_CPU_USAGE)) row += Math.max(wVal100pct, wDynCpuUsage);
            if (s.has(WinlatorHUD.SHOW_CPU_TEMP)) {
                if (s.has(WinlatorHUD.SHOW_CPU_USAGE)) row += wInnerSpace;
                row += Math.max(wValCpuTemp, wDynCpuTemp);
            }
            width = Math.max(width, s.padding * 2 + row);
        }
        if (s.has(WinlatorHUD.SHOW_RAM)) {
            width = Math.max(width, s.padding * 2 + wLabelRam + Math.max(wVal100pct, wDynRam));
        }
        if (s.has(WinlatorHUD.SHOW_POWER)) {
            float row = wLabelPwr + Math.max(wValWatt, wDynPwr);
            if (s.has(WinlatorHUD.SHOW_CHARGE_STATE)) row += wChg;
            width = Math.max(width, s.padding * 2 + row);
        } else if (s.has(WinlatorHUD.SHOW_CHARGE_STATE)) {
            width = Math.max(width, s.padding * 2 + wChgStandalone);
        }
        if (s.has(WinlatorHUD.SHOW_BATTERY_TEMP)) {
            width = Math.max(width, s.padding * 2 + wLabelTmp + Math.max(wValTemp, wDynTmp));
        }
        if (s.has(WinlatorHUD.SHOW_FPS)) {
            width = Math.max(width, s.padding * 2 + wLabelFps + Math.max(wValFps, wDynFps));
        }
        return width;
    }

    private int countVerticalRows(HudSnapshot s) {
        int rows = 0;
        if (s.has(WinlatorHUD.SHOW_RENDERER)) rows++;
        if (s.has(WinlatorHUD.SHOW_GPU_NAME) && !s.gpuName.isEmpty()) rows++;
        if (s.has(WinlatorHUD.SHOW_GPU_USAGE)) rows++;
        if (s.has(WinlatorHUD.SHOW_CPU_USAGE | WinlatorHUD.SHOW_CPU_TEMP)) rows++;
        if (s.has(WinlatorHUD.SHOW_RAM)) rows++;
        if (s.has(WinlatorHUD.SHOW_POWER)) rows++;
        else if (s.has(WinlatorHUD.SHOW_CHARGE_STATE) && s.charging) rows++;
        if (s.has(WinlatorHUD.SHOW_BATTERY_TEMP)) rows++;
        if (s.has(WinlatorHUD.SHOW_FPS)) rows++;
        return Math.max(1, rows);
    }
}
