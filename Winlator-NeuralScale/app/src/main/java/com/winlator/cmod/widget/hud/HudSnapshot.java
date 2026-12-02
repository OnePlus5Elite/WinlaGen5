package com.winlator.cmod.widget.hud;

/**
 * Immutable view of one HUD frame. Styles only consume this object; they never read
 * sensors or touch the FPS counter, so changing the look cannot change the data.
 */
public final class HudSnapshot {
    public final int showMask;
    public final boolean vertical;
    public final boolean charging;
    public final float alpha;
    public final float textSize;
    public final float smallTextSize;
    public final float padding;
    public final float corner;
    public final float density;
    public final int viewWidth;

    public final String renderer;
    public final String gpuName;
    public final String gpu;
    public final String cpuUsage;
    public final String cpuTemp;
    public final String ram;
    public final String power;
    public final String batteryTemp;
    public final String fps;
    public final String generatedFps;

    public final int gpuPercent;
    public final int cpuPercent;
    public final int cpuTempC;
    public final int ramPercent;
    public final int batteryTempC;
    public final int powerMw;
    public final int fpsValue;

    public HudSnapshot(int showMask, boolean vertical, boolean charging, float alpha,
                       float textSize, float smallTextSize, float padding, float corner,
                       float density, int viewWidth,
                       String renderer, String gpuName, String gpu, String cpuUsage,
                       String cpuTemp, String ram, String power, String batteryTemp,
                       String fps, String generatedFps,
                       int gpuPercent, int cpuPercent, int cpuTempC, int ramPercent,
                       int batteryTempC, int powerMw, int fpsValue) {
        this.showMask = showMask;
        this.vertical = vertical;
        this.charging = charging;
        this.alpha = alpha;
        this.textSize = textSize;
        this.smallTextSize = smallTextSize;
        this.padding = padding;
        this.corner = corner;
        this.density = density;
        this.viewWidth = viewWidth;
        this.renderer = renderer;
        this.gpuName = gpuName;
        this.gpu = gpu;
        this.cpuUsage = cpuUsage;
        this.cpuTemp = cpuTemp;
        this.ram = ram;
        this.power = power;
        this.batteryTemp = batteryTemp;
        this.fps = fps;
        this.generatedFps = generatedFps;
        this.gpuPercent = gpuPercent;
        this.cpuPercent = cpuPercent;
        this.cpuTempC = cpuTempC;
        this.ramPercent = ramPercent;
        this.batteryTempC = batteryTempC;
        this.powerMw = powerMw;
        this.fpsValue = fpsValue;
    }

    public boolean has(int bit) {
        return (showMask & bit) != 0;
    }
}
