package com.rosegold.config;

import net.minecraft.client.Minecraft;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraftforge.fml.loading.FMLPaths;
import java.io.File;
import java.util.*;

public final class VoiceControlHelper {
    private static final Random RNG = new Random();
    private static final List<String> FALLBACK_VOICES = List.of("AUTO", "HARP", "FLUTE", "GUITAR", "XYLOPHONE", "BANJO", "BASS");
    private static int notesLeft = 0;
    private static long nextNoteAtMs = 0L;
    private static long cooldownUntilMs = 0L;
    private static SoundEvent activeSound = SoundEvents.NOTE_BLOCK_HARP.value();
    private static float activeBasePitch = 0.96f;
    private static float activeVolume = 0.85f;

    private VoiceControlHelper() {}

    public static boolean isVoiceSelector(String modId, ConfigEntryData e) {
        return e.key().replace("_", "").toLowerCase(Locale.ROOT).endsWith("voicetype");
    }

    public static boolean isHiddenCompanion(String modId, ConfigEntryData e) {
        return e.key().replace("_", "").toLowerCase(Locale.ROOT).endsWith("customvoicefile");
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
        ConfigEntryData customEntry = findCustomEntry(s);
        if (customEntry != null) {
            Object rawCustom = s.get(customEntry.path());
            String curFile = rawCustom == null ? "" : String.valueOf(rawCustom).trim();
            if (!curFile.isEmpty()) return curFile;
        }
        Object v = s.get(e.path());
        return v == null ? "AUTO" : String.valueOf(v);
    }

    public static void cycleVoice(ConfigSession s, ConfigEntryData e, int dir) {
        String modId = s.modConfig().getModId();
        Object cur = s.get(e.path());
        Object specDef = e.configValue().getDefault();
        Object[] enumConsts = null;
        if (cur != null && cur.getClass().isEnum()) enumConsts = cur.getClass().getEnumConstants();
        else if (specDef != null && specDef.getClass().isEnum()) enumConsts = specDef.getClass().getEnumConstants();

        List<String> all = new ArrayList<>();
        if (enumConsts != null) {
            for (Object o : enumConsts) all.add(o.toString().toUpperCase(Locale.ROOT));
        } else {
            all.addAll(FALLBACK_VOICES);
        }
        for (String f : listOggFiles(modId)) all.add("OGG:" + f);

        ConfigEntryData customEntry = findCustomEntry(s);
        String curFile = (customEntry != null && s.get(customEntry.path()) != null) ? String.valueOf(s.get(customEntry.path())).trim() : "";
        String curKey = !curFile.isEmpty() ? ("OGG:" + curFile) : String.valueOf(cur).toUpperCase(Locale.ROOT);
        int idx = all.indexOf(curKey);
        if (idx < 0) idx = 0;

        String pick = all.get(Math.floorMod(idx + dir, all.size()));
        if (pick.startsWith("OGG:")) {
            if (customEntry != null) s.set(customEntry.path(), pick.substring(4));
        } else {
            if (customEntry != null) s.set(customEntry.path(), "");
            if (enumConsts != null) {
                for (Object o : enumConsts) {
                    if (o.toString().equalsIgnoreCase(pick)) { s.set(e.path(), o); break; }
                }
            } else {
                s.set(e.path(), pick);
            }
        }
    }

    public static void playPreview(ConfigSession s, ConfigEntryData e) {
        long now = System.currentTimeMillis();
        if (now < cooldownUntilMs) return;
        cooldownUntilMs = now + 700L;

        String label = getDisplayLabel(s, e);
        activePitchFromConfig(s);
        if (label.toLowerCase(Locale.ROOT).endsWith(".ogg") && tryPlayDialoguesCustomOgg(label)) {
            notesLeft = 0;
            return;
        }
        activeSound = switch (label.toUpperCase(Locale.ROOT)) {
            case "FLUTE" -> SoundEvents.NOTE_BLOCK_FLUTE.value();
            case "GUITAR" -> SoundEvents.NOTE_BLOCK_GUITAR.value();
            case "XYLOPHONE" -> SoundEvents.NOTE_BLOCK_XYLOPHONE.value();
            case "BANJO" -> SoundEvents.NOTE_BLOCK_BANJO.value();
            case "BASS" -> SoundEvents.NOTE_BLOCK_BASS.value();
            default -> SoundEvents.NOTE_BLOCK_HARP.value();
        };
        notesLeft = 5;
        nextNoteAtMs = now;
    }

    public static void tickAudio() {
        if (notesLeft <= 0) return;
        long now = System.currentTimeMillis();
        if (now < nextNoteAtMs) return;
        Minecraft mc = Minecraft.getInstance();
        if (mc.getSoundManager() != null) {
            float pitch = activeBasePitch + RNG.nextFloat() * 0.12f;
            mc.getSoundManager().play(SimpleSoundInstance.forUI(activeSound, pitch, activeVolume));
        }
        notesLeft--;
        nextNoteAtMs = now + 95L;
    }

    private static void activePitchFromConfig(ConfigSession s) {
        activeBasePitch = 0.96f;
        activeVolume = 0.85f;
        for (ConfigEntryData item : s.entries()) {
            String k = item.key().replace("_", "").toLowerCase(Locale.ROOT);
            Object v = s.get(item.path());
            if (k.endsWith("voicepitch") && v instanceof Number n && n.floatValue() > 0f) activeBasePitch = n.floatValue();
            if (k.endsWith("voicevolume") && v instanceof Number n) activeVolume = Math.max(0.1f, Math.min(2.0f, n.floatValue()));
        }
    }

    private static boolean tryPlayDialoguesCustomOgg(String fileName) {
        try {
            Class<?> cls = Class.forName("com.dialogues.client.CustomVoiceSoundManager");
            var m = cls.getMethod("tryPlayCustomVoice", Minecraft.class, UUID.class, String.class, float.class, float.class);
            Minecraft mc = Minecraft.getInstance();
            UUID id = mc.player != null ? mc.player.getUUID() : new UUID(0L, 1L);
            return Boolean.TRUE.equals(m.invoke(null, mc, id, fileName, activeBasePitch, activeVolume));
        } catch (Throwable ignored) { return false; }
    }

    public static void notifyDialoguesSync() {
        try { Class.forName("com.dialogues.client.ClientDialogueHandler").getMethod("syncVoiceToServer").invoke(null); } catch (Throwable ignored) {}
    }

    private static ConfigEntryData findCustomEntry(ConfigSession s) {
        for (ConfigEntryData item : s.entries())
            if (item.key().replace("_", "").toLowerCase(Locale.ROOT).endsWith("customvoicefile")) return item;
        return null;
    }
}