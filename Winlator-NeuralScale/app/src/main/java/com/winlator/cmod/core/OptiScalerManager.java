package com.winlator.cmod.core;

import android.content.Context;
import android.content.res.AssetManager;
import android.util.Log;

import com.winlator.cmod.container.Container;
import com.winlator.cmod.container.Shortcut;
import com.winlator.cmod.core.EnvVars;
import com.winlator.cmod.xenvironment.ImageFs;

import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

public final class OptiScalerManager {
    private static final String TAG = "OptiScalerManager";

    public static final String UPSCALER_DLSS = "dlss";
    public static final String UPSCALER_FSR = "fsr";
    public static final String UPSCALER_XESS = "xess";
    public static final String UPSCALER_AUTO = "auto";

    public static final String QUALITY_ULTRA_PERFORMANCE = "ultra_performance";
    public static final String QUALITY_PERFORMANCE = "performance";
    public static final String QUALITY_BALANCED = "balanced";
    public static final String QUALITY_QUALITY = "quality";
    public static final String QUALITY_ULTRA_QUALITY = "ultra_quality";
    public static final String QUALITY_DLAA = "dlaa";

    public static final String DLL_DXGI = "dxgi.dll";
    public static final String DLL_D3D11 = "d3d11.dll";
    public static final String DLL_D3D12 = "d3d12.dll";
    public static final String DLL_WINMM = "winmm.dll";
    public static final String DLL_WINHTTP = "winhttp.dll";
    public static final String DLL_VERSION = "version.dll";

    public static final String[] SUPPORTED_LOADER_DLLS = {
            DLL_DXGI, DLL_D3D11, DLL_D3D12, DLL_WINMM, DLL_WINHTTP, DLL_VERSION
    };

    private static final String[] PROTECTED_ORIGINAL_DLLS = {
            DLL_DXGI, DLL_D3D11, DLL_D3D12, DLL_WINMM, DLL_WINHTTP, DLL_VERSION
    };

    private static final String BACKUP_SUFFIX = ".wl_optiscaler_orig";
    private static final String MARKER_FILE = ".wl_optiscaler_staged";
    private static final String ASSET_DIR = "fsr4_bridge";
    private static final String OPTISCALER_DLL = "OptiScaler.dll";
    private static final String OPTISCALER_INI = "OptiScaler.ini";

    private static final String[] PACKAGE_FILES = {
            "OptiScaler.dll",
            "OptiScaler.ini",
            "fakenvapi.dll",
            "fakenvapi.ini",
            "dlssg_to_fsr3_amd_is_better.dll",
            "amd_fidelityfx_framegeneration_dx12.dll",
            "amd_fidelityfx_upscaler_dx12.dll",
            "amd_fidelityfx_dx12.dll",
            "amd_fidelityfx_vk.dll",
            "amd_fidelityfx_upscaler_vk.dll",
            "amd_fidelityfx_loader_dx12.dll",
            "ffx_fsr3upscaler_x64.dll",
            "ffx_fsr2_api_x64.dll",
            "libxess.dll",
            "libxess_dx11.dll",
            "libxess_fg.dll",
            "libxell.dll",
            "nvngx.dll",
            "_nvngx.dll",
            "nvngx_dlss.dll",
            "wl_xess_official.dll"
    };

    private static final String[] PACKAGE_DIRS = {
            "D3D12_Optiscaler"
    };

    public static final class InstallResult {
        public final boolean success;
        public final String message;
        public final File gameDir;

        InstallResult(boolean success, String message, File gameDir) {
            this.success = success;
            this.message = message;
            this.gameDir = gameDir;
        }
    }

    private OptiScalerManager() {
    }

    public static String normalizeUpscaler(String raw) {
        if (raw == null) return UPSCALER_AUTO;
        switch (raw.trim().toLowerCase(Locale.ENGLISH)) {
            case UPSCALER_DLSS:
            case "nvngx":
                return UPSCALER_DLSS;
            case UPSCALER_FSR:
            case "fsr3":
            case "fsr31":
                return UPSCALER_FSR;
            case UPSCALER_XESS:
                return UPSCALER_XESS;
            default:
                return UPSCALER_AUTO;
        }
    }

    public static String normalizeQuality(String raw) {
        if (raw == null) return QUALITY_QUALITY;
        switch (raw.trim().toLowerCase(Locale.ENGLISH)) {
            case QUALITY_ULTRA_PERFORMANCE:
            case "ultra performance":
            case "ultraperformance":
                return QUALITY_ULTRA_PERFORMANCE;
            case QUALITY_PERFORMANCE:
                return QUALITY_PERFORMANCE;
            case QUALITY_BALANCED:
                return QUALITY_BALANCED;
            case QUALITY_QUALITY:
                return QUALITY_QUALITY;
            case QUALITY_ULTRA_QUALITY:
            case "ultra quality":
            case "ultraquality":
                return QUALITY_ULTRA_QUALITY;
            case QUALITY_DLAA:
                return QUALITY_DLAA;
            default:
                return QUALITY_QUALITY;
        }
    }

    public static String normalizeLoaderDll(String raw) {
        if (raw == null || raw.trim().isEmpty()) return DLL_DXGI;
        String value = raw.trim().toLowerCase(Locale.ENGLISH);
        for (String dll : SUPPORTED_LOADER_DLLS) {
            if (dll.equals(value)) return dll;
        }
        return DLL_DXGI;
    }

    public static File resolveWinePrefixDir(ImageFs imageFs, Container container) {
        if (container != null && container.getRootDir() != null) {
            File containerWine = new File(container.getRootDir(), ".wine");
            if (containerWine.isDirectory()) return containerWine;
        }
        return new File(imageFs.getRootDir(), ImageFs.WINEPREFIX);
    }

    public static File resolveGameDir(Container container, Shortcut shortcut) {
        if (container == null) {
            Log.d(TAG, "resolveGameDir: container is null");
            return null;
        }
        logContainerInfo(container);
        String windowsPath = shortcut != null ? shortcut.path : null;
        Log.d(TAG, "resolveGameDir: shortcut=" + (shortcut != null ? shortcut.name : "null")
                + " shortcut.path=" + windowsPath);
        if (windowsPath == null || windowsPath.trim().isEmpty()) {
            if (shortcut != null) {
                String exec = shortcut.getExtra("execArgs", "");
                Log.d(TAG, "resolveGameDir: shortcut execArgs=" + exec);
            }
            Log.w(TAG, "resolveGameDir: no windows path available");
            return null;
        }

        String normalized = windowsPath.trim().replace('/', '\\');
        Log.d(TAG, "resolveGameDir: normalized windows path=" + normalized);
        int sep = Math.max(normalized.lastIndexOf('\\'), normalized.lastIndexOf('/'));
        String dirPath = sep > 0 ? normalized.substring(0, sep) : normalized;
        Log.d(TAG, "resolveGameDir: windows dir=" + dirPath);

        File dir = windowsPathToUnix(container, dirPath);
        File exe = windowsPathToUnix(container, normalized);
        Log.d(TAG, "resolveGameDir: resolved dir=" + (dir != null ? dir.getAbsolutePath() : "null")
                + " exists=" + (dir != null && dir.exists())
                + " isDir=" + (dir != null && dir.isDirectory()));
        Log.d(TAG, "resolveGameDir: resolved exe=" + (exe != null ? exe.getAbsolutePath() : "null")
                + " exists=" + (exe != null && exe.exists())
                + " isFile=" + (exe != null && exe.isFile()));

        if (dir != null && dir.isDirectory()) return dir;
        if (exe != null && exe.isFile() && exe.getParentFile() != null) return exe.getParentFile();
        if (dir != null) return dir; // let install create/report it
        return null;
    }

    private static void logContainerInfo(Container container) {
        try {
            Log.d(TAG, "resolveGameDir: container.id=" + container.id
                    + " root=" + (container.getRootDir() != null ? container.getRootDir().getAbsolutePath() : "null"));
            for (String[] drive : container.drivesIterator()) {
                if (drive == null || drive.length < 2) continue;
                File driveRoot = new File(drive[1]);
                Log.d(TAG, "resolveGameDir: drive=" + drive[0] + " -> " + drive[1]
                        + " exists=" + driveRoot.exists()
                        + " isDir=" + driveRoot.isDirectory());
            }
        } catch (Exception e) {
            Log.w(TAG, "resolveGameDir: failed to log container info: " + e.getMessage());
        }
    }

    public static File windowsPathToUnix(Container container, String windowsPath) {
        if (container == null || windowsPath == null) return null;
        String path = windowsPath.trim().replace('/', '\\');
        if (path.isEmpty()) return null;

        int colon = path.indexOf(':');
        if (colon <= 0) {
            Log.d(TAG, "windowsPathToUnix: no drive letter in " + path);
            return null;
        }
        String driveLetter = path.substring(0, colon).toLowerCase(Locale.ENGLISH);
        String tail = path.substring(colon + 1);
        while (tail.startsWith("\\")) tail = tail.substring(1);
        String unixTail = tail.replace('\\', File.separatorChar);
        Log.d(TAG, "windowsPathToUnix: drive=" + driveLetter + " tail=" + tail);

        List<File> candidates = new ArrayList<>();
        for (String[] drive : container.drivesIterator()) {
            if (drive == null || drive.length < 2 || drive[0] == null || drive[1] == null) continue;
            String letter = drive[0].replace(":", "").trim().toLowerCase(Locale.ENGLISH);
            if (!driveLetter.equals(letter)) continue;
            File driveRoot = new File(drive[1]);
            File resolved = unixTail.isEmpty() ? driveRoot : new File(driveRoot, unixTail);
            candidates.add(resolved);
            Log.d(TAG, "windowsPathToUnix: candidate from drivesIterator=" + resolved.getAbsolutePath()
                    + " exists=" + resolved.exists());
            if (resolved.exists()) return resolved;
        }

        if ("c".equals(driveLetter) && container.getRootDir() != null) {
            File cRoot = new File(container.getRootDir(), ".wine/drive_c");
            File resolved = unixTail.isEmpty() ? cRoot : new File(cRoot, unixTail);
            candidates.add(resolved);
            Log.d(TAG, "windowsPathToUnix: candidate from C: fallback=" + resolved.getAbsolutePath()
                    + " exists=" + resolved.exists());
            if (resolved.exists()) return resolved;
        }

        if (!candidates.isEmpty()) {
            File first = candidates.get(0);
            Log.w(TAG, "windowsPathToUnix: no existing candidate, using first=" + first.getAbsolutePath());
            return first;
        }
        Log.w(TAG, "windowsPathToUnix: no mapping for drive " + driveLetter + " in " + path);
        return null;
    }

    public static InstallResult installToGameFolder(Context context, ImageFs imageFs, Container container,
                                                    Shortcut shortcut, String loaderDllName,
                                                    boolean frameGeneration, String upscaler, String quality) {
        Log.d(TAG, "installToGameFolder: shortcut=" + (shortcut != null ? shortcut.name : "null")
                + " path=" + (shortcut != null ? shortcut.path : "null")
                + " loader=" + loaderDllName + " fg=" + frameGeneration
                + " upscaler=" + upscaler + " quality=" + quality);
        File gameDir = resolveGameDir(container, shortcut);
        if (gameDir == null) {
            String msg = "Не удалось найти папку игры. Проверьте, что путь к .exe указан верно"
                    + (shortcut != null && shortcut.path != null ? ": " + shortcut.path : ".");
            Log.w(TAG, "installToGameFolder: " + msg);
            return new InstallResult(false, msg, null);
        }
        Log.d(TAG, "installToGameFolder: target gameDir=" + gameDir.getAbsolutePath()
                + " exists=" + gameDir.exists() + " isDir=" + gameDir.isDirectory());
        if (!gameDir.exists() && !gameDir.mkdirs()) {
            return new InstallResult(false, "Не удалось создать папку игры: " + gameDir.getAbsolutePath(), gameDir);
        }

        String loaderDll = normalizeLoaderDll(loaderDllName);
        AssetManager am = context.getAssets();
        byte[] buf = new byte[65536];

        try {
            backupOriginals(gameDir, loaderDll);

            for (String fileName : PACKAGE_FILES) {
                File dst = new File(gameDir, fileName);
                copyAssetIfPresent(am, ASSET_DIR + "/" + fileName, dst, buf);
            }
            for (String dirName : PACKAGE_DIRS) {
                copyAssetDirIfPresent(am, ASSET_DIR + "/" + dirName, new File(gameDir, dirName), buf);
            }

            File sourceOpti = new File(gameDir, OPTISCALER_DLL);
            File targetLoader = new File(gameDir, loaderDll);
            if (sourceOpti.isFile()) {
                copyFile(sourceOpti, targetLoader, buf);
            }

            File iniFile = new File(gameDir, OPTISCALER_INI);
            patchIni(iniFile, frameGeneration, upscaler, quality);

            FileUtils.writeString(new File(gameDir, MARKER_FILE), loaderDll + "\n");
            Log.i(TAG, "OptiScaler installed to " + gameDir.getAbsolutePath() + " as " + loaderDll);
            Log.d(TAG, "installToGameFolder: marker=" + new File(gameDir, MARKER_FILE).exists()
                    + " loader=" + new File(gameDir, loaderDll).exists()
                    + " ini=" + iniFile.exists());
            return new InstallResult(true, "OptiScaler установлен в " + gameDir.getAbsolutePath(), gameDir);
        } catch (Exception e) {
            Log.e(TAG, "OptiScaler install failed", e);
            return new InstallResult(false, "Ошибка установки OptiScaler: " + e.getMessage(), gameDir);
        }
    }

    public static InstallResult removeFromGameFolder(Container container, Shortcut shortcut) {
        File gameDir = resolveGameDir(container, shortcut);
        if (gameDir == null || !gameDir.isDirectory()) {
            return new InstallResult(false, "Папка игры не найдена.", gameDir);
        }
        try {
            restoreOriginals(gameDir);
            removeStagedFiles(gameDir);
            Log.i(TAG, "OptiScaler removed from " + gameDir.getAbsolutePath());
            return new InstallResult(true, "OptiScaler удалён из " + gameDir.getAbsolutePath(), gameDir);
        } catch (Exception e) {
            Log.e(TAG, "OptiScaler remove failed", e);
            return new InstallResult(false, "Ошибка удаления OptiScaler: " + e.getMessage(), gameDir);
        }
    }

    public static void backupOriginals(File gameDir, String loaderDllName) throws IOException {
        if (gameDir == null || !gameDir.isDirectory()) return;
        Set<String> names = new LinkedHashSet<>();
        for (String dll : PROTECTED_ORIGINAL_DLLS) names.add(dll);
        names.add(normalizeLoaderDll(loaderDllName));

        for (String name : names) {
            File target = new File(gameDir, name);
            if (!target.isFile()) continue;
            if (isOptiScalerStagedFile(gameDir, name)) continue;
            File backup = new File(gameDir, name + BACKUP_SUFFIX);
            if (!backup.exists()) {
                copyFile(target, backup, new byte[65536]);
            }
        }
    }

    public static void restoreOriginals(File gameDir) throws IOException {
        if (gameDir == null || !gameDir.isDirectory()) return;
        File[] backups = gameDir.listFiles((dir, name) -> name != null && name.endsWith(BACKUP_SUFFIX));
        if (backups == null) return;
        Arrays.sort(backups, (a, b) -> a.getName().compareTo(b.getName()));
        byte[] buf = new byte[65536];
        for (File backup : backups) {
            String originalName = backup.getName().substring(0, backup.getName().length() - BACKUP_SUFFIX.length());
            File original = new File(gameDir, originalName);
            if (original.exists() && !deleteRecursive(original)) {
                Log.w(TAG, "Failed to delete staged file before restore: " + original.getAbsolutePath());
            }
            copyFile(backup, original, buf);
            if (!backup.delete()) {
                Log.w(TAG, "Failed to delete backup: " + backup.getAbsolutePath());
            }
        }
    }

    public static void patchIni(File iniFile, boolean frameGeneration, String upscaler, String quality) throws IOException {
        if (iniFile == null) return;
        if (!iniFile.isFile()) return;

        String content = FileUtils.readString(iniFile);
        if (content == null || content.isEmpty()) return;

        String dx11 = mapUpscaler(upscaler, true);
        String dx12 = mapUpscaler(upscaler, false);
        String vulkan = mapUpscaler(upscaler, false);

        content = setIniValue(content, "Dx11Upscaler", dx11);
        content = setIniValue(content, "Dx12Upscaler", dx12);
        content = setIniValue(content, "VulkanUpscaler", vulkan);
        content = setIniValue(content, "FGType", "auto");

        content = setIniValueInSection(content, "FrameGen", "Enabled", frameGeneration ? "true" : "false");
        content = setIniValueInSection(content, "FrameGen", "FGOutput", frameGeneration ? "auto" : "0");

        String normalizedQuality = normalizeQuality(quality);
        content = setIniValueInSection(content, "QualityOverrides", "QualityRatioOverrideEnabled", "true");
        content = applyQualityPreset(content, normalizedQuality);

        FileUtils.writeString(iniFile, content);
    }

    public static void buildEnv(EnvVars envVars, String loaderDllName, boolean enabled) {
        if (envVars == null) return;
        String loaderDll = normalizeLoaderDll(loaderDllName);
        String overrideName = loaderDll.substring(0, loaderDll.length() - 4).toLowerCase(Locale.ENGLISH);

        if (!enabled) return;
        appendSemicolonEnv(envVars, "WINEDLLOVERRIDES", overrideName + "=n,b;fakenvapi=n,b;dlssg_to_fsr3_amd_is_better=n,b");
    }

    public static boolean isStaged(File gameDir) {
        return gameDir != null && new File(gameDir, MARKER_FILE).isFile();
    }

    private static void removeStagedFiles(File gameDir) {
        if (gameDir == null || !gameDir.isDirectory()) return;
        Set<String> staged = new LinkedHashSet<>();
        staged.addAll(Arrays.asList(PACKAGE_FILES));
        staged.add(MARKER_FILE);
        for (String loader : SUPPORTED_LOADER_DLLS) staged.add(loader);
        for (String name : staged) {
            File f = new File(gameDir, name);
            if (f.exists()) deleteRecursive(f);
        }
        for (String dir : PACKAGE_DIRS) {
            File d = new File(gameDir, dir);
            if (d.exists()) deleteRecursive(d);
        }
    }

    private static boolean isOptiScalerStagedFile(File gameDir, String name) {
        File marker = new File(gameDir, MARKER_FILE);
        if (!marker.isFile()) return false;
        File f = new File(gameDir, name);
        if (!f.isFile()) return false;
        String loader = readMarkerLoader(marker);
        if (name.equalsIgnoreCase(loader)) return true;
        return Arrays.asList(PACKAGE_FILES).contains(name);
    }

    private static String readMarkerLoader(File marker) {
        try {
            String s = FileUtils.readString(marker);
            if (s == null) return DLL_DXGI;
            s = s.trim();
            if (s.isEmpty()) return DLL_DXGI;
            int lineEnd = s.indexOf('\n');
            if (lineEnd >= 0) s = s.substring(0, lineEnd).trim();
            return normalizeLoaderDll(s);
        } catch (Exception ignored) {
            return DLL_DXGI;
        }
    }

    private static String mapUpscaler(String upscaler, boolean dx11) {
        String normalized = normalizeUpscaler(upscaler);
        switch (normalized) {
            case UPSCALER_DLSS:
                return "dlss";
            case UPSCALER_XESS:
                return dx11 ? "xess_12" : "xess";
            case UPSCALER_FSR:
                return dx11 ? "fsr31_12" : "fsr31";
            case UPSCALER_AUTO:
            default:
                return "auto";
        }
    }

    private static String applyQualityPreset(String content, String quality) {
        String dlss = "auto";
        String ultraQuality = "auto";
        String qualityRatio = "auto";
        String balanced = "auto";
        String performance = "auto";
        String ultraPerformance = "auto";

        switch (normalizeQuality(quality)) {
            case QUALITY_ULTRA_PERFORMANCE:
                ultraPerformance = "2.0";
                break;
            case QUALITY_PERFORMANCE:
                performance = "1.7";
                break;
            case QUALITY_BALANCED:
                balanced = "1.3";
                break;
            case QUALITY_ULTRA_QUALITY:
                ultraQuality = "1.2";
                break;
            case QUALITY_DLAA:
                dlss = "1.0";
                break;
            case QUALITY_QUALITY:
            default:
                qualityRatio = "1.0";
                break;
        }

        content = setIniValueInSection(content, "QualityOverrides", "QualityRatioDLAA", dlss);
        content = setIniValueInSection(content, "QualityOverrides", "QualityRatioUltraQuality", ultraQuality);
        content = setIniValueInSection(content, "QualityOverrides", "QualityRatioQuality", qualityRatio);
        content = setIniValueInSection(content, "QualityOverrides", "QualityRatioBalanced", balanced);
        content = setIniValueInSection(content, "QualityOverrides", "QualityRatioPerformance", performance);
        content = setIniValueInSection(content, "QualityOverrides", "QualityRatioUltraPerformance", ultraPerformance);
        return content;
    }

    private static String setIniValue(String content, String key, String value) {
        Pattern p = Pattern.compile("(?m)^\\s*" + Pattern.quote(key) + "\\s*=.*$");
        Matcher m = p.matcher(content);
        if (m.find()) {
            return m.replaceFirst(Matcher.quoteReplacement(key + "=" + value));
        }
        return content + (content.endsWith("\n") ? "" : "\n") + key + "=" + value + "\n";
    }

    private static String setIniValueInSection(String content, String section, String key, String value) {
        String[] lines = content.split("\\r?\\n", -1);
        String sectionHeader = "[" + section + "]";
        boolean inSection = false;
        int sectionStart = -1;
        int sectionEnd = lines.length;
        for (int i = 0; i < lines.length; i++) {
            String trimmed = lines[i].trim();
            if (trimmed.equalsIgnoreCase(sectionHeader)) {
                inSection = true;
                sectionStart = i;
                continue;
            }
            if (inSection && trimmed.startsWith("[") && trimmed.endsWith("]")) {
                sectionEnd = i;
                break;
            }
        }
        if (sectionStart < 0) {
            StringBuilder sb = new StringBuilder(content);
            if (!content.endsWith("\n")) sb.append('\n');
            sb.append(sectionHeader).append('\n').append(key).append('=').append(value).append('\n');
            return sb.toString();
        }

        Pattern keyPattern = Pattern.compile("^\\s*" + Pattern.quote(key) + "\\s*=.*$");
        for (int i = sectionStart + 1; i < sectionEnd; i++) {
            if (keyPattern.matcher(lines[i]).matches()) {
                lines[i] = key + "=" + value;
                return joinLines(lines, content.endsWith("\n"));
            }
        }

        List<String> out = new ArrayList<>(Arrays.asList(lines));
        out.add(sectionEnd, key + "=" + value);
        return joinLines(out.toArray(new String[0]), content.endsWith("\n"));
    }

    private static String joinLines(String[] lines, boolean trailingNewline) {
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < lines.length; i++) {
            if (i > 0) sb.append('\n');
            sb.append(lines[i]);
        }
        String result = sb.toString();
        if (trailingNewline && !result.endsWith("\n")) result += "\n";
        return result;
    }

    private static void copyAssetIfPresent(AssetManager am, String assetPath, File dst, byte[] buf) {
        try (InputStream in = am.open(assetPath)) {
            copyStreamToFile(in, dst, buf);
        } catch (IOException ignored) {
        }
    }

    private static void copyAssetDirIfPresent(AssetManager am, String assetDir, File dstDir, byte[] buf) {
        try {
            String[] children = am.list(assetDir);
            if (children == null || children.length == 0) return;
            if (!dstDir.exists() && !dstDir.mkdirs()) return;
            for (String child : children) {
                String childAsset = assetDir + "/" + child;
                File childDst = new File(dstDir, child);
                String[] grandChildren = am.list(childAsset);
                if (grandChildren != null && grandChildren.length > 0) {
                    copyAssetDirIfPresent(am, childAsset, childDst, buf);
                } else {
                    copyAssetIfPresent(am, childAsset, childDst, buf);
                }
            }
        } catch (Exception e) {
            Log.w(TAG, "Failed copying asset dir " + assetDir + ": " + e.getMessage());
        }
    }

    private static void copyFile(File src, File dst, byte[] buf) throws IOException {
        if (dst.getParentFile() != null && !dst.getParentFile().exists()) dst.getParentFile().mkdirs();
        try (InputStream in = new FileInputStream(src)) {
            copyStreamToFile(in, dst, buf);
        }
    }

    private static void copyStreamToFile(InputStream in, File dst, byte[] buf) throws IOException {
        if (dst.getParentFile() != null && !dst.getParentFile().exists()) dst.getParentFile().mkdirs();
        try (OutputStream out = new FileOutputStream(dst, false)) {
            int n;
            while ((n = in.read(buf)) > 0) out.write(buf, 0, n);
            out.flush();
        }
    }

    private static boolean deleteRecursive(File f) {
        if (f == null || !f.exists()) return true;
        if (f.isDirectory()) {
            File[] children = f.listFiles();
            if (children != null) {
                for (File c : children) deleteRecursive(c);
            }
        }
        return f.delete();
    }

    private static void appendSemicolonEnv(EnvVars envVars, String key, String items) {
        if (items == null || items.isEmpty()) return;
        String cur = envVars.get(key);
        if (cur == null || cur.isEmpty()) {
            envVars.put(key, items);
            return;
        }
        for (String item : items.split(";")) {
            if (item.isEmpty()) continue;
            String name = item.split("=", 2)[0].trim().toLowerCase(Locale.ENGLISH);
            if (name.isEmpty()) continue;
            boolean exists = false;
            for (String existing : cur.split(";")) {
                String existingName = existing.split("=", 2)[0].trim().toLowerCase(Locale.ENGLISH);
                if (name.equals(existingName)) {
                    exists = true;
                    break;
                }
            }
            if (!exists) cur = cur + ";" + item;
        }
        envVars.put(key, cur);
    }
}
