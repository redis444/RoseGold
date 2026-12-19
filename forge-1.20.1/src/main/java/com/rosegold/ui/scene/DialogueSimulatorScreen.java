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
    private int topicIdx = 0;

    private int notesLeft = 0;
    private long nextNoteMs = 0L;
    private int speakingAudioSlot = 0;

    public DialogueSimulatorScreen(Screen parent) {
        super(parent, Component.literal("Dialogue Simulator"));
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
        topicIdx = (topicIdx + 1) % 3;
    }

    @Override protected void onCyclePersonality(int slot, int dir) { pIdx[slot] = Math.floorMod(pIdx[slot] + dir, PERS.length); }
    @Override protected void onCycleVoice(int slot, int dir) { vIdx[slot] = Math.floorMod(vIdx[slot] + dir, VOICES.length); }

    @Override
    protected void onPlayVoicePreview(int slot) {
        onPlayLineAudio(slot, "Hello there!");
    }

    @Override
    protected void onPlayLineAudio(int slot, String text) {
        this.speakingAudioSlot = slot;
        int nonSpace = 0;
        for (int i = 0; i < text.length(); i++) if (!Character.isWhitespace(text.charAt(i))) nonSpace++;
        this.notesLeft = Math.max(3, Math.min(18, nonSpace / 2));
        this.nextNoteMs = System.currentTimeMillis();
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
        if (notesLeft > 0 && System.currentTimeMillis() >= nextNoteMs) {
            Minecraft mc = Minecraft.getInstance();
            if (mc.getSoundManager() != null) {
                float basePitch = 0.88f + ((speakingAudioSlot * 2) % 5) * 0.06f;
                float pitch = basePitch + RNG.nextFloat() * 0.12f;
                mc.getSoundManager().play(SimpleSoundInstance.forUI(soundForVoice(speakingAudioSlot, vIdx[speakingAudioSlot]), pitch, 0.8f));
            }
            notesLeft--;
            nextNoteMs = System.currentTimeMillis() + 100L;
        }
        super.render(g, mouseX, mouseY, partialTick);
    }

    private String banterLine(int step, int pers) {
        if (step == 0) {
            return switch (pers) {
                case 1 -> "Как тут спокойно! Обожаю, когда всё так тихо!";
                case 2 -> "Слишком тихо... сейчас точно что-нибудь пойдёт не так.";
                case 3 -> "Держись рядом, слишком тихо - кто-то может прятаться.";
                case 4 -> "Эх, слишком тихо! Где весь экшен?!";
                default -> "Что-то прям слишком тихо вокруг... не нравится мне это.";
            };
        } else if (step == 1) {
            return switch (pers) {
                case 1 -> "Тихо - значит, монстров рядом нет! Наслаждайся!";
                case 2 -> "Ага, обычно так бывает прямо перед засадой.";
                case 3 -> "Не расслабляйся и смотри в оба на всякий случай.";
                case 4 -> "Скукота! Хоть бы кто-нибудь выпрыгнул размяться!";
                default -> "Ага, смотри в оба на всякий случай.";
            };
        } else if (step == 2) {
            return switch (pers) {
                case 1 -> "Понял! Держимся вместе, и всё будет отлично!";
                case 2 -> "Ладно, держись рядом, чтобы мне не пришлось спасать.";
                case 3 -> "Согласен. Держимся ближе и следим за спиной.";
                case 4 -> "Ха-ха, держись рядом, чтобы не пропустить замес!";
                default -> "Понял. Держимся рядом, чтобы не потеряться.";
            };
        } else {
            return switch (pers) {
                case 1 -> "Мы прикрываем друг друга, переживать не о чем!";
                case 2 -> "Потом не говори, что я не предупреждал.";
                case 3 -> "Отлично. Проверяй слепые зоны на ходу.";
                case 4 -> "Ну же! Нам всё нипочём!";
                default -> "Мимо нас сегодня никто не проскочит.";
            };
        }
    }

    private String eventLine(int slot, String evName) {
        int pers = pIdx[slot];
        if ("Casual Banter Near Ally".equals(evName)) return banterLine(slot, pers);
        if ("Mined Diamond or Debris".equals(evName)) {
            if (slot == 0) return "Блестяшка! Вот за этим я сюда и пришёл.";
            return switch (pers) {
                case 1 -> "Отлично! Отличная находка! Делись удачей!";
                case 2 -> "Ну да, конечно... Ого, оставь мне парочку!";
                case 3 -> "Осторожнее - Отличная находка! Делись удачей!";
                case 4 -> "Ха-ха! Джекпот!";
                default -> "Отличная находка! Делись удачей!";
            };
        }
        if ("Critical Low Health".equals(evName)) {
            if (slot == 0) return switch (pers) {
                case 1 -> "Всего лишь царапина! Ещё держимся!";
                case 2 -> "Ну конечно, прилетело именно в меня.";
                case 3 -> "Осторожно! По мне попали!";
                case 4 -> "Ха! И это всё, на что ты способен?!";
                default -> "Угх, я здесь не сдохну...";
            };
            return switch (pers) {
                case 1 -> "Отлично! Отступи и подлечись!";
                case 2 -> "Ну да, конечно... Отступи и подлечись!";
                case 3 -> "Осторожнее - Я прикрою, лечись!";
                case 4 -> "Ха-ха! Отступи и подлечись!";
                default -> "Отступи и подлечись! Я прикрою!";
            };
        }
        return switch (pers) {
            case 1 -> "Какой чудесный день для исследований!";
            case 2 -> "Снова брожу кругами...";
            case 3 -> "Надо поглядывать по сторонам и в тени.";
            case 4 -> "Где весь движ? Скучно!";
            default -> "Тихо тут в одиночестве...";
        };
    }

    @Override
    protected List<DialogueLine> getDialogueLines() {
        int[] colors = {0xFFF5EFEF, 0xFFE5A49B, 0xFFF3C6B8, 0xFF8FD694};
        String evName = getEventLabel();
        List<DialogueLine> list = new ArrayList<>();
        for (int i = 0; i < participantCount; i++) {
            list.add(new DialogueLine(i, eventLine(i, evName), colors[i]));
        }
        return list;
    }
}