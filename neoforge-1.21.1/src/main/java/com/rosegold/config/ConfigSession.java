package com.rosegold.config;

import net.neoforged.fml.config.IConfigSpec;
import net.neoforged.fml.config.ModConfig;
import net.neoforged.neoforge.common.ModConfigSpec;
import java.util.*;

public final class ConfigSession {
    private final ModConfig modConfig;
    private final List<ConfigEntryData> entries;
    private final Map<List<String>, Object> draft = new LinkedHashMap<>();
    private final Map<List<String>, Object> baseline = new LinkedHashMap<>();

    public ConfigSession(ModConfig modConfig, List<ConfigEntryData> entries) {
        this.modConfig = modConfig;
        this.entries = entries;
        for (ConfigEntryData e : entries) { Object v = readLive(e); draft.put(e.path(), v); baseline.put(e.path(), v); }
    }

    private Object readLive(ConfigEntryData e) {
        if (modConfig.getLoadedConfig() != null && modConfig.getLoadedConfig().config().contains(e.path())) {
            Object raw = modConfig.getLoadedConfig().config().get(e.path());
            Object specVal = e.configValue().get();
            if (specVal instanceof Enum<?> en && raw instanceof String str) {
                for (Object c : en.getDeclaringClass().getEnumConstants())
                    if (c.toString().equalsIgnoreCase(str)) return c;
            }
            if (raw instanceof Number n && e.getDefault() instanceof Integer) return (int) Math.round(n.doubleValue());
            if (raw != null) return raw;
        }
        return e.configValue().get();
    }

    public ModConfig modConfig() { return modConfig; }
    public List<ConfigEntryData> entries() { return entries; }
    public Object get(List<String> path) { return draft.get(path); }
    public void set(List<String> path, Object val) { draft.put(path, val); }

    public boolean isModified(ConfigEntryData e) {
        return !Objects.equals(draft.get(e.path()), e.configValue().getDefault());
    }

    public boolean isDirty() {
        for (ConfigEntryData e : entries)
            if (!Objects.equals(draft.get(e.path()), baseline.get(e.path()))) return true;
        return false;
    }

    public void resetEntry(ConfigEntryData e) { draft.put(e.path(), e.configValue().getDefault()); }

    public void resetAll() {
        for (ConfigEntryData e : entries) draft.put(e.path(), e.configValue().getDefault());
    }

    @SuppressWarnings({"unchecked", "rawtypes"})
    public void save() {
        for (ConfigEntryData e : entries) {
            Object val = draft.get(e.path());
            if (val == null || Objects.equals(val, baseline.get(e.path()))) continue;
            baseline.put(e.path(), val);
            ((ModConfigSpec.ConfigValue) e.configValue()).set(val);
            if (modConfig.getLoadedConfig() != null) {
                modConfig.getLoadedConfig().config().set(e.path(), val instanceof Enum<?> en ? en.name() : val);
            }
        }
        IConfigSpec spec = modConfig.getSpec();
        net.minecraft.Util.ioPool().execute(() -> { try { if (spec instanceof ModConfigSpec mcs) mcs.save(); if (modConfig.getLoadedConfig() != null) modConfig.getLoadedConfig().save(); } catch (Throwable ignored) {} });
    }
}