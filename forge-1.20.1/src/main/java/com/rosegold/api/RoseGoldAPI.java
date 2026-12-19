package com.rosegold.api;

import net.minecraft.client.gui.screens.Screen;
import net.minecraft.resources.ResourceLocation;
import java.util.*;
import java.util.function.Function;

public final class RoseGoldAPI {
    public record ModEntry(String modId, String displayName, String subtitle, ResourceLocation bannerTex, Function<Screen, Screen> screenFactory) {}

    private static final Map<String, ModEntry> REGISTERED_MODS = new LinkedHashMap<>();
    public interface VoiceBridge {
        void onSelectOgg(String fileName);
        boolean playOgg(net.minecraft.client.Minecraft mc, java.util.UUID id, String fileName, float pitch, float volume);
        void syncToServer();
    }
    private static final Map<String, Function<Screen, Screen>> SIMULATOR_SCREENS = new HashMap<>();
    private static volatile VoiceBridge voiceBridge;
    public static void registerVoiceBridge(VoiceBridge bridge) { voiceBridge = bridge; }
    public static VoiceBridge getVoiceBridge() { return voiceBridge; }
    private RoseGoldAPI() {}

    public static void registerMod(String modId, String displayName, String subtitle, ResourceLocation bannerTex, Function<Screen, Screen> screenFactory) {
        REGISTERED_MODS.put(modId, new ModEntry(modId, displayName, subtitle, bannerTex, screenFactory));
    }

    public static void registerCustomConfigScreen(String modId, Function<Screen, Screen> screenFactory) {
        ModEntry old = REGISTERED_MODS.get(modId);
        REGISTERED_MODS.put(modId, new ModEntry(
            modId, old != null ? old.displayName() : modId, old != null ? old.subtitle() : "",
            old != null ? old.bannerTex() : null, screenFactory
        ));
    }

    public static void registerStageSimulator(String modId, Function<Screen, Screen> simulatorFactory) {
        SIMULATOR_SCREENS.put(modId, simulatorFactory);
    }

    public static Optional<Function<Screen, Screen>> getStageSimulator(String modId) {
        return Optional.ofNullable(SIMULATOR_SCREENS.get(modId));
    }

    public static Collection<ModEntry> getRegisteredMods() { return Collections.unmodifiableCollection(REGISTERED_MODS.values()); }

    public static Optional<Function<Screen, Screen>> getCustomConfigScreen(String modId) {
        ModEntry e = REGISTERED_MODS.get(modId);
        return e != null ? Optional.ofNullable(e.screenFactory()) : Optional.empty();
    }
}