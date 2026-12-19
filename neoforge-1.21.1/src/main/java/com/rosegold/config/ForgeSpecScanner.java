package com.rosegold.config;

import com.electronwill.nightconfig.core.UnmodifiableConfig;
import net.neoforged.fml.ModContainer;
import net.neoforged.fml.ModList;
import net.neoforged.fml.config.ModConfig;
import net.neoforged.neoforge.common.ModConfigSpec;
import java.lang.reflect.Field;
import java.util.*;

public final class ForgeSpecScanner {
    private ForgeSpecScanner() {}

    @SuppressWarnings("unchecked")
    public static List<ModConfig> getModConfigs(String modId) {
        Optional<? extends ModContainer> container = ModList.get().getModContainerById(modId);
        if (container.isEmpty()) return List.of();
        try {
            Field f = ModContainer.class.getDeclaredField("configs");
            f.setAccessible(true);
            Object raw = f.get(container.get());
            if (raw instanceof Map<?, ?> map) {
                return new ArrayList<>((Collection<ModConfig>) map.values());
            }
        } catch (Throwable ignored) {}
        return List.of();
    }

    public static List<ConfigEntryData> scan(ModConfigSpec spec) {
        List<ConfigEntryData> result = new ArrayList<>();
        collectRecursive(spec, spec.getValues(), new ArrayList<>(), result);
        return result;
    }

    @SuppressWarnings("unchecked")
    private static void collectRecursive(ModConfigSpec spec, UnmodifiableConfig cfg, List<String> prefix, List<ConfigEntryData> out) {
        for (UnmodifiableConfig.Entry entry : cfg.entrySet()) {
            List<String> path = new ArrayList<>(prefix);
            path.add(entry.getKey());
            Object raw = entry.getValue();
            if (raw instanceof UnmodifiableConfig sub) {
                collectRecursive(spec, sub, path, out);
            } else if (raw instanceof ModConfigSpec.ConfigValue<?> cv) {
                ModConfigSpec.ValueSpec vs = spec.getSpec().get(path);
                if (vs != null) {
                    String comment = vs.getComment() != null ? vs.getComment() : "";
                    Double[] range = ConfigEntryData.extractRange(vs);
                    out.add(new ConfigEntryData(List.copyOf(path), entry.getKey(), comment,
                        (ModConfigSpec.ConfigValue<Object>) cv, vs, range[0], range[1]));
                }
            }
        }
    }
}