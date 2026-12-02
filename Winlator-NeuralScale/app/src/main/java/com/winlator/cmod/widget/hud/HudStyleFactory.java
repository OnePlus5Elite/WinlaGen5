package com.winlator.cmod.widget.hud;

import android.content.Context;

import androidx.annotation.StringRes;

import com.winlator.cmod.R;

import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Registry for HUD looks. Add a style by implementing {@link HudStyle} and calling
 * {@link #register(String, int, Provider)} from the static block (or app startup).
 * The first entry is the fallback and must keep working for old installations.
 */
public final class HudStyleFactory {
    public static final String KEY_STYLE = "hud_style";
    public static final String DEFAULT_STYLE = ClassicHudStyle.ID;

    public interface Provider {
        HudStyle create(Context context);
    }

    public static final class Entry {
        public final String id;
        public final int titleRes;

        Entry(String id, int titleRes) {
            this.id = id;
            this.titleRes = titleRes;
        }
    }

    private static final Map<String, Entry> ENTRIES = new LinkedHashMap<>();
    private static final Map<String, Provider> PROVIDERS = new LinkedHashMap<>();

    static {
        register(ClassicHudStyle.ID, R.string.hud_style_classic, ClassicHudStyle::new);
        register(AfterburnerStyle.ID, R.string.hud_style_afterburner, AfterburnerStyle::new);
        register(MangoHudStyle.ID, R.string.hud_style_mangohud, MangoHudStyle::new);
        register(MinimalStyle.ID, R.string.hud_style_minimal, MinimalStyle::new);
        register(PillStyle.ID, R.string.hud_style_pill, PillStyle::new);
        register(RetroStyle.ID, R.string.hud_style_retro, RetroStyle::new);
    }

    private HudStyleFactory() {}

    public static synchronized void register(String id, @StringRes int titleRes, Provider provider) {
        if (id == null || id.isEmpty() || titleRes == 0 || provider == null) return;
        ENTRIES.put(id, new Entry(id, titleRes));
        PROVIDERS.put(id, provider);
    }

    public static String normalize(String id) {
        if (id != null && PROVIDERS.containsKey(id)) return id;
        return DEFAULT_STYLE;
    }

    public static HudStyle create(Context context, String id) {
        String normalized = normalize(id);
        Provider provider = PROVIDERS.get(normalized);
        return provider != null ? provider.create(context) : new ClassicHudStyle(context);
    }

    public static List<Entry> entries() {
        return Collections.unmodifiableList(new ArrayList<>(ENTRIES.values()));
    }

    @StringRes
    public static int titleRes(String id) {
        Entry entry = ENTRIES.get(normalize(id));
        return entry != null ? entry.titleRes : R.string.hud_style_classic;
    }
}
