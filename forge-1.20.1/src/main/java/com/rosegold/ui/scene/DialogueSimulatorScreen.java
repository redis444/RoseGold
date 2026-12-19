package com.rosegold.ui.scene;

import net.minecraft.Util;
import net.minecraft.client.Minecraft;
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
    private static final String[] PERS = {"DEFAULT", "OPTIMIST", "CYNIC", "CAUTIOUS", "RECKLESS"};
    private static final String[] VOICES = {"AUTO", "HARP", "FLUTE", "GUITAR", "XYLOPHONE", "BANJO", "BASS"};
    private static final String[] SOLO_EVENTS = {"Found Diamond", "Low Health", "Creeper Nearby"};
    private static final String[] ALL_EVENTS = {"Found Diamond", "Low Health", "Creeper Nearby", "Ally Low Health (MP)", "Team Banter (MP)"};
    private final int[] pIdx = {0, 1, 2, 3};
    private final int[] vIdx = {0, 1, 2, 3};
    private int evIdx = 0;
    private int previewNotesLeft = 0;
    private long nextNoteMs = 0L;
    private int previewSlot = 0;

    public DialogueSimulatorScreen(Screen parent) {
        super(parent, Component.literal("Dialogue Simulator"));
    }

    private String[] activeEvents() { return participantCount > 1 ? ALL_EVENTS : SOLO_EVENTS; }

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

    @Override
    protected void onPlayVoicePreview(int slot) {
        this.previewSlot = slot;
        this.previewNotesLeft = 5;
        this.nextNoteMs = System.currentTimeMillis();
    }

    @Override
    protected void onOpenSoundsFolder() {
        File dir = FMLPaths.CONFIGDIR.get().resolve("dialogues").resolve("sounds").toFile();
        if (!dir.exists()) dir.mkdirs();
        Util.getPlatform().openFile(dir);
    }

    private SoundEvent soundForVoice(int voiceIndex) {
        return switch (voiceIndex) {
            case 2 -> SoundEvents.NOTE_BLOCK_FLUTE.value();
            case 3 -> SoundEvents.NOTE_BLOCK_GUITAR.value();
            case 4 -> SoundEvents.NOTE_BLOCK_XYLOPHONE.value();
            case 5 -> SoundEvents.NOTE_BLOCK_BANJO.value();
            case 6 -> SoundEvents.NOTE_BLOCK_BASS.value();
            default -> SoundEvents.NOTE_BLOCK_HARP.value();
        };
    }

    @Override
    public void render(net.minecraft.client.gui.GuiGraphics g, int mouseX, int mouseY, float partialTick) {
        if (previewNotesLeft > 0 && System.currentTimeMillis() >= nextNoteMs) {
            Minecraft mc = Minecraft.getInstance();
            if (mc.getSoundManager() != null) {
                float pitch = 0.85f + (5 - previewNotesLeft) * 0.08f + (previewSlot * 0.05f);
                mc.getSoundManager().play(SimpleSoundInstance.forUI(soundForVoice(vIdx[previewSlot]), pitch, 0.9f));
            }
            previewNotesLeft--;
            nextNoteMs = System.currentTimeMillis() + 110L;
        }
        super.render(g, mouseX, mouseY, partialTick);
    }

    private String lineFor(int slot, int eventIndex) {
        int p = pIdx[slot];
        if (eventIndex == 0) {
            return switch (p) {
                case 1 -> "Алмазы! Сегодня явно мой день!";
                case 2 -> "Ну алмазы. Надолго ли они мне...";
                case 3 -> "Сначала осмотрю потолок и лаву вокруг.";
                case 4 -> "Кирку наголо, копаю всё подряд!";
                default -> "Ого, алмазы прямо передо мной!";
            };
        } else if (eventIndex == 1) {
            return switch (p) {
                case 1 -> "Ничего, сейчас отхилюсь и пойду дальше!";
                case 2 -> "Вот и добегался... классика.";
                case 3 -> "Срочно отступаю и закрываюсь блоками!";
                case 4 -> "Ещё полсердца есть - можно драться!";
                default -> "Плохо дело, здоровье на нуле...";
            };
        } else if (eventIndex == 2) {
            return switch (p) {
                case 1 -> "Ой, зелёный гость! Бегу отсюда!";
                case 2 -> "Ну конечно, именно сейчас и здесь.";
                case 3 -> "Назад! Не подпускаю его ближе пяти блоков!";
                case 4 -> "Щас я его с крита снесу!";
                default -> "Что за шипение?! Крипер!";
            };
        } else if (eventIndex == 3) {
            return slot == 0 ? "Эй, ты там держишься?! Подлатайся!" : "Спасибо, прикрой на пару секунд!";
        } else {
            return slot == 0 ? "Куда дальше двинем?" : "Туда, где меньше криперов.";
        }
    }

    @Override
    protected List<DialogueLine> getDialogueLines() {
        int[] colors = {0xFFF5EFEF, 0xFFE5A49B, 0xFFF3C6B8, 0xFF8FD694};
        int curEv = evIdx % activeEvents().length;
        List<DialogueLine> list = new ArrayList<>();
        for (int i = 0; i < participantCount; i++) {
            list.add(new DialogueLine(i, lineFor(i, curEv), colors[i]));
        }
        return list;
    }
}