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
        return Minecraft.getInstance().getResourceManager().getResource(bg).isPresent() ? bg : null;
    }

    @Override
    protected ResourceLocation getCharacterTexture(int slot) {
        String p = PERS[pIdx[slot]].toLowerCase(Locale.ROOT);
        ResourceLocation specific = new ResourceLocation("dialogues", "textures/gui/poses/p" + (slot + 1) + "_" + p + ".png");
        if (Minecraft.getInstance().getResourceManager().getResource(specific).isPresent()) return specific;
        ResourceLocation shared = new ResourceLocation("dialogues", "textures/gui/poses/" + p + ".png");
        return Minecraft.getInstance().getResourceManager().getResource(shared).isPresent() ? shared : null;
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
            case 1 -> ru ? "РљР°Рє С‚СѓС‚ СЃРїРѕРєРѕР№РЅРѕ! РћР±РѕР¶Р°СЋ С‚РёС€РёРЅСѓ!" : "So peaceful out here! Love it when things are calm!";
            case 2 -> ru ? "РЎР»РёС€РєРѕРј С‚РёС…Рѕ... СЃРµР№С‡Р°СЃ С‡С‚Рѕ-С‚Рѕ СЃР»СѓС‡РёС‚СЃСЏ." : "Way too quiet... something is about to go wrong.";
            case 3 -> ru ? "Р”РµСЂР¶РёСЃСЊ СЂСЏРґРѕРј, РєС‚Рѕ-С‚Рѕ РјРѕР¶РµС‚ РїСЂСЏС‚Р°С‚СЊСЃСЏ." : "Stay close, it's too quiet - someone could be lurking.";
            case 4 -> ru ? "РЎРєСѓРєРѕС‚Р°! Р“РґРµ РІРµСЃСЊ СЌРєС€РµРЅ?!" : "Man, it's too quiet! Where's all the action?!";
            default -> ru ? "Р§С‚Рѕ-С‚Рѕ СЃР»РёС€РєРѕРј С‚РёС…Рѕ РІРѕРєСЂСѓРі..." : "Kinda quiet out here... almost too quiet.";
        };
        if (step == 1) return switch (pers) {
            case 1 -> ru ? "РўРёС…Рѕ - Р·РЅР°С‡РёС‚, РјРѕРЅСЃС‚СЂРѕРІ СЂСЏРґРѕРј РЅРµС‚!" : "Quiet just means no monsters around! Enjoy the peace!";
            case 2 -> ru ? "РђРіР°, РѕР±С‹С‡РЅРѕ С‚Р°Рє Р±С‹РІР°РµС‚ РїРµСЂРµРґ Р·Р°СЃР°РґРѕР№." : "Yeah, usually right before something jumps us.";
            case 3 -> ru ? "РќРµ СЂР°СЃСЃР»Р°Р±Р»СЏР№СЃСЏ Рё СЃРјРѕС‚СЂРё РІ РѕР±Р°." : "Stay alert and keep your guard up just in case.";
            case 4 -> ru ? "РҐРѕС‚СЊ Р±С‹ РєС‚Рѕ-РЅРёР±СѓРґСЊ РІС‹РїСЂС‹РіРЅСѓР» СЂР°Р·РјСЏС‚СЊСЃСЏ!" : "I hope something jumps out so I can smash it!";
            default -> ru ? "РђРіР°, СЃРјРѕС‚СЂРё РІ РѕР±Р° РЅР° РІСЃСЏРєРёР№ СЃР»СѓС‡Р°Р№." : "Yeah, keep your eyes open just in case.";
        };
        if (step == 2) return switch (pers) {
            case 1 -> ru ? "Р”РµСЂР¶РёРјСЃСЏ РІРјРµСЃС‚Рµ, Рё РІСЃС‘ Р±СѓРґРµС‚ РѕС‚Р»РёС‡РЅРѕ!" : "Stick together and nothing can go wrong!";
            case 2 -> ru ? "Р›Р°РґРЅРѕ, РґРµСЂР¶РёСЃСЊ СЂСЏРґРѕРј, С‡С‚РѕР±С‹ РЅРµ СЃРїР°СЃР°С‚СЊ С‚РµР±СЏ." : "Fine, stick close so I don't have to rescue you.";
            case 3 -> ru ? "РЎРѕРіР»Р°СЃРµРЅ. Р”РµСЂР¶РёРјСЃСЏ Р±Р»РёР¶Рµ Рё СЃР»РµРґРёРј Р·Р° СЃРїРёРЅРѕР№." : "Agreed. Stay close and watch every angle.";
            case 4 -> ru ? "РҐР°-С…Р°, РґРµСЂР¶РёСЃСЊ СЂСЏРґРѕРј, РЅРµ РїСЂРѕРїСѓСЃС‚Рё Р·Р°РјРµСЃ!" : "Haha, stick close so you don't miss the fight!";
            default -> ru ? "РџРѕРЅСЏР». Р”РµСЂР¶РёРјСЃСЏ СЂСЏРґРѕРј, С‡С‚РѕР±С‹ РЅРµ РїРѕС‚РµСЂСЏС‚СЊСЃСЏ." : "Got it. Stick close so we don't get separated.";
        };
        return switch (pers) {
            case 1 -> ru ? "РњС‹ РїСЂРёРєСЂС‹РІР°РµРј РґСЂСѓРі РґСЂСѓРіР°!" : "We've got each other's backs, nothing to worry about!";
            case 2 -> ru ? "РџРѕС‚РѕРј РЅРµ РіРѕРІРѕСЂРё, С‡С‚Рѕ СЏ РЅРµ РїСЂРµРґСѓРїСЂРµР¶РґР°Р»." : "Just don't say I didn't warn you.";
            case 3 -> ru ? "РћС‚Р»РёС‡РЅРѕ. РџСЂРѕРІРµСЂСЏР№ СЃР»РµРїС‹Рµ Р·РѕРЅС‹ РЅР° С…РѕРґСѓ." : "Good. Watch the blind spots while we move.";
            case 4 -> ru ? "РќСѓ Р¶Рµ! РќР°Рј РІСЃС‘ РЅРёРїРѕС‡С‘Рј!" : "Bring it on! Nothing can touch us!";
            default -> ru ? "РњРёРјРѕ РЅР°СЃ СЃРµРіРѕРґРЅСЏ РЅРёРєС‚Рѕ РЅРµ РїСЂРѕСЃРєРѕС‡РёС‚." : "Nothing's sneaking up on us today.";
        };
    }

    private String eventLine(int slot, String evName, boolean ru) {
        int pers = pIdx[slot];
        if ("Casual Banter Near Ally".equals(evName)) return banterLine(slot, pers, ru);
        if ("Mined Diamond or Debris".equals(evName)) {
            if (slot == 0) return ru ? "Р‘Р»РµСЃС‚СЏС€РєР°! Р’РѕС‚ Р·Р° СЌС‚РёРј СЏ СЃСЋРґР° Рё РїСЂРёС€С‘Р»." : "Shiny! That's what I came here for.";
            return switch (pers) {
                case 1 -> ru ? "РћС‚Р»РёС‡РЅР°СЏ РЅР°С…РѕРґРєР°! Р”РµР»РёСЃСЊ СѓРґР°С‡РµР№!" : "Awesome! Nice find! Share the luck!";
                case 2 -> ru ? "РќСѓ РґР°, РєРѕРЅРµС‡РЅРѕ... РћСЃС‚Р°РІСЊ РјРЅРµ РїР°СЂРѕС‡РєСѓ!" : "Yeah, sure... Ooh, save some for me!";
                case 3 -> ru ? "РћСЃС‚РѕСЂРѕР¶РЅРµРµ - РїСЂРѕРІРµСЂСЊ РІСЃС‘ РІРѕРєСЂСѓРі!" : "Stay alert - Nice find! Share the luck!";
                case 4 -> ru ? "РҐР°-С…Р°! Р”Р¶РµРєРїРѕС‚!" : "Haha! Jackpot!";
                default -> ru ? "РћС‚Р»РёС‡РЅР°СЏ РЅР°С…РѕРґРєР°! Р”РµР»РёСЃСЊ СѓРґР°С‡РµР№!" : "Nice find! Share the luck!";
            };
        }
        if ("Critical Low Health".equals(evName)) {
            if (slot == 0) return switch (pers) {
                case 1 -> ru ? "Р’СЃРµРіРѕ Р»РёС€СЊ С†Р°СЂР°РїРёРЅР°! Р•С‰С‘ РґРµСЂР¶РёРјСЃСЏ!" : "Tis but a scratch! Still standing!";
                case 2 -> ru ? "РќСѓ РєРѕРЅРµС‡РЅРѕ, РїСЂРёР»РµС‚РµР»Рѕ РёРјРµРЅРЅРѕ РІ РјРµРЅСЏ." : "Of course that hit me. Why wouldn't it.";
                case 3 -> ru ? "РћСЃС‚РѕСЂРѕР¶РЅРѕ! РџРѕ РјРЅРµ РїРѕРїР°Р»Рё!" : "Watch out! Taking hits here!";
                case 4 -> ru ? "РҐР°! Р СЌС‚Рѕ РІСЃС‘, РЅР° С‡С‚Рѕ С‚С‹ СЃРїРѕСЃРѕР±РµРЅ?!" : "Ha! Is that all you've got?!";
                default -> ru ? "РЈРіС…, СЏ Р·РґРµСЃСЊ РЅРµ СЃРґРѕС…РЅСѓ..." : "Ugh, I'm not dying here...";
            };
            return switch (pers) {
                case 1 -> ru ? "РћС‚СЃС‚СѓРїРё Рё РїРѕРґР»РµС‡РёСЃСЊ, С‚С‹ СЃРїСЂР°РІРёС€СЊСЃСЏ!" : "Awesome! Fall back and heal up!";
                case 2 -> ru ? "РќСѓ РґР°, РєРѕРЅРµС‡РЅРѕ... РћС‚СЃС‚СѓРїРё Рё РїРѕРґР»РµС‡РёСЃСЊ!" : "Yeah, sure... Fall back and heal up!";
                case 3 -> ru ? "РћСЃС‚РѕСЂРѕР¶РЅРµРµ - СЏ РїСЂРёРєСЂРѕСЋ, Р»РµС‡РёСЃСЊ!" : "Stay alert - I'll cover you, heal!";
                case 4 -> ru ? "РҐР°-С…Р°! РћС‚СЃС‚СѓРїРё Рё РїРѕРґР»РµС‡РёСЃСЊ!" : "Haha! Fall back and heal up!";
                default -> ru ? "РћС‚СЃС‚СѓРїРё Рё РїРѕРґР»РµС‡РёСЃСЊ! РЇ РїСЂРёРєСЂРѕСЋ!" : "Fall back and heal up! I'll cover you, heal!";
            };
        }
        return switch (pers) {
            case 1 -> ru ? "РљР°РєРѕР№ С‡СѓРґРµСЃРЅС‹Р№ РґРµРЅСЊ РґР»СЏ РёСЃСЃР»РµРґРѕРІР°РЅРёР№!" : "What a peaceful day to explore!";
            case 2 -> ru ? "РЎРЅРѕРІР° Р±СЂРѕР¶Сѓ РєСЂСѓРіР°РјРё..." : "Walking around in circles again...";
            case 3 -> ru ? "РќР°РґРѕ РїРѕРіР»СЏРґС‹РІР°С‚СЊ РїРѕ СЃС‚РѕСЂРѕРЅР°Рј Рё РІ С‚РµРЅРё." : "Better keep an eye on the shadows.";
            case 4 -> ru ? "Р“РґРµ РІРµСЃСЊ РґРІРёР¶? РЎРєСѓС‡РЅРѕ!" : "Where's the action? I'm getting bored!";
            default -> ru ? "РўРёС…Рѕ С‚СѓС‚ РІ РѕРґРёРЅРѕС‡РµСЃС‚РІРµ..." : "Quiet out here on my own...";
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