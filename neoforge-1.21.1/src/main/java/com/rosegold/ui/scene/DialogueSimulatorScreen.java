package com.rosegold.ui.scene;

import com.rosegold.ui.theme.RoseGoldTheme;
import net.minecraft.Util;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.neoforged.fml.loading.FMLPaths;
import java.io.File;
import java.util.*;

public final class DialogueSimulatorScreen extends DialogueStageScreen {
    private static final Random RNG = new Random();
    private static final String[] PERS = {"DEFAULT", "OPTIMIST", "CYNIC", "CAUTIOUS", "RECKLESS"};
    private static final String[] VOICES = {"AUTO", "HARP", "FLUTE", "GUITAR", "XYLOPHONE", "BANJO", "BASS"};
    private static final String[] SOLO_EVENTS = {"Mined Diamond or Debris", "Critical Low Health", "Idle Thoughts (Solo)"};
    private static final String[] MP_EVENTS = {"Casual Banter Near Ally", "Mined Diamond or Debris", "Critical Low Health"};
    private static final String[] BANTER_ONLY = {"Casual Banter Near Ally"};
    private final int[] pIdx = {0, 1, 2, 3};
    private final int[] vIdx = {0, 1, 2, 3};
    private int evIdx = 0;
    private int sampleNotesLeft = 0;
    private long nextSampleMs = 0L;
    private int sampleSlot = 0;

    public DialogueSimulatorScreen(Screen parent) { super(parent, Component.literal("Dialogue Simulator")); }

    private String[] activeEvents() {
        if (participantCount == 1) return SOLO_EVENTS;
        if (participantCount == 2) return MP_EVENTS;
        return BANTER_ONLY;
    }

    @Override
    protected ResourceLocation getBackdropTexture() {
        ResourceLocation bg = ResourceLocation.fromNamespaceAndPath("dialogues", "textures/gui/stage_backdrop.png");
        return RoseGoldTheme.hasResourceCached(bg) ? bg : null;
    }

    @Override
    protected ResourceLocation getCharacterTexture(int slot) {
        String p = PERS[pIdx[slot]].toLowerCase(Locale.ROOT);
        ResourceLocation specific = ResourceLocation.fromNamespaceAndPath("dialogues", "textures/gui/poses/p" + (slot + 1) + "_" + p + ".png");
        if (RoseGoldTheme.hasResourceCached(specific)) return specific;
        ResourceLocation shared = ResourceLocation.fromNamespaceAndPath("dialogues", "textures/gui/poses/" + p + ".png");
        return RoseGoldTheme.hasResourceCached(shared) ? shared : null;
    }

    @Override protected String getEventLabel() { String[] ev = activeEvents(); return ev[evIdx % ev.length]; }
    @Override protected String getPersonalityLabel(int slot) { return PERS[pIdx[slot]]; }
    @Override protected String getVoiceLabel(int slot) { return VOICES[vIdx[slot]]; }

    @Override
    protected void onCycleEvent(int dir) {
        super.onCycleEvent(dir);
        String[] ev = activeEvents();
        evIdx = Math.floorMod(evIdx + dir, ev.length);
    }

    @Override protected void onCyclePersonality(int slot, int dir) { pIdx[slot] = Math.floorMod(pIdx[slot] + dir, PERS.length); }
    @Override protected void onCycleVoice(int slot, int dir) { vIdx[slot] = Math.floorMod(vIdx[slot] + dir, VOICES.length); }
    @Override protected void onPlayVoicePreview(int slot) { this.sampleSlot = slot; this.sampleNotesLeft = 4; this.nextSampleMs = System.currentTimeMillis(); }
    @Override protected void onPlayTypingSound(int slot) { playSingleVoiceNote(slot); }

    private void playSingleVoiceNote(int slot) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.getSoundManager() != null) {
            float pitch = (0.88f + ((slot * 2) % 5) * 0.06f) + RNG.nextFloat() * 0.12f;
            mc.getSoundManager().play(SimpleSoundInstance.forUI(soundForVoice(slot, vIdx[slot]), pitch, 0.8f));
        }
    }

    @Override
    protected void onOpenSoundsFolder() {
        File dir = FMLPaths.CONFIGDIR.get().resolve("dialogues").resolve("sounds").toFile();
        if (!dir.exists()) dir.mkdirs();
        Util.getPlatform().openFile(dir);
    }

    private SoundEvent soundForVoice(int slot, int voiceIndex) {
        int v = voiceIndex == 0 ? (1 + (slot % 6)) : voiceIndex;
        return switch (v) {
            case 2 -> SoundEvents.NOTE_BLOCK_FLUTE.value();
            case 3 -> SoundEvents.NOTE_BLOCK_GUITAR.value();
            case 4 -> SoundEvents.NOTE_BLOCK_XYLOPHONE.value();
            case 5 -> SoundEvents.NOTE_BLOCK_BANJO.value();
            case 6 -> SoundEvents.NOTE_BLOCK_BASS.value();
            default -> SoundEvents.NOTE_BLOCK_HARP.value();
        };
    }

    @Override
    public void render(GuiGraphics g, int mouseX, int mouseY, float partialTick) {
        if (sampleNotesLeft > 0 && System.currentTimeMillis() >= nextSampleMs) {
            playSingleVoiceNote(sampleSlot);
            sampleNotesLeft--;
            nextSampleMs = System.currentTimeMillis() + 100L;
        }
        super.render(g, mouseX, mouseY, partialTick);
    }

    @Override
    protected List<DialogueLine> getDialogueLines() {
        int[] colors = {0xFFF5EFEF, 0xFFE5A49B, 0xFFF3C6B8, 0xFF8FD694};
        List<DialogueLine> list = new ArrayList<>();
        for (int i = 0; i < participantCount; i++) {
            list.add(new DialogueLine(i, "Sample line " + (i + 1) + " (" + PERS[pIdx[i]] + ")", colors[i]));
        }
        return list;
    }
}