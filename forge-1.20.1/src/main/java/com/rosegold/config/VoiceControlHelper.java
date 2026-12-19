package com.rosegold.config;

import net.minecraft.Util;
import net.minecraft.client.Minecraft;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraftforge.fml.loading.FMLPaths;
import java.io.File;
import java.util.*;

public final class VoiceControlHelper {
    private static final Random RNG = new Random();
    private VoiceControlHelper() {}

    public static boolean isVoiceSelector(String modId, ConfigEntryData e) {
        return e.key().replace("_", "").toLowerCase(java.util.Locale.ROOT).endsWith("voicetype");
    }

    public static boolean isHiddenCompanion(String modId, ConfigEntryData e) {
        return e.key().replace("_", "").toLowerCase(java.util.Locale.ROOT).endsWith("customvoicefile");
    }

    public static File getSoundsDir(String modId) {
        File dir = FMLPaths.CONFIGDIR.get().resolve(modId).resolve("sounds").toFile();
        if (!dir.exists()) dir.mkdirs();
        return dir;
    }

    public static List<String> listOggFiles(String modId) {
        File dir = getSoundsDir(modId);
        File[] files = dir.listFiles((d, name) -> name.toLowerCase(Locale.ROOT).endsWith(".ogg"));
        if (files == null || files.length == 0) return List.of();
        List<String> out = new ArrayList<>();
        for (File f : files) out.add(f.getName());
        out.sort(String.CASE_INSENSITIVE_ORDER);
        return out;
    }

    public static String getDisplayLabel(ConfigSession s, ConfigEntryData e) {
        String modId = s.modConfig().getModId();
        ConfigEntryData customEntry = findCustomEntry(s);
        if (customEntry != null) {
            String curFile = String.valueOf(s.get(customEntry.path())).trim();
            if (!curFile.isEmpty()) return curFile;
        }
        return String.valueOf(s.get(e.path()));
    }

    public static void cycleVoice(ConfigSession s, ConfigEntryData e, int dir) {
        String modId = s.modConfig().getModId();
        Object cur = s.get(e.path());
        if (!(cur instanceof Enum<?> en)) return;
        Object[] enums = en.getDeclaringClass().getEnumConstants();
        List<String> oggs = listOggFiles(modId);
        List<String> all = new ArrayList<>();
        for (Object o : enums) all.add(o.toString());
        for (String f : oggs) all.add("OGG:" + f);

        ConfigEntryData customEntry = findCustomEntry(s);
        String curFile = customEntry != null ? String.valueOf(s.get(customEntry.path())).trim() : "";
        int idx = !curFile.isEmpty() ? all.indexOf("OGG:" + curFile) : en.ordinal();
        if (idx < 0) idx = 0;
        int next = Math.floorMod(idx + dir, all.size());
        String pick = all.get(next);
        if (pick.startsWith("OGG:")) {
            if (customEntry != null) s.set(customEntry.path(), pick.substring(4));
        } else {
            if (customEntry != null) s.set(customEntry.path(), "");
            for (Object o : enums) if (o.toString().equals(pick)) { s.set(e.path(), o); break; }
        }
    }

    public static void playPreview(ConfigSession s, ConfigEntryData e) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.getSoundManager() == null) return;
        String label = getDisplayLabel(s, e).toUpperCase(Locale.ROOT);
        SoundEvent se = switch (label) {
            case "FLUTE" -> SoundEvents.NOTE_BLOCK_FLUTE.value();
            case "GUITAR" -> SoundEvents.NOTE_BLOCK_GUITAR.value();
            case "XYLOPHONE" -> SoundEvents.NOTE_BLOCK_XYLOPHONE.value();
            case "BANJO" -> SoundEvents.NOTE_BLOCK_BANJO.value();
            case "BASS" -> SoundEvents.NOTE_BLOCK_BASS.value();
            default -> SoundEvents.NOTE_BLOCK_HARP.value();
        };
        float pitch = 0.90f + RNG.nextFloat() * 0.14f;
        mc.getSoundManager().play(SimpleSoundInstance.forUI(se, pitch, 0.85f));
    }

    private static ConfigEntryData findCustomEntry(ConfigSession s) {
        for (ConfigEntryData item : s.entries())
            if (item.key().replace("_", "").toLowerCase(java.util.Locale.ROOT).endsWith("customvoicefile")) return item;
        return null;
    }
}