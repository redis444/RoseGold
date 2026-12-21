package com.rosegold.config;

import net.neoforged.neoforge.common.ModConfigSpec;
import java.util.List;

public record ConfigEntryData(
    List<String> path, String key, String comment,
    ModConfigSpec.ConfigValue<Object> configValue,
    ModConfigSpec.ValueSpec valueSpec,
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

    public static Double[] extractRange(ModConfigSpec.ValueSpec vs) {
        if (vs == null) return new Double[]{null, null};
        Object r = vs.getRange();
        if (r != null) {
            try {
                Object min = r.getClass().getMethod("min").invoke(r);
                Object max = r.getClass().getMethod("max").invoke(r);
                if (min instanceof Number n1 && max instanceof Number n2) {
                    return new Double[]{n1.doubleValue(), n2.doubleValue()};
                }
            } catch (Throwable ignored) {}
            String s = r.toString();
            int idx = s.indexOf('~');
            int len = 1;
            if (idx < 0) { idx = s.indexOf(".."); len = 2; }
            if (idx > 0) {
                try {
                    String left = s.substring(0, idx).replaceAll("[^0-9.\\-E]", "");
                    String right = s.substring(idx + len).replaceAll("[^0-9.\\-E]", "");
                    if (!left.isEmpty() && !right.isEmpty()) {
                        return new Double[]{Double.parseDouble(left), Double.parseDouble(right)};
                    }
                } catch (Throwable ignored) {}
            }
        }
        return new Double[]{null, null};
    }
}