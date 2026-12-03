package com.winlator.cmod.core;

import android.content.Context;

import org.json.JSONArray;
import org.json.JSONObject;

import java.io.BufferedReader;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Locale;

public final class OptiScalerCompatibility {
    public static final class Entry {
        public final String name;
        public final List<String> inputs;
        public final String notes;

        public Entry(String name, List<String> inputs, String notes) {
            this.name = name;
            this.inputs = inputs;
            this.notes = notes == null ? "" : notes;
        }
    }

    private static final String ASSET = "optiscaler_compatibility.json";
    private static volatile List<Entry> cache;

    private OptiScalerCompatibility() {}

    public static List<Entry> load(Context context) {
        List<Entry> local = cache;
        if (local != null) return local;
        synchronized (OptiScalerCompatibility.class) {
            if (cache != null) return cache;
            List<Entry> out = new ArrayList<>();
            try (InputStream is = context.getAssets().open(ASSET);
                 BufferedReader br = new BufferedReader(new InputStreamReader(is, StandardCharsets.UTF_8))) {
                StringBuilder sb = new StringBuilder();
                String line;
                while ((line = br.readLine()) != null) sb.append(line);
                JSONArray arr = new JSONArray(sb.toString());
                for (int i = 0; i < arr.length(); i++) {
                    JSONObject obj = arr.optJSONObject(i);
                    if (obj == null) continue;
                    String name = obj.optString("name", "").trim();
                    if (name.isEmpty()) continue;
                    ArrayList<String> inputs = new ArrayList<>();
                    JSONArray ins = obj.optJSONArray("inputs");
                    if (ins != null) {
                        for (int j = 0; j < ins.length(); j++) {
                            String in = ins.optString(j, "").trim();
                            if (!in.isEmpty()) inputs.add(in);
                        }
                    }
                    out.add(new Entry(name, Collections.unmodifiableList(inputs), obj.optString("notes", "").trim()));
                }
            } catch (Exception ignored) {}
            cache = Collections.unmodifiableList(out);
            return cache;
        }
    }

    public static Entry findForPath(Context context, String gamePath) {
        if (gamePath == null || gamePath.trim().isEmpty()) return null;
        String normPath = normalize(gamePath);
        String file = normPath;
        int slash = Math.max(file.lastIndexOf('/'), file.lastIndexOf('\\'));
        if (slash >= 0) file = file.substring(slash + 1);
        if (file.endsWith(".exe")) file = file.substring(0, file.length() - 4);
        String base = file.trim();
        if (base.isEmpty()) return null;
        Entry best = null;
        int bestScore = -1;
        for (Entry e : load(context)) {
            String name = normalize(e.name);
            int score = scoreMatch(normPath, base, name);
            if (score > bestScore) {
                bestScore = score;
                best = e;
            }
        }
        return bestScore >= 60 ? best : null;
    }

    private static int scoreMatch(String normPath, String base, String name) {
        if (name.isEmpty()) return -1;
        if (base.equals(name)) return 100;
        if (normPath.contains(name)) return 90;
        if (base.contains(name) || name.contains(base)) return 75;
        String[] tokens = name.split("[^a-z0-9]+");
        int hits = 0;
        int total = 0;
        for (String t : tokens) {
            if (t.length() < 3) continue;
            total++;
            if (base.contains(t) || normPath.contains(t)) hits++;
        }
        if (total == 0) return -1;
        return (hits * 70) / total;
    }

    private static String normalize(String s) {
        return s.toLowerCase(Locale.ROOT).replace('\u2019', '\'').replaceAll("[^a-z0-9/\\\\. ]+", " ").replaceAll("\\s+", " ").trim();
    }
}
