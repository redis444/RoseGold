package com.rosegold.config;

import net.minecraftforge.common.ForgeConfigSpec;
import java.util.List;

public record ConfigEntryData(
    List<String> path, String key, String comment,
    ForgeConfigSpec.ConfigValue<Object> configValue,
    ForgeConfigSpec.ValueSpec valueSpec
) {
    public Object getDefault() { return valueSpec.getDefault(); }
}