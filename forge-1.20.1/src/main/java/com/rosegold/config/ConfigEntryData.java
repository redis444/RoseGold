package com.rosegold.config;

import net.minecraftforge.common.ForgeConfigSpec;
import java.lang.reflect.Field;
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
            Field f = ForgeConfigSpec.ValueSpec.class.getDeclaredField("range");
            f.setAccessible(true);
            Object range = f.get(vs);
            if (range != null) {
                Field minF = range.getClass().getDeclaredField("min");
                Field maxF = range.getClass().getDeclaredField("max");
                minF.setAccessible(true);
                maxF.setAccessible(true);
                Object min = minF.get(range);
                Object max = maxF.get(range);
                if (min instanceof Number n1 && max instanceof Number n2) {
                    return new Double[]{n1.doubleValue(), n2.doubleValue()};
                }
            }
        } catch (Throwable ignored) {}
        return new Double[]{null, null};
    }
}