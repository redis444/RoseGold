package com.rosegold.config;

import net.minecraftforge.common.ForgeConfigSpec;
import java.util.List;

public record ConfigEntryData(
    List<String> path, String key, String comment,
    ForgeConfigSpec.ConfigValue<Object> configValue,
    ForgeConfigSpec.ValueSpec valueSpec,
    Double minVal, Double maxVal
) {
    public Object getDefault() { return valueSpec.getDefault(); }

    public String category() {
        return path.size() > 1 ? String.join(" > ", path.subList(0, path.size() - 1)) : "general";
    }

    public boolean isHexColor() {
        Object def = getDefault();
        return def instanceof String s && s.matches("^#[0-9A-Fa-f]{6}$");
    }

    public static Double[] extractRange(ForgeConfigSpec.ValueSpec vs) {
        try {
            Object range = vs.getRange();
            if (range != null) {
                String s = range.toString();
                int idx = s.indexOf("..");
                if (idx > 0) {
                    double min = Double.parseDouble(s.substring(0, idx).replaceAll("[^0-9.\\-E]", ""));
                    double max = Double.parseDouble(s.substring(idx + 2).replaceAll("[^0-9.\\-E]", ""));
                    return new Double[]{min, max};
                }
            }
        } catch (Throwable ignored) {}
        return new Double[]{null, null};
    }
}