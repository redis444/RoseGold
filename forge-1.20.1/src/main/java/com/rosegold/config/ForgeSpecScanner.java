package com.rosegold.config;

import com.electronwill.nightconfig.core.UnmodifiableConfig;
import net.minecraftforge.common.ForgeConfigSpec;
import net.minecraftforge.fml.ModContainer;
import net.minecraftforge.fml.ModList;
import net.minecraftforge.fml.config.ModConfig;
import net.minecraftforge.fml.util.ObfuscationReflectionHelper;
import java.util.*;

public final class ForgeSpecScanner {
    private ForgeSpecScanner() {}

    public static List<ModConfig> getModConfigs(String modId) {
        Optional<? extends ModContainer> container = ModList.get().getModContainerById(modId);
        if (container.isEmpty()) return List.of();
        try {
            EnumMap<ModConfig.Type, ModConfig> map = ObfuscationReflectionHelper.getPrivateValue(
                ModContainer.class, container.get(), "configs"
            );
            return map == null ? List.of() : new ArrayList<>(map.values());
        } catch (Throwable t) {
            return List.of();
        }
    }

    public static List<ConfigEntryData> scan(ForgeConfigSpec spec) {
        List<ConfigEntryData> result = new ArrayList<>();
        collectRecursive(spec, spec.getValues(), new ArrayList<>(), result);
        return result;
    }

    @SuppressWarnings("unchecked")
    private static void collectRecursive(ForgeConfigSpec spec, UnmodifiableConfig cfg, List<String> prefix, List<ConfigEntryData> out) {
        for (UnmodifiableConfig.Entry entry : cfg.entrySet()) {
            List<String> path = new ArrayList<>(prefix);
            path.add(entry.getKey());
            Object raw = entry.getValue();
            if (raw instanceof UnmodifiableConfig sub) {
                collectRecursive(spec, sub, path, out);
            } else if (raw instanceof ForgeConfigSpec.ConfigValue<?> cv) {
                ForgeConfigSpec.ValueSpec vs = spec.getSpec().get(path);
                if (vs != null) {
                    String comment = vs.getComment() != null ? vs.getComment() : "";
                    Double[] range = ConfigEntryData.extractRange(vs);
                    out.add(new ConfigEntryData(List.copyOf(path), entry.getKey(), comment,
                        (ForgeConfigSpec.ConfigValue<Object>) cv, vs, range[0], range[1]));
                }
            }
        }
    }
}