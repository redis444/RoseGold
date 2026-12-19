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

    private String[] activeEvents() { return participantCount > 1 ? MP_EVENTS : SOLO_EVENTS; }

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
            case 1 -> ru ? "Р С™Р В°Р С” РЎвЂљРЎС“РЎвЂљ РЎРѓР С—Р С•Р С”Р С•Р в„–Р Р…Р С•! Р С›Р В±Р С•Р В¶Р В°РЎР‹ РЎвЂљР С‘РЎв‚¬Р С‘Р Р…РЎС“!" : "So peaceful out here! Love it when things are calm!";
            case 2 -> ru ? "Р РЋР В»Р С‘РЎв‚¬Р С”Р С•Р С РЎвЂљР С‘РЎвЂ¦Р С•... РЎРѓР ВµР в„–РЎвЂЎР В°РЎРѓ РЎвЂЎРЎвЂљР С•-РЎвЂљР С• РЎРѓР В»РЎС“РЎвЂЎР С‘РЎвЂљРЎРѓРЎРЏ." : "Way too quiet... something is about to go wrong.";
            case 3 -> ru ? "Р вЂќР ВµРЎР‚Р В¶Р С‘РЎРѓРЎРЉ РЎР‚РЎРЏР Т‘Р С•Р С, Р С”РЎвЂљР С•-РЎвЂљР С• Р СР С•Р В¶Р ВµРЎвЂљ Р С—РЎР‚РЎРЏРЎвЂљР В°РЎвЂљРЎРЉРЎРѓРЎРЏ." : "Stay close, it's too quiet - someone could be lurking.";
            case 4 -> ru ? "Р РЋР С”РЎС“Р С”Р С•РЎвЂљР В°! Р вЂњР Т‘Р Вµ Р Р†Р ВµРЎРѓРЎРЉ РЎРЊР С”РЎв‚¬Р ВµР Р…?!" : "Man, it's too quiet! Where's all the action?!";
            default -> ru ? "Р В§РЎвЂљР С•-РЎвЂљР С• РЎРѓР В»Р С‘РЎв‚¬Р С”Р С•Р С РЎвЂљР С‘РЎвЂ¦Р С• Р Р†Р С•Р С”РЎР‚РЎС“Р С–..." : "Kinda quiet out here... almost too quiet.";
        };
        if (step == 1) return switch (pers) {
            case 1 -> ru ? "Р СћР С‘РЎвЂ¦Р С• - Р В·Р Р…Р В°РЎвЂЎР С‘РЎвЂљ, Р СР С•Р Р…РЎРѓРЎвЂљРЎР‚Р С•Р Р† РЎР‚РЎРЏР Т‘Р С•Р С Р Р…Р ВµРЎвЂљ!" : "Quiet just means no monsters around! Enjoy the peace!";
            case 2 -> ru ? "Р С’Р С–Р В°, Р С•Р В±РЎвЂ№РЎвЂЎР Р…Р С• РЎвЂљР В°Р С” Р В±РЎвЂ№Р Р†Р В°Р ВµРЎвЂљ Р С—Р ВµРЎР‚Р ВµР Т‘ Р В·Р В°РЎРѓР В°Р Т‘Р С•Р в„–." : "Yeah, usually right before something jumps us.";
            case 3 -> ru ? "Р СњР Вµ РЎР‚Р В°РЎРѓРЎРѓР В»Р В°Р В±Р В»РЎРЏР в„–РЎРѓРЎРЏ Р С‘ РЎРѓР СР С•РЎвЂљРЎР‚Р С‘ Р Р† Р С•Р В±Р В°." : "Stay alert and keep your guard up just in case.";
            case 4 -> ru ? "Р ТђР С•РЎвЂљРЎРЉ Р В±РЎвЂ№ Р С”РЎвЂљР С•-Р Р…Р С‘Р В±РЎС“Р Т‘РЎРЉ Р Р†РЎвЂ№Р С—РЎР‚РЎвЂ№Р С–Р Р…РЎС“Р В» РЎР‚Р В°Р В·Р СРЎРЏРЎвЂљРЎРЉРЎРѓРЎРЏ!" : "I hope something jumps out so I can smash it!";
            default -> ru ? "Р С’Р С–Р В°, РЎРѓР СР С•РЎвЂљРЎР‚Р С‘ Р Р† Р С•Р В±Р В° Р Р…Р В° Р Р†РЎРѓРЎРЏР С”Р С‘Р в„– РЎРѓР В»РЎС“РЎвЂЎР В°Р в„–." : "Yeah, keep your eyes open just in case.";
        };
        if (step == 2) return switch (pers) {
            case 1 -> ru ? "Р вЂќР ВµРЎР‚Р В¶Р С‘Р СРЎРѓРЎРЏ Р Р†Р СР ВµРЎРѓРЎвЂљР Вµ, Р С‘ Р Р†РЎРѓРЎвЂ Р В±РЎС“Р Т‘Р ВµРЎвЂљ Р С•РЎвЂљР В»Р С‘РЎвЂЎР Р…Р С•!" : "Stick together and nothing can go wrong!";
            case 2 -> ru ? "Р вЂєР В°Р Т‘Р Р…Р С•, Р Т‘Р ВµРЎР‚Р В¶Р С‘РЎРѓРЎРЉ РЎР‚РЎРЏР Т‘Р С•Р С, РЎвЂЎРЎвЂљР С•Р В±РЎвЂ№ Р Р…Р Вµ РЎРѓР С—Р В°РЎРѓР В°РЎвЂљРЎРЉ РЎвЂљР ВµР В±РЎРЏ." : "Fine, stick close so I don't have to rescue you.";
            case 3 -> ru ? "Р РЋР С•Р С–Р В»Р В°РЎРѓР ВµР Р…. Р вЂќР ВµРЎР‚Р В¶Р С‘Р СРЎРѓРЎРЏ Р В±Р В»Р С‘Р В¶Р Вµ Р С‘ РЎРѓР В»Р ВµР Т‘Р С‘Р С Р В·Р В° РЎРѓР С—Р С‘Р Р…Р С•Р в„–." : "Agreed. Stay close and watch every angle.";
            case 4 -> ru ? "Р ТђР В°-РЎвЂ¦Р В°, Р Т‘Р ВµРЎР‚Р В¶Р С‘РЎРѓРЎРЉ РЎР‚РЎРЏР Т‘Р С•Р С, Р Р…Р Вµ Р С—РЎР‚Р С•Р С—РЎС“РЎРѓРЎвЂљР С‘ Р В·Р В°Р СР ВµРЎРѓ!" : "Haha, stick close so you don't miss the fight!";
            default -> ru ? "Р СџР С•Р Р…РЎРЏР В». Р вЂќР ВµРЎР‚Р В¶Р С‘Р СРЎРѓРЎРЏ РЎР‚РЎРЏР Т‘Р С•Р С, РЎвЂЎРЎвЂљР С•Р В±РЎвЂ№ Р Р…Р Вµ Р С—Р С•РЎвЂљР ВµРЎР‚РЎРЏРЎвЂљРЎРЉРЎРѓРЎРЏ." : "Got it. Stick close so we don't get separated.";
        };
        return switch (pers) {
            case 1 -> ru ? "Р СљРЎвЂ№ Р С—РЎР‚Р С‘Р С”РЎР‚РЎвЂ№Р Р†Р В°Р ВµР С Р Т‘РЎР‚РЎС“Р С– Р Т‘РЎР‚РЎС“Р С–Р В°!" : "We've got each other's backs, nothing to worry about!";
            case 2 -> ru ? "Р СџР С•РЎвЂљР С•Р С Р Р…Р Вµ Р С–Р С•Р Р†Р С•РЎР‚Р С‘, РЎвЂЎРЎвЂљР С• РЎРЏ Р Р…Р Вµ Р С—РЎР‚Р ВµР Т‘РЎС“Р С—РЎР‚Р ВµР В¶Р Т‘Р В°Р В»." : "Just don't say I didn't warn you.";
            case 3 -> ru ? "Р С›РЎвЂљР В»Р С‘РЎвЂЎР Р…Р С•. Р СџРЎР‚Р С•Р Р†Р ВµРЎР‚РЎРЏР в„– РЎРѓР В»Р ВµР С—РЎвЂ№Р Вµ Р В·Р С•Р Р…РЎвЂ№ Р Р…Р В° РЎвЂ¦Р С•Р Т‘РЎС“." : "Good. Watch the blind spots while we move.";
            case 4 -> ru ? "Р СњРЎС“ Р В¶Р Вµ! Р СњР В°Р С Р Р†РЎРѓРЎвЂ Р Р…Р С‘Р С—Р С•РЎвЂЎРЎвЂР С!" : "Bring it on! Nothing can touch us!";
            default -> ru ? "Р СљР С‘Р СР С• Р Р…Р В°РЎРѓ РЎРѓР ВµР С–Р С•Р Т‘Р Р…РЎРЏ Р Р…Р С‘Р С”РЎвЂљР С• Р Р…Р Вµ Р С—РЎР‚Р С•РЎРѓР С”Р С•РЎвЂЎР С‘РЎвЂљ." : "Nothing's sneaking up on us today.";
        };
    }

    private String eventLine(int slot, String evName, boolean ru) {
        int pers = pIdx[slot];
        if ("Casual Banter Near Ally".equals(evName)) return banterLine(slot, pers, ru);
        if ("Mined Diamond or Debris".equals(evName)) {
            if (slot == 0) return ru ? "Р вЂР В»Р ВµРЎРѓРЎвЂљРЎРЏРЎв‚¬Р С”Р В°! Р вЂ™Р С•РЎвЂљ Р В·Р В° РЎРЊРЎвЂљР С‘Р С РЎРЏ РЎРѓРЎР‹Р Т‘Р В° Р С‘ Р С—РЎР‚Р С‘РЎв‚¬РЎвЂР В»." : "Shiny! That's what I came here for.";
            return switch (pers) {
                case 1 -> ru ? "Р С›РЎвЂљР В»Р С‘РЎвЂЎР Р…Р В°РЎРЏ Р Р…Р В°РЎвЂ¦Р С•Р Т‘Р С”Р В°! Р вЂќР ВµР В»Р С‘РЎРѓРЎРЉ РЎС“Р Т‘Р В°РЎвЂЎР ВµР в„–!" : "Awesome! Nice find! Share the luck!";
                case 2 -> ru ? "Р СњРЎС“ Р Т‘Р В°, Р С”Р С•Р Р…Р ВµРЎвЂЎР Р…Р С•... Р С›РЎРѓРЎвЂљР В°Р Р†РЎРЉ Р СР Р…Р Вµ Р С—Р В°РЎР‚Р С•РЎвЂЎР С”РЎС“!" : "Yeah, sure... Ooh, save some for me!";
                case 3 -> ru ? "Р С›РЎРѓРЎвЂљР С•РЎР‚Р С•Р В¶Р Р…Р ВµР Вµ - Р С—РЎР‚Р С•Р Р†Р ВµРЎР‚РЎРЉ Р Р†РЎРѓРЎвЂ Р Р†Р С•Р С”РЎР‚РЎС“Р С–!" : "Stay alert - Nice find! Share the luck!";
                case 4 -> ru ? "Р ТђР В°-РЎвЂ¦Р В°! Р вЂќР В¶Р ВµР С”Р С—Р С•РЎвЂљ!" : "Haha! Jackpot!";
                default -> ru ? "Р С›РЎвЂљР В»Р С‘РЎвЂЎР Р…Р В°РЎРЏ Р Р…Р В°РЎвЂ¦Р С•Р Т‘Р С”Р В°! Р вЂќР ВµР В»Р С‘РЎРѓРЎРЉ РЎС“Р Т‘Р В°РЎвЂЎР ВµР в„–!" : "Nice find! Share the luck!";
            };
        }
        if ("Critical Low Health".equals(evName)) {
            if (slot == 0) return switch (pers) {
                case 1 -> ru ? "Р вЂ™РЎРѓР ВµР С–Р С• Р В»Р С‘РЎв‚¬РЎРЉ РЎвЂ Р В°РЎР‚Р В°Р С—Р С‘Р Р…Р В°! Р вЂўРЎвЂ°РЎвЂ Р Т‘Р ВµРЎР‚Р В¶Р С‘Р СРЎРѓРЎРЏ!" : "Tis but a scratch! Still standing!";
                case 2 -> ru ? "Р СњРЎС“ Р С”Р С•Р Р…Р ВµРЎвЂЎР Р…Р С•, Р С—РЎР‚Р С‘Р В»Р ВµРЎвЂљР ВµР В»Р С• Р С‘Р СР ВµР Р…Р Р…Р С• Р Р† Р СР ВµР Р…РЎРЏ." : "Of course that hit me. Why wouldn't it.";
                case 3 -> ru ? "Р С›РЎРѓРЎвЂљР С•РЎР‚Р С•Р В¶Р Р…Р С•! Р СџР С• Р СР Р…Р Вµ Р С—Р С•Р С—Р В°Р В»Р С‘!" : "Watch out! Taking hits here!";
                case 4 -> ru ? "Р ТђР В°! Р В РЎРЊРЎвЂљР С• Р Р†РЎРѓРЎвЂ, Р Р…Р В° РЎвЂЎРЎвЂљР С• РЎвЂљРЎвЂ№ РЎРѓР С—Р С•РЎРѓР С•Р В±Р ВµР Р…?!" : "Ha! Is that all you've got?!";
                default -> ru ? "Р Р€Р С–РЎвЂ¦, РЎРЏ Р В·Р Т‘Р ВµРЎРѓРЎРЉ Р Р…Р Вµ РЎРѓР Т‘Р С•РЎвЂ¦Р Р…РЎС“..." : "Ugh, I'm not dying here...";
            };
            return switch (pers) {
                case 1 -> ru ? "Р С›РЎвЂљРЎРѓРЎвЂљРЎС“Р С—Р С‘ Р С‘ Р С—Р С•Р Т‘Р В»Р ВµРЎвЂЎР С‘РЎРѓРЎРЉ, РЎвЂљРЎвЂ№ РЎРѓР С—РЎР‚Р В°Р Р†Р С‘РЎв‚¬РЎРЉРЎРѓРЎРЏ!" : "Awesome! Fall back and heal up!";
                case 2 -> ru ? "Р СњРЎС“ Р Т‘Р В°, Р С”Р С•Р Р…Р ВµРЎвЂЎР Р…Р С•... Р С›РЎвЂљРЎРѓРЎвЂљРЎС“Р С—Р С‘ Р С‘ Р С—Р С•Р Т‘Р В»Р ВµРЎвЂЎР С‘РЎРѓРЎРЉ!" : "Yeah, sure... Fall back and heal up!";
                case 3 -> ru ? "Р С›РЎРѓРЎвЂљР С•РЎР‚Р С•Р В¶Р Р…Р ВµР Вµ - РЎРЏ Р С—РЎР‚Р С‘Р С”РЎР‚Р С•РЎР‹, Р В»Р ВµРЎвЂЎР С‘РЎРѓРЎРЉ!" : "Stay alert - I'll cover you, heal!";
                case 4 -> ru ? "Р ТђР В°-РЎвЂ¦Р В°! Р С›РЎвЂљРЎРѓРЎвЂљРЎС“Р С—Р С‘ Р С‘ Р С—Р С•Р Т‘Р В»Р ВµРЎвЂЎР С‘РЎРѓРЎРЉ!" : "Haha! Fall back and heal up!";
                default -> ru ? "Р С›РЎвЂљРЎРѓРЎвЂљРЎС“Р С—Р С‘ Р С‘ Р С—Р С•Р Т‘Р В»Р ВµРЎвЂЎР С‘РЎРѓРЎРЉ! Р Р‡ Р С—РЎР‚Р С‘Р С”РЎР‚Р С•РЎР‹!" : "Fall back and heal up! I'll cover you, heal!";
            };
        }
        return switch (pers) {
            case 1 -> ru ? "Р С™Р В°Р С”Р С•Р в„– РЎвЂЎРЎС“Р Т‘Р ВµРЎРѓР Р…РЎвЂ№Р в„– Р Т‘Р ВµР Р…РЎРЉ Р Т‘Р В»РЎРЏ Р С‘РЎРѓРЎРѓР В»Р ВµР Т‘Р С•Р Р†Р В°Р Р…Р С‘Р в„–!" : "What a peaceful day to explore!";
            case 2 -> ru ? "Р РЋР Р…Р С•Р Р†Р В° Р В±РЎР‚Р С•Р В¶РЎС“ Р С”РЎР‚РЎС“Р С–Р В°Р СР С‘..." : "Walking around in circles again...";
            case 3 -> ru ? "Р СњР В°Р Т‘Р С• Р С—Р С•Р С–Р В»РЎРЏР Т‘РЎвЂ№Р Р†Р В°РЎвЂљРЎРЉ Р С—Р С• РЎРѓРЎвЂљР С•РЎР‚Р С•Р Р…Р В°Р С Р С‘ Р Р† РЎвЂљР ВµР Р…Р С‘." : "Better keep an eye on the shadows.";
            case 4 -> ru ? "Р вЂњР Т‘Р Вµ Р Р†Р ВµРЎРѓРЎРЉ Р Т‘Р Р†Р С‘Р В¶? Р РЋР С”РЎС“РЎвЂЎР Р…Р С•!" : "Where's the action? I'm getting bored!";
            default -> ru ? "Р СћР С‘РЎвЂ¦Р С• РЎвЂљРЎС“РЎвЂљ Р Р† Р С•Р Т‘Р С‘Р Р…Р С•РЎвЂЎР ВµРЎРѓРЎвЂљР Р†Р Вµ..." : "Quiet out here on my own...";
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