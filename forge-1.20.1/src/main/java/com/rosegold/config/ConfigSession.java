package com.rosegold.config;

import net.minecraftforge.fml.config.ModConfig;
import java.util.*;

public final class ConfigSession {
    private final ModConfig modConfig;
    private final List<ConfigEntryData> entries;
    private final Map<List<String>, Object> workingValues = new LinkedHashMap<>();
    private final Map<List<String>, Object> initialValues = new LinkedHashMap<>();

    public ConfigSession(ModConfig modConfig, List<ConfigEntryData> entries) {
        this.modConfig = modConfig;
        this.entries = entries;
        for (ConfigEntryData e : entries) {
            Object val = copyIfList(e.configValue().get());
            initialValues.put(e.path(), val);
            workingValues.put(e.path(), copyIfList(val));
        }
    }

    public List<ConfigEntryData> entries() { return entries; }
    public ModConfig modConfig() { return modConfig; }
    public Object get(List<String> path) { return workingValues.get(path); }
    public void set(List<String> path, Object value) { workingValues.put(path, copyIfList(value)); }

    public boolean isModified(ConfigEntryData entry) {
        return !Objects.equals(workingValues.get(entry.path()), initialValues.get(entry.path()));
    }

    public boolean isDirty() {
        for (ConfigEntryData e : entries) if (isModified(e)) return true;
        return false;
    }

    public void resetEntry(ConfigEntryData entry) { workingValues.put(entry.path(), copyIfList(entry.getDefault())); }
    public void resetAll() { for (ConfigEntryData e : entries) resetEntry(e); }

    public void save() {
        for (ConfigEntryData e : entries) {
            Object newVal = workingValues.get(e.path());
            if (!Objects.equals(newVal, e.configValue().get())) {
                e.configValue().set(copyIfList(newVal));
                initialValues.put(e.path(), copyIfList(newVal));
            }
        }
        modConfig.save();
    }

    private static Object copyIfList(Object v) {
        return (v instanceof List<?> list) ? new ArrayList<>(list) : v;
    }
}