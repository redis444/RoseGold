package com.rosegold.api;

import net.minecraft.client.gui.screens.Screen;
import java.util.HashMap;
import java.util.Map;
import java.util.Optional;
import java.util.function.Function;

public final class RoseGoldAPI {
    private static final Map<String, Function<Screen, Screen>> CUSTOM_CONFIG_SCREENS = new HashMap<>();
    private RoseGoldAPI() {}

    public static void registerCustomConfigScreen(String modId, Function<Screen, Screen> screenFactory) {
        CUSTOM_CONFIG_SCREENS.put(modId, screenFactory);
    }

    public static Optional<Function<Screen, Screen>> getCustomConfigScreen(String modId) {
        return Optional.ofNullable(CUSTOM_CONFIG_SCREENS.get(modId));
    }
}