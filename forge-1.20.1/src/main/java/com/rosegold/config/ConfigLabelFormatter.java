package com.rosegold.config;

import net.minecraft.client.resources.language.I18n;
import java.util.List;

public final class ConfigLabelFormatter {
    private ConfigLabelFormatter() {}

    public static String formatCategory(String modId, String rawCat) {
        String dotPath = rawCat.replace(" > ", ".");
        String[] keys = {
            modId + ".config.category." + dotPath,
            modId + ".config." + dotPath,
            "config." + modId + "." + dotPath
        };
        for (String k : keys) {
            if (I18n.exists(k)) return I18n.get(k);
        }
        String[] parts = rawCat.split(" > ");
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < parts.length; i++) {
            if (i > 0) sb.append(" > ");
            sb.append(humanize(parts[i]));
        }
        return sb.toString();
    }

    public static String formatKey(String modId, List<String> path, String rawKey) {
        String label = rawLabel(modId, path, rawKey);
        return rawKey.endsWith("Ms") || rawKey.endsWith("Ticks") ? label.replaceAll("\\s*\\([^()]*\\)$", "") : label;
    }

    private static String rawLabel(String modId, List<String> path, String rawKey) {
        String fullDot = String.join(".", path);
        String[] keys = {
            modId + ".config." + fullDot,
            modId + ".config." + rawKey,
            modId + ".config.trigger." + rawKey,
            "config." + modId + "." + fullDot,
            "config." + modId + "." + rawKey
        };
        for (String k : keys) {
            if (I18n.exists(k)) return I18n.get(k);
        }
        String h = humanize(rawKey);
        if ("Enable 3D World Subtitles".equalsIgnoreCase(h)) return "Enable World Subtitles";
        return h;
    }

    public static String humanize(String raw) {
        if (raw == null || raw.isEmpty()) return "";
        String spaced = raw.replace('_', ' ').replace('-', ' ').replaceAll("([a-z0-9])([A-Z])", "$1 $2").trim();
        String[] words = spaced.split("\\s+");
        StringBuilder out = new StringBuilder();
        for (int i = 0; i < words.length; i++) {
            String w = words[i];
            if (w.isEmpty()) continue;
            if (i > 0) out.append(' ');
            if (w.equalsIgnoreCase("ms") && i > 0) out.append("(ms)");
            else if (w.equalsIgnoreCase("id") || w.equalsIgnoreCase("ru") || w.equalsIgnoreCase("en") || w.equalsIgnoreCase("hex") || w.equalsIgnoreCase("ogg")) out.append(w.toUpperCase());
            else out.append(Character.toUpperCase(w.charAt(0))).append(w.substring(1));
        }
        return out.toString();
    }
}