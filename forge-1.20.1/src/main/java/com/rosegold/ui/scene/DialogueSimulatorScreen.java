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

    @Override protected ResourceLocation getCharacterTexture(int slot) { return null; }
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
            case 1 -> ru ? "Как тут спокойно! Обожаю тишину!" : "So peaceful out here! Love it when things are calm!";
            case 2 -> ru ? "Слишком тихо... сейчас что-то случится." : "Way too quiet... something is about to go wrong.";
            case 3 -> ru ? "Держись рядом, кто-то может прятаться." : "Stay close, it's too quiet - someone could be lurking.";
            case 4 -> ru ? "Скукота! Где весь экшен?!" : "Man, it's too quiet! Where's all the action?!";
            default -> ru ? "Что-то слишком тихо вокруг..." : "Kinda quiet out here... almost too quiet.";
        };
        if (step == 1) return switch (pers) {
            case 1 -> ru ? "Тихо - значит, монстров рядом нет!" : "Quiet just means no monsters around! Enjoy the peace!";
            case 2 -> ru ? "Ага, обычно так бывает перед засадой." : "Yeah, usually right before something jumps us.";
            case 3 -> ru ? "Не расслабляйся и смотри в оба." : "Stay alert and keep your guard up just in case.";
            case 4 -> ru ? "Хоть бы кто-нибудь выпрыгнул размяться!" : "I hope something jumps out so I can smash it!";
            default -> ru ? "Ага, смотри в оба на всякий случай." : "Yeah, keep your eyes open just in case.";
        };
        if (step == 2) return switch (pers) {
            case 1 -> ru ? "Держимся вместе, и всё будет отлично!" : "Stick together and nothing can go wrong!";
            case 2 -> ru ? "Ладно, держись рядом, чтобы не спасать тебя." : "Fine, stick close so I don't have to rescue you.";
            case 3 -> ru ? "Согласен. Держимся ближе и следим за спиной." : "Agreed. Stay close and watch every angle.";
            case 4 -> ru ? "Ха-ха, держись рядом, не пропусти замес!" : "Haha, stick close so you don't miss the fight!";
            default -> ru ? "Понял. Держимся рядом, чтобы не потеряться." : "Got it. Stick close so we don't get separated.";
        };
        return switch (pers) {
            case 1 -> ru ? "Мы прикрываем друг друга!" : "We've got each other's backs, nothing to worry about!";
            case 2 -> ru ? "Потом не говори, что я не предупреждал." : "Just don't say I didn't warn you.";
            case 3 -> ru ? "Отлично. Проверяй слепые зоны на ходу." : "Good. Watch the blind spots while we move.";
            case 4 -> ru ? "Ну же! Нам всё нипочём!" : "Bring it on! Nothing can touch us!";
            default -> ru ? "Мимо нас сегодня никто не проскочит." : "Nothing's sneaking up on us today.";
        };
    }

    private String eventLine(int slot, String evName, boolean ru) {
        int pers = pIdx[slot];
        if ("Casual Banter Near Ally".equals(evName)) return banterLine(slot, pers, ru);
        if ("Mined Diamond or Debris".equals(evName)) {
            if (slot == 0) return ru ? "Блестяшка! Вот за этим я сюда и пришёл." : "Shiny! That's what I came here for.";
            return switch (pers) {
                case 1 -> ru ? "Отличная находка! Делись удачей!" : "Awesome! Nice find! Share the luck!";
                case 2 -> ru ? "Ну да, конечно... Оставь мне парочку!" : "Yeah, sure... Ooh, save some for me!";
                case 3 -> ru ? "Осторожнее - проверь всё вокруг!" : "Stay alert - Nice find! Share the luck!";
                case 4 -> ru ? "Ха-ха! Джекпот!" : "Haha! Jackpot!";
                default -> ru ? "Отличная находка! Делись удачей!" : "Nice find! Share the luck!";
            };
        }
        if ("Critical Low Health".equals(evName)) {
            if (slot == 0) return switch (pers) {
                case 1 -> ru ? "Всего лишь царапина! Ещё держимся!" : "Tis but a scratch! Still standing!";
                case 2 -> ru ? "Ну конечно, прилетело именно в меня." : "Of course that hit me. Why wouldn't it.";
                case 3 -> ru ? "Осторожно! По мне попали!" : "Watch out! Taking hits here!";
                case 4 -> ru ? "Ха! И это всё, на что ты способен?!" : "Ha! Is that all you've got?!";
                default -> ru ? "Угх, я здесь не сдохну..." : "Ugh, I'm not dying here...";
            };
            return switch (pers) {
                case 1 -> ru ? "Отступи и подлечись, ты справишься!" : "Awesome! Fall back and heal up!";
                case 2 -> ru ? "Ну да, конечно... Отступи и подлечись!" : "Yeah, sure... Fall back and heal up!";
                case 3 -> ru ? "Осторожнее - я прикрою, лечись!" : "Stay alert - I'll cover you, heal!";
                case 4 -> ru ? "Ха-ха! Отступи и подлечись!" : "Haha! Fall back and heal up!";
                default -> ru ? "Отступи и подлечись! Я прикрою!" : "Fall back and heal up! I'll cover you, heal!";
            };
        }
        return switch (pers) {
            case 1 -> ru ? "Какой чудесный день для исследований!" : "What a peaceful day to explore!";
            case 2 -> ru ? "Снова брожу кругами..." : "Walking around in circles again...";
            case 3 -> ru ? "Надо поглядывать по сторонам и в тени." : "Better keep an eye on the shadows.";
            case 4 -> ru ? "Где весь движ? Скучно!" : "Where's the action? I'm getting bored!";
            default -> ru ? "Тихо тут в одиночестве..." : "Quiet out here on my own...";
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