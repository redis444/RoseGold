package com.rosegold.ui.scene;

import net.minecraft.Util;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraftforge.fml.loading.FMLPaths;
import java.io.File;
import java.util.*;

public final class DialogueSimulatorScreen extends DialogueStageScreen {
    private static final Random RNG = new Random();
    private static final String[] PERS = {"DEFAULT", "OPTIMIST", "CYNIC", "CAUTIOUS", "RECKLESS"};
    private static final String[] VOICES = {"AUTO", "HARP", "FLUTE", "GUITAR", "XYLOPHONE", "BANJO", "BASS"};
    private static final String[] SOLO_EVENTS = {"Mined Diamond or Debris", "Critical Low Health", "Idle Thoughts (Solo)"};
    private static final String[] MP_EVENTS = {"Casual Banter Near Ally", "Mined Diamond or Debris", "Critical Low Health"};
    private final int[] pIdx = {0, 1, 2, 3};
    private final int[] vIdx = {0, 1, 2, 3};
    private int evIdx = 0;
    private int sampleNotesLeft = 0;
    private long nextSampleMs = 0L;
    private int sampleSlot = 0;

    public DialogueSimulatorScreen(Screen parent) {
        super(parent, Component.literal("Dialogue Simulator"));
    }

    private boolean isRu() {
        String code = Minecraft.getInstance().getLanguageManager().getSelected();
        return code != null && code.toLowerCase(Locale.ROOT).startsWith("ru");
    }

    private static final String[] BANTER_ONLY = {"Casual Banter Near Ally"};
    private String[] activeEvents() {
        if (participantCount == 1) return SOLO_EVENTS;
        if (participantCount == 2) return MP_EVENTS;
        return BANTER_ONLY;
    }

    @Override
    protected ResourceLocation getBackdropTexture() {
        ResourceLocation bg = new ResourceLocation("dialogues", "textures/gui/stage_backdrop.png");
        return com.rosegold.ui.theme.RoseGoldTheme.hasResourceCached(bg) ? bg : null;
    }

    @Override
    protected ResourceLocation getCharacterTexture(int slot) {
        String p = PERS[pIdx[slot]].toLowerCase(Locale.ROOT);
        ResourceLocation specific = new ResourceLocation("dialogues", "textures/gui/poses/p" + (slot + 1) + "_" + p + ".png");
        if (com.rosegold.ui.theme.RoseGoldTheme.hasResourceCached(specific)) return specific;
        ResourceLocation shared = new ResourceLocation("dialogues", "textures/gui/poses/" + p + ".png");
        return com.rosegold.ui.theme.RoseGoldTheme.hasResourceCached(shared) ? shared : null;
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
    private String banterLine(int step, int pers, boolean ru) {
        if (step == 0) return switch (pers) {
            case 1 -> ru ? "Р В РЎв„ўР В Р’В°Р В РЎвЂќ Р РЋРІР‚С™Р РЋРЎвЂњР РЋРІР‚С™ Р РЋР С“Р В РЎвЂ”Р В РЎвЂўР В РЎвЂќР В РЎвЂўР В РІвЂћвЂ“Р В Р вЂ¦Р В РЎвЂў! Р В РЎвЂєР В Р’В±Р В РЎвЂўР В Р’В¶Р В Р’В°Р РЋР вЂ№ Р РЋРІР‚С™Р В РЎвЂР РЋРІвЂљВ¬Р В РЎвЂР В Р вЂ¦Р РЋРЎвЂњ!" : "So peaceful out here! Love it when things are calm!";
            case 2 -> ru ? "Р В Р Р‹Р В Р’В»Р В РЎвЂР РЋРІвЂљВ¬Р В РЎвЂќР В РЎвЂўР В РЎВ Р РЋРІР‚С™Р В РЎвЂР РЋРІР‚В¦Р В РЎвЂў... Р РЋР С“Р В Р’ВµР В РІвЂћвЂ“Р РЋРІР‚РЋР В Р’В°Р РЋР С“ Р РЋРІР‚РЋР РЋРІР‚С™Р В РЎвЂў-Р РЋРІР‚С™Р В РЎвЂў Р РЋР С“Р В Р’В»Р РЋРЎвЂњР РЋРІР‚РЋР В РЎвЂР РЋРІР‚С™Р РЋР С“Р РЋР РЏ." : "Way too quiet... something is about to go wrong.";
            case 3 -> ru ? "Р В РІР‚СњР В Р’ВµР РЋР вЂљР В Р’В¶Р В РЎвЂР РЋР С“Р РЋР Р‰ Р РЋР вЂљР РЋР РЏР В РўвЂР В РЎвЂўР В РЎВ, Р В РЎвЂќР РЋРІР‚С™Р В РЎвЂў-Р РЋРІР‚С™Р В РЎвЂў Р В РЎВР В РЎвЂўР В Р’В¶Р В Р’ВµР РЋРІР‚С™ Р В РЎвЂ”Р РЋР вЂљР РЋР РЏР РЋРІР‚С™Р В Р’В°Р РЋРІР‚С™Р РЋР Р‰Р РЋР С“Р РЋР РЏ." : "Stay close, it's too quiet - someone could be lurking.";
            case 4 -> ru ? "Р В Р Р‹Р В РЎвЂќР РЋРЎвЂњР В РЎвЂќР В РЎвЂўР РЋРІР‚С™Р В Р’В°! Р В РІР‚СљР В РўвЂР В Р’Вµ Р В Р вЂ Р В Р’ВµР РЋР С“Р РЋР Р‰ Р РЋР РЉР В РЎвЂќР РЋРІвЂљВ¬Р В Р’ВµР В Р вЂ¦?!" : "Man, it's too quiet! Where's all the action?!";
            default -> ru ? "Р В Р’В§Р РЋРІР‚С™Р В РЎвЂў-Р РЋРІР‚С™Р В РЎвЂў Р РЋР С“Р В Р’В»Р В РЎвЂР РЋРІвЂљВ¬Р В РЎвЂќР В РЎвЂўР В РЎВ Р РЋРІР‚С™Р В РЎвЂР РЋРІР‚В¦Р В РЎвЂў Р В Р вЂ Р В РЎвЂўР В РЎвЂќР РЋР вЂљР РЋРЎвЂњР В РЎвЂ“..." : "Kinda quiet out here... almost too quiet.";
        };
        if (step == 1) return switch (pers) {
            case 1 -> ru ? "Р В РЎС›Р В РЎвЂР РЋРІР‚В¦Р В РЎвЂў - Р В Р’В·Р В Р вЂ¦Р В Р’В°Р РЋРІР‚РЋР В РЎвЂР РЋРІР‚С™, Р В РЎВР В РЎвЂўР В Р вЂ¦Р РЋР С“Р РЋРІР‚С™Р РЋР вЂљР В РЎвЂўР В Р вЂ  Р РЋР вЂљР РЋР РЏР В РўвЂР В РЎвЂўР В РЎВ Р В Р вЂ¦Р В Р’ВµР РЋРІР‚С™!" : "Quiet just means no monsters around! Enjoy the peace!";
            case 2 -> ru ? "Р В РЎвЂ™Р В РЎвЂ“Р В Р’В°, Р В РЎвЂўР В Р’В±Р РЋРІР‚в„–Р РЋРІР‚РЋР В Р вЂ¦Р В РЎвЂў Р РЋРІР‚С™Р В Р’В°Р В РЎвЂќ Р В Р’В±Р РЋРІР‚в„–Р В Р вЂ Р В Р’В°Р В Р’ВµР РЋРІР‚С™ Р В РЎвЂ”Р В Р’ВµР РЋР вЂљР В Р’ВµР В РўвЂ Р В Р’В·Р В Р’В°Р РЋР С“Р В Р’В°Р В РўвЂР В РЎвЂўР В РІвЂћвЂ“." : "Yeah, usually right before something jumps us.";
            case 3 -> ru ? "Р В РЎСљР В Р’Вµ Р РЋР вЂљР В Р’В°Р РЋР С“Р РЋР С“Р В Р’В»Р В Р’В°Р В Р’В±Р В Р’В»Р РЋР РЏР В РІвЂћвЂ“Р РЋР С“Р РЋР РЏ Р В РЎвЂ Р РЋР С“Р В РЎВР В РЎвЂўР РЋРІР‚С™Р РЋР вЂљР В РЎвЂ Р В Р вЂ  Р В РЎвЂўР В Р’В±Р В Р’В°." : "Stay alert and keep your guard up just in case.";
            case 4 -> ru ? "Р В РўС’Р В РЎвЂўР РЋРІР‚С™Р РЋР Р‰ Р В Р’В±Р РЋРІР‚в„– Р В РЎвЂќР РЋРІР‚С™Р В РЎвЂў-Р В Р вЂ¦Р В РЎвЂР В Р’В±Р РЋРЎвЂњР В РўвЂР РЋР Р‰ Р В Р вЂ Р РЋРІР‚в„–Р В РЎвЂ”Р РЋР вЂљР РЋРІР‚в„–Р В РЎвЂ“Р В Р вЂ¦Р РЋРЎвЂњР В Р’В» Р РЋР вЂљР В Р’В°Р В Р’В·Р В РЎВР РЋР РЏР РЋРІР‚С™Р РЋР Р‰Р РЋР С“Р РЋР РЏ!" : "I hope something jumps out so I can smash it!";
            default -> ru ? "Р В РЎвЂ™Р В РЎвЂ“Р В Р’В°, Р РЋР С“Р В РЎВР В РЎвЂўР РЋРІР‚С™Р РЋР вЂљР В РЎвЂ Р В Р вЂ  Р В РЎвЂўР В Р’В±Р В Р’В° Р В Р вЂ¦Р В Р’В° Р В Р вЂ Р РЋР С“Р РЋР РЏР В РЎвЂќР В РЎвЂР В РІвЂћвЂ“ Р РЋР С“Р В Р’В»Р РЋРЎвЂњР РЋРІР‚РЋР В Р’В°Р В РІвЂћвЂ“." : "Yeah, keep your eyes open just in case.";
        };
        if (step == 2) return switch (pers) {
            case 1 -> ru ? "Р В РІР‚СњР В Р’ВµР РЋР вЂљР В Р’В¶Р В РЎвЂР В РЎВР РЋР С“Р РЋР РЏ Р В Р вЂ Р В РЎВР В Р’ВµР РЋР С“Р РЋРІР‚С™Р В Р’Вµ, Р В РЎвЂ Р В Р вЂ Р РЋР С“Р РЋРІР‚В Р В Р’В±Р РЋРЎвЂњР В РўвЂР В Р’ВµР РЋРІР‚С™ Р В РЎвЂўР РЋРІР‚С™Р В Р’В»Р В РЎвЂР РЋРІР‚РЋР В Р вЂ¦Р В РЎвЂў!" : "Stick together and nothing can go wrong!";
            case 2 -> ru ? "Р В РІР‚С”Р В Р’В°Р В РўвЂР В Р вЂ¦Р В РЎвЂў, Р В РўвЂР В Р’ВµР РЋР вЂљР В Р’В¶Р В РЎвЂР РЋР С“Р РЋР Р‰ Р РЋР вЂљР РЋР РЏР В РўвЂР В РЎвЂўР В РЎВ, Р РЋРІР‚РЋР РЋРІР‚С™Р В РЎвЂўР В Р’В±Р РЋРІР‚в„– Р В Р вЂ¦Р В Р’Вµ Р РЋР С“Р В РЎвЂ”Р В Р’В°Р РЋР С“Р В Р’В°Р РЋРІР‚С™Р РЋР Р‰ Р РЋРІР‚С™Р В Р’ВµР В Р’В±Р РЋР РЏ." : "Fine, stick close so I don't have to rescue you.";
            case 3 -> ru ? "Р В Р Р‹Р В РЎвЂўР В РЎвЂ“Р В Р’В»Р В Р’В°Р РЋР С“Р В Р’ВµР В Р вЂ¦. Р В РІР‚СњР В Р’ВµР РЋР вЂљР В Р’В¶Р В РЎвЂР В РЎВР РЋР С“Р РЋР РЏ Р В Р’В±Р В Р’В»Р В РЎвЂР В Р’В¶Р В Р’Вµ Р В РЎвЂ Р РЋР С“Р В Р’В»Р В Р’ВµР В РўвЂР В РЎвЂР В РЎВ Р В Р’В·Р В Р’В° Р РЋР С“Р В РЎвЂ”Р В РЎвЂР В Р вЂ¦Р В РЎвЂўР В РІвЂћвЂ“." : "Agreed. Stay close and watch every angle.";
            case 4 -> ru ? "Р В РўС’Р В Р’В°-Р РЋРІР‚В¦Р В Р’В°, Р В РўвЂР В Р’ВµР РЋР вЂљР В Р’В¶Р В РЎвЂР РЋР С“Р РЋР Р‰ Р РЋР вЂљР РЋР РЏР В РўвЂР В РЎвЂўР В РЎВ, Р В Р вЂ¦Р В Р’Вµ Р В РЎвЂ”Р РЋР вЂљР В РЎвЂўР В РЎвЂ”Р РЋРЎвЂњР РЋР С“Р РЋРІР‚С™Р В РЎвЂ Р В Р’В·Р В Р’В°Р В РЎВР В Р’ВµР РЋР С“!" : "Haha, stick close so you don't miss the fight!";
            default -> ru ? "Р В РЎСџР В РЎвЂўР В Р вЂ¦Р РЋР РЏР В Р’В». Р В РІР‚СњР В Р’ВµР РЋР вЂљР В Р’В¶Р В РЎвЂР В РЎВР РЋР С“Р РЋР РЏ Р РЋР вЂљР РЋР РЏР В РўвЂР В РЎвЂўР В РЎВ, Р РЋРІР‚РЋР РЋРІР‚С™Р В РЎвЂўР В Р’В±Р РЋРІР‚в„– Р В Р вЂ¦Р В Р’Вµ Р В РЎвЂ”Р В РЎвЂўР РЋРІР‚С™Р В Р’ВµР РЋР вЂљР РЋР РЏР РЋРІР‚С™Р РЋР Р‰Р РЋР С“Р РЋР РЏ." : "Got it. Stick close so we don't get separated.";
        };
        return switch (pers) {
            case 1 -> ru ? "Р В РЎС™Р РЋРІР‚в„– Р В РЎвЂ”Р РЋР вЂљР В РЎвЂР В РЎвЂќР РЋР вЂљР РЋРІР‚в„–Р В Р вЂ Р В Р’В°Р В Р’ВµР В РЎВ Р В РўвЂР РЋР вЂљР РЋРЎвЂњР В РЎвЂ“ Р В РўвЂР РЋР вЂљР РЋРЎвЂњР В РЎвЂ“Р В Р’В°!" : "We've got each other's backs, nothing to worry about!";
            case 2 -> ru ? "Р В РЎСџР В РЎвЂўР РЋРІР‚С™Р В РЎвЂўР В РЎВ Р В Р вЂ¦Р В Р’Вµ Р В РЎвЂ“Р В РЎвЂўР В Р вЂ Р В РЎвЂўР РЋР вЂљР В РЎвЂ, Р РЋРІР‚РЋР РЋРІР‚С™Р В РЎвЂў Р РЋР РЏ Р В Р вЂ¦Р В Р’Вµ Р В РЎвЂ”Р РЋР вЂљР В Р’ВµР В РўвЂР РЋРЎвЂњР В РЎвЂ”Р РЋР вЂљР В Р’ВµР В Р’В¶Р В РўвЂР В Р’В°Р В Р’В»." : "Just don't say I didn't warn you.";
            case 3 -> ru ? "Р В РЎвЂєР РЋРІР‚С™Р В Р’В»Р В РЎвЂР РЋРІР‚РЋР В Р вЂ¦Р В РЎвЂў. Р В РЎСџР РЋР вЂљР В РЎвЂўР В Р вЂ Р В Р’ВµР РЋР вЂљР РЋР РЏР В РІвЂћвЂ“ Р РЋР С“Р В Р’В»Р В Р’ВµР В РЎвЂ”Р РЋРІР‚в„–Р В Р’Вµ Р В Р’В·Р В РЎвЂўР В Р вЂ¦Р РЋРІР‚в„– Р В Р вЂ¦Р В Р’В° Р РЋРІР‚В¦Р В РЎвЂўР В РўвЂР РЋРЎвЂњ." : "Good. Watch the blind spots while we move.";
            case 4 -> ru ? "Р В РЎСљР РЋРЎвЂњ Р В Р’В¶Р В Р’Вµ! Р В РЎСљР В Р’В°Р В РЎВ Р В Р вЂ Р РЋР С“Р РЋРІР‚В Р В Р вЂ¦Р В РЎвЂР В РЎвЂ”Р В РЎвЂўР РЋРІР‚РЋР РЋРІР‚ВР В РЎВ!" : "Bring it on! Nothing can touch us!";
            default -> ru ? "Р В РЎС™Р В РЎвЂР В РЎВР В РЎвЂў Р В Р вЂ¦Р В Р’В°Р РЋР С“ Р РЋР С“Р В Р’ВµР В РЎвЂ“Р В РЎвЂўР В РўвЂР В Р вЂ¦Р РЋР РЏ Р В Р вЂ¦Р В РЎвЂР В РЎвЂќР РЋРІР‚С™Р В РЎвЂў Р В Р вЂ¦Р В Р’Вµ Р В РЎвЂ”Р РЋР вЂљР В РЎвЂўР РЋР С“Р В РЎвЂќР В РЎвЂўР РЋРІР‚РЋР В РЎвЂР РЋРІР‚С™." : "Nothing's sneaking up on us today.";
        };
    }

    private String eventLine(int slot, String evName, boolean ru) {
        int pers = pIdx[slot];
        if ("Casual Banter Near Ally".equals(evName)) return banterLine(slot, pers, ru);
        if ("Mined Diamond or Debris".equals(evName)) {
            if (slot == 0) return ru ? "Р В РІР‚ВР В Р’В»Р В Р’ВµР РЋР С“Р РЋРІР‚С™Р РЋР РЏР РЋРІвЂљВ¬Р В РЎвЂќР В Р’В°! Р В РІР‚в„ўР В РЎвЂўР РЋРІР‚С™ Р В Р’В·Р В Р’В° Р РЋР РЉР РЋРІР‚С™Р В РЎвЂР В РЎВ Р РЋР РЏ Р РЋР С“Р РЋР вЂ№Р В РўвЂР В Р’В° Р В РЎвЂ Р В РЎвЂ”Р РЋР вЂљР В РЎвЂР РЋРІвЂљВ¬Р РЋРІР‚ВР В Р’В»." : "Shiny! That's what I came here for.";
            return switch (pers) {
                case 1 -> ru ? "Р В РЎвЂєР РЋРІР‚С™Р В Р’В»Р В РЎвЂР РЋРІР‚РЋР В Р вЂ¦Р В Р’В°Р РЋР РЏ Р В Р вЂ¦Р В Р’В°Р РЋРІР‚В¦Р В РЎвЂўР В РўвЂР В РЎвЂќР В Р’В°! Р В РІР‚СњР В Р’ВµР В Р’В»Р В РЎвЂР РЋР С“Р РЋР Р‰ Р РЋРЎвЂњР В РўвЂР В Р’В°Р РЋРІР‚РЋР В Р’ВµР В РІвЂћвЂ“!" : "Awesome! Nice find! Share the luck!";
                case 2 -> ru ? "Р В РЎСљР РЋРЎвЂњ Р В РўвЂР В Р’В°, Р В РЎвЂќР В РЎвЂўР В Р вЂ¦Р В Р’ВµР РЋРІР‚РЋР В Р вЂ¦Р В РЎвЂў... Р В РЎвЂєР РЋР С“Р РЋРІР‚С™Р В Р’В°Р В Р вЂ Р РЋР Р‰ Р В РЎВР В Р вЂ¦Р В Р’Вµ Р В РЎвЂ”Р В Р’В°Р РЋР вЂљР В РЎвЂўР РЋРІР‚РЋР В РЎвЂќР РЋРЎвЂњ!" : "Yeah, sure... Ooh, save some for me!";
                case 3 -> ru ? "Р В РЎвЂєР РЋР С“Р РЋРІР‚С™Р В РЎвЂўР РЋР вЂљР В РЎвЂўР В Р’В¶Р В Р вЂ¦Р В Р’ВµР В Р’Вµ - Р В РЎвЂ”Р РЋР вЂљР В РЎвЂўР В Р вЂ Р В Р’ВµР РЋР вЂљР РЋР Р‰ Р В Р вЂ Р РЋР С“Р РЋРІР‚В Р В Р вЂ Р В РЎвЂўР В РЎвЂќР РЋР вЂљР РЋРЎвЂњР В РЎвЂ“!" : "Stay alert - Nice find! Share the luck!";
                case 4 -> ru ? "Р В РўС’Р В Р’В°-Р РЋРІР‚В¦Р В Р’В°! Р В РІР‚СњР В Р’В¶Р В Р’ВµР В РЎвЂќР В РЎвЂ”Р В РЎвЂўР РЋРІР‚С™!" : "Haha! Jackpot!";
                default -> ru ? "Р В РЎвЂєР РЋРІР‚С™Р В Р’В»Р В РЎвЂР РЋРІР‚РЋР В Р вЂ¦Р В Р’В°Р РЋР РЏ Р В Р вЂ¦Р В Р’В°Р РЋРІР‚В¦Р В РЎвЂўР В РўвЂР В РЎвЂќР В Р’В°! Р В РІР‚СњР В Р’ВµР В Р’В»Р В РЎвЂР РЋР С“Р РЋР Р‰ Р РЋРЎвЂњР В РўвЂР В Р’В°Р РЋРІР‚РЋР В Р’ВµР В РІвЂћвЂ“!" : "Nice find! Share the luck!";
            };
        }
        if ("Critical Low Health".equals(evName)) {
            if (slot == 0) return switch (pers) {
                case 1 -> ru ? "Р В РІР‚в„ўР РЋР С“Р В Р’ВµР В РЎвЂ“Р В РЎвЂў Р В Р’В»Р В РЎвЂР РЋРІвЂљВ¬Р РЋР Р‰ Р РЋРІР‚В Р В Р’В°Р РЋР вЂљР В Р’В°Р В РЎвЂ”Р В РЎвЂР В Р вЂ¦Р В Р’В°! Р В РІР‚СћР РЋРІР‚В°Р РЋРІР‚В Р В РўвЂР В Р’ВµР РЋР вЂљР В Р’В¶Р В РЎвЂР В РЎВР РЋР С“Р РЋР РЏ!" : "Tis but a scratch! Still standing!";
                case 2 -> ru ? "Р В РЎСљР РЋРЎвЂњ Р В РЎвЂќР В РЎвЂўР В Р вЂ¦Р В Р’ВµР РЋРІР‚РЋР В Р вЂ¦Р В РЎвЂў, Р В РЎвЂ”Р РЋР вЂљР В РЎвЂР В Р’В»Р В Р’ВµР РЋРІР‚С™Р В Р’ВµР В Р’В»Р В РЎвЂў Р В РЎвЂР В РЎВР В Р’ВµР В Р вЂ¦Р В Р вЂ¦Р В РЎвЂў Р В Р вЂ  Р В РЎВР В Р’ВµР В Р вЂ¦Р РЋР РЏ." : "Of course that hit me. Why wouldn't it.";
                case 3 -> ru ? "Р В РЎвЂєР РЋР С“Р РЋРІР‚С™Р В РЎвЂўР РЋР вЂљР В РЎвЂўР В Р’В¶Р В Р вЂ¦Р В РЎвЂў! Р В РЎСџР В РЎвЂў Р В РЎВР В Р вЂ¦Р В Р’Вµ Р В РЎвЂ”Р В РЎвЂўР В РЎвЂ”Р В Р’В°Р В Р’В»Р В РЎвЂ!" : "Watch out! Taking hits here!";
                case 4 -> ru ? "Р В РўС’Р В Р’В°! Р В Р’В Р РЋР РЉР РЋРІР‚С™Р В РЎвЂў Р В Р вЂ Р РЋР С“Р РЋРІР‚В, Р В Р вЂ¦Р В Р’В° Р РЋРІР‚РЋР РЋРІР‚С™Р В РЎвЂў Р РЋРІР‚С™Р РЋРІР‚в„– Р РЋР С“Р В РЎвЂ”Р В РЎвЂўР РЋР С“Р В РЎвЂўР В Р’В±Р В Р’ВµР В Р вЂ¦?!" : "Ha! Is that all you've got?!";
                default -> ru ? "Р В Р в‚¬Р В РЎвЂ“Р РЋРІР‚В¦, Р РЋР РЏ Р В Р’В·Р В РўвЂР В Р’ВµР РЋР С“Р РЋР Р‰ Р В Р вЂ¦Р В Р’Вµ Р РЋР С“Р В РўвЂР В РЎвЂўР РЋРІР‚В¦Р В Р вЂ¦Р РЋРЎвЂњ..." : "Ugh, I'm not dying here...";
            };
            return switch (pers) {
                case 1 -> ru ? "Р В РЎвЂєР РЋРІР‚С™Р РЋР С“Р РЋРІР‚С™Р РЋРЎвЂњР В РЎвЂ”Р В РЎвЂ Р В РЎвЂ Р В РЎвЂ”Р В РЎвЂўР В РўвЂР В Р’В»Р В Р’ВµР РЋРІР‚РЋР В РЎвЂР РЋР С“Р РЋР Р‰, Р РЋРІР‚С™Р РЋРІР‚в„– Р РЋР С“Р В РЎвЂ”Р РЋР вЂљР В Р’В°Р В Р вЂ Р В РЎвЂР РЋРІвЂљВ¬Р РЋР Р‰Р РЋР С“Р РЋР РЏ!" : "Awesome! Fall back and heal up!";
                case 2 -> ru ? "Р В РЎСљР РЋРЎвЂњ Р В РўвЂР В Р’В°, Р В РЎвЂќР В РЎвЂўР В Р вЂ¦Р В Р’ВµР РЋРІР‚РЋР В Р вЂ¦Р В РЎвЂў... Р В РЎвЂєР РЋРІР‚С™Р РЋР С“Р РЋРІР‚С™Р РЋРЎвЂњР В РЎвЂ”Р В РЎвЂ Р В РЎвЂ Р В РЎвЂ”Р В РЎвЂўР В РўвЂР В Р’В»Р В Р’ВµР РЋРІР‚РЋР В РЎвЂР РЋР С“Р РЋР Р‰!" : "Yeah, sure... Fall back and heal up!";
                case 3 -> ru ? "Р В РЎвЂєР РЋР С“Р РЋРІР‚С™Р В РЎвЂўР РЋР вЂљР В РЎвЂўР В Р’В¶Р В Р вЂ¦Р В Р’ВµР В Р’Вµ - Р РЋР РЏ Р В РЎвЂ”Р РЋР вЂљР В РЎвЂР В РЎвЂќР РЋР вЂљР В РЎвЂўР РЋР вЂ№, Р В Р’В»Р В Р’ВµР РЋРІР‚РЋР В РЎвЂР РЋР С“Р РЋР Р‰!" : "Stay alert - I'll cover you, heal!";
                case 4 -> ru ? "Р В РўС’Р В Р’В°-Р РЋРІР‚В¦Р В Р’В°! Р В РЎвЂєР РЋРІР‚С™Р РЋР С“Р РЋРІР‚С™Р РЋРЎвЂњР В РЎвЂ”Р В РЎвЂ Р В РЎвЂ Р В РЎвЂ”Р В РЎвЂўР В РўвЂР В Р’В»Р В Р’ВµР РЋРІР‚РЋР В РЎвЂР РЋР С“Р РЋР Р‰!" : "Haha! Fall back and heal up!";
                default -> ru ? "Р В РЎвЂєР РЋРІР‚С™Р РЋР С“Р РЋРІР‚С™Р РЋРЎвЂњР В РЎвЂ”Р В РЎвЂ Р В РЎвЂ Р В РЎвЂ”Р В РЎвЂўР В РўвЂР В Р’В»Р В Р’ВµР РЋРІР‚РЋР В РЎвЂР РЋР С“Р РЋР Р‰! Р В Р вЂЎ Р В РЎвЂ”Р РЋР вЂљР В РЎвЂР В РЎвЂќР РЋР вЂљР В РЎвЂўР РЋР вЂ№!" : "Fall back and heal up! I'll cover you, heal!";
            };
        }
        return switch (pers) {
            case 1 -> ru ? "Р В РЎв„ўР В Р’В°Р В РЎвЂќР В РЎвЂўР В РІвЂћвЂ“ Р РЋРІР‚РЋР РЋРЎвЂњР В РўвЂР В Р’ВµР РЋР С“Р В Р вЂ¦Р РЋРІР‚в„–Р В РІвЂћвЂ“ Р В РўвЂР В Р’ВµР В Р вЂ¦Р РЋР Р‰ Р В РўвЂР В Р’В»Р РЋР РЏ Р В РЎвЂР РЋР С“Р РЋР С“Р В Р’В»Р В Р’ВµР В РўвЂР В РЎвЂўР В Р вЂ Р В Р’В°Р В Р вЂ¦Р В РЎвЂР В РІвЂћвЂ“!" : "What a peaceful day to explore!";
            case 2 -> ru ? "Р В Р Р‹Р В Р вЂ¦Р В РЎвЂўР В Р вЂ Р В Р’В° Р В Р’В±Р РЋР вЂљР В РЎвЂўР В Р’В¶Р РЋРЎвЂњ Р В РЎвЂќР РЋР вЂљР РЋРЎвЂњР В РЎвЂ“Р В Р’В°Р В РЎВР В РЎвЂ..." : "Walking around in circles again...";
            case 3 -> ru ? "Р В РЎСљР В Р’В°Р В РўвЂР В РЎвЂў Р В РЎвЂ”Р В РЎвЂўР В РЎвЂ“Р В Р’В»Р РЋР РЏР В РўвЂР РЋРІР‚в„–Р В Р вЂ Р В Р’В°Р РЋРІР‚С™Р РЋР Р‰ Р В РЎвЂ”Р В РЎвЂў Р РЋР С“Р РЋРІР‚С™Р В РЎвЂўР РЋР вЂљР В РЎвЂўР В Р вЂ¦Р В Р’В°Р В РЎВ Р В РЎвЂ Р В Р вЂ  Р РЋРІР‚С™Р В Р’ВµР В Р вЂ¦Р В РЎвЂ." : "Better keep an eye on the shadows.";
            case 4 -> ru ? "Р В РІР‚СљР В РўвЂР В Р’Вµ Р В Р вЂ Р В Р’ВµР РЋР С“Р РЋР Р‰ Р В РўвЂР В Р вЂ Р В РЎвЂР В Р’В¶? Р В Р Р‹Р В РЎвЂќР РЋРЎвЂњР РЋРІР‚РЋР В Р вЂ¦Р В РЎвЂў!" : "Where's the action? I'm getting bored!";
            default -> ru ? "Р В РЎС›Р В РЎвЂР РЋРІР‚В¦Р В РЎвЂў Р РЋРІР‚С™Р РЋРЎвЂњР РЋРІР‚С™ Р В Р вЂ  Р В РЎвЂўР В РўвЂР В РЎвЂР В Р вЂ¦Р В РЎвЂўР РЋРІР‚РЋР В Р’ВµР РЋР С“Р РЋРІР‚С™Р В Р вЂ Р В Р’Вµ..." : "Quiet out here on my own...";
        };
    }

    @Override
    protected List<DialogueLine> getDialogueLines() {
        int[] colors = {0xFFF5EFEF, 0xFFE5A49B, 0xFFF3C6B8, 0xFF8FD694};
        String evName = getEventLabel();
        boolean ru = isRu();
        List<DialogueLine> list = new ArrayList<>();
        for (int i = 0; i < participantCount; i++) {
            list.add(new DialogueLine(i, eventLine(i, evName, ru), colors[i]));
        }
        return list;
    }
}