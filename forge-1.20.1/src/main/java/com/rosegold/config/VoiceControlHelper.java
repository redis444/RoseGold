package com.rosegold.config;

import net.minecraft.client.Minecraft;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraftforge.fml.loading.FMLPaths;
import java.io.File;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.*;

public final class VoiceControlHelper {
    private static final Random RNG = new Random();
    private static int notesLeft = 0;
    private static long nextNoteAtMs = 0L;
    private static long cooldownUntilMs = 0L;
    private static SoundEvent activeSound = SoundEvents.NOTE_BLOCK_HARP.value();
    private static String activeOggFile = "";
    private static float activeBasePitch = 0.96f;
    private static float activeVolume = 0.85f;
    private static String draftCustomOgg = null;

    public static void resetDraft() { draftCustomOgg = null; pendingOggMod = null; notesLeft = 0; cooldownUntilMs = 0L; }
    public static boolean isPreviewBusy() { return notesLeft > 0 || System.currentTimeMillis() < cooldownUntilMs; }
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

    private static String readSavedOgg(String modId) {
        if (draftCustomOgg != null) return draftCustomOgg;
        try {
            Path p = FMLPaths.CONFIGDIR.get().resolve(modId).resolve("selected_voice.txt");
            if (Files.isRegularFile(p)) {
                draftCustomOgg = Files.readString(p, StandardCharsets.UTF_8).trim();
                return draftCustomOgg;
            }
        } catch (Throwable ignored) {}
        draftCustomOgg = "";
        return "";
    }

    public static String getDisplayLabel(ConfigSession s, ConfigEntryData e) {
        String modId = s.modConfig().getModId();
        String ogg = readSavedOgg(modId);
        if (!ogg.isEmpty()) return ogg;
        Object v = s.get(e.path());
        return v == null ? "AUTO" : String.valueOf(v);
    }

    public static void cycleVoice(ConfigSession s, ConfigEntryData e, int dir) {
        String modId = s.modConfig().getModId();
        Object cur = s.get(e.path());
        Object specDef = e.configValue().getDefault();
        Enum<?> en = (cur instanceof Enum<?> e1) ? e1 : (specDef instanceof Enum<?> e2 ? e2 : null);
        if (en == null) return;

        Object[] enums = en.getDeclaringClass().getEnumConstants();
        List<String> all = new ArrayList<>();
        for (Object o : enums) all.add(o.toString().toUpperCase(Locale.ROOT));
        for (String f : listOggFiles(modId)) all.add("OGG:" + f);

        String curOgg = readSavedOgg(modId);
        if (pendingOggMod == null) savedOgg = curOgg;
        String curKey = !curOgg.isEmpty() ? ("OGG:" + curOgg) : String.valueOf(cur).toUpperCase(Locale.ROOT);
        int idx = all.indexOf(curKey);
        if (idx < 0) idx = 0;

        String pick = all.get(Math.floorMod(idx + dir, all.size()));
        if (pick.startsWith("OGG:")) {
            draftCustomOgg = pick.substring(4);
        } else {
            draftCustomOgg = "";
            for (Object o : enums) {
                if (o.toString().equalsIgnoreCase(pick)) { s.set(e.path(), o); break; }
            }
        }
        pendingOggMod = modId;
    }

    private static String pendingOggMod, savedOgg;

    public static boolean isOggDirty() { return pendingOggMod != null && draftCustomOgg != null && !draftCustomOgg.equals(savedOgg); }

    public static void commitOgg() {
        if (isOggDirty()) applySelectedOggToMod(pendingOggMod, draftCustomOgg);
        pendingOggMod = null;
    }

    private static void applySelectedOggToMod(String modId, String fileName) {
        try {
            Path p = FMLPaths.CONFIGDIR.get().resolve(modId).resolve("selected_voice.txt");
            Files.createDirectories(p.getParent());
            Files.writeString(p, fileName == null ? "" : fileName, StandardCharsets.UTF_8);
        } catch (Throwable ignored) {}
        String fn = fileName == null ? "" : fileName;
        var b = com.rosegold.api.RoseGoldAPI.getVoiceBridge();
        if (b != null) { b.onSelectOgg(fn); return; }
        try {
            Class.forName("com.dialogues.client.CustomVoiceSoundManager")
                .getMethod("setSelectedCustomFile", String.class)
                .invoke(null, fn);
        } catch (Throwable ignored) {}
    }

    public static void playPreview(ConfigSession s, ConfigEntryData e) {
        long now = System.currentTimeMillis();
        if (notesLeft > 0 || now < cooldownUntilMs) return;
        cooldownUntilMs = now + 900L;

        String label = getDisplayLabel(s, e);
        activePitchFromConfig(s);
        activeOggFile = label.toLowerCase(Locale.ROOT).endsWith(".ogg") ? label : "";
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
            if (activeOggFile.isEmpty() || !tryPlayDialoguesCustomOgg(activeOggFile)) {
                mc.getSoundManager().play(SimpleSoundInstance.forUI(activeSound, pitch, activeVolume));
            }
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
        Minecraft mc = Minecraft.getInstance();
        UUID id = mc.player != null ? mc.player.getUUID() : new UUID(0L, 1L);
        var b = com.rosegold.api.RoseGoldAPI.getVoiceBridge();
        if (b != null) return b.playOgg(mc, id, fileName, activeBasePitch, activeVolume);
        try {
            Class<?> cls = Class.forName("com.dialogues.client.CustomVoiceSoundManager");
            var m = cls.getMethod("tryPlayCustomVoice", Minecraft.class, UUID.class, String.class, float.class, float.class);
            return Boolean.TRUE.equals(m.invoke(null, mc, id, fileName, activeBasePitch, activeVolume));
        } catch (Throwable ignored) { return false; }
    }

    public static void notifyDialoguesSync() {
        var b = com.rosegold.api.RoseGoldAPI.getVoiceBridge(); if (b != null) { b.syncToServer(); return; }
        try { Class.forName("com.dialogues.client.ClientDialogueHandler").getMethod("syncVoiceToServer").invoke(null); } catch (Throwable ignored) {}
    }
}