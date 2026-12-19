package com.rosegold.ui.scene;

import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import java.util.*;

public final class DialogueSimulatorScreen extends DialogueStageScreen {
    private static final String[] PERS = {"DEFAULT", "OPTIMIST", "CYNIC", "CAUTIOUS", "RECKLESS"};
    private static final String[] VOICES = {"AUTO", "HARP", "FLUTE", "GUITAR", "BASS"};
    private static final String[] SOLO_EVENTS = {"Found Diamond", "Low Health", "Creeper Nearby"};
    private static final String[] ALL_EVENTS = {"Found Diamond", "Low Health", "Creeper Nearby", "Ally Low Health (MP)", "Team Banter (MP)"};
    private final int[] pIdx = {0, 1, 2, 3};
    private final int[] vIdx = {0, 1, 2, 3};
    private int evIdx = 0;

    public DialogueSimulatorScreen(Screen parent) {
        super(parent, Component.literal("Dialogue Simulator"));
    }

    private String[] activeEvents() {
        return participantCount > 1 ? ALL_EVENTS : SOLO_EVENTS;
    }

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

    private String lineFor(int slot, int eventIndex) {
        int p = pIdx[slot];
        if (eventIndex == 0) {
            return switch (p) {
                case 1 -> "Алмазы! Сегодня явно наш день!";
                case 2 -> "Ну алмазы. Надолго ли они нам...";
                case 3 -> "Сначала осмотрим потолок и лаву вокруг.";
                case 4 -> "Кирку наголо, копаем всё подряд!";
                default -> "Ого, алмазы прямо перед нами!";
            };
        } else if (eventIndex == 1) {
            return switch (p) {
                case 1 -> "Ничего, сейчас отхилимся и пойдём дальше!";
                case 2 -> "Вот и добегались... классика.";
                case 3 -> "Срочно отступаем и закрываемся блоками!";
                case 4 -> "Ещё полсердца есть - можно драться!";
                default -> "Плохо дело, здоровье на нуле...";
            };
        } else if (eventIndex == 2) {
            return switch (p) {
                case 1 -> "Ой, зелёный гость! Бежим отсюда!";
                case 2 -> "Ну конечно, именно сейчас и здесь.";
                case 3 -> "Назад! Не подпускаем его ближе пяти блоков!";
                case 4 -> "Щас я его с крита снесу!";
                default -> "Слышите шипение?! Крипер!";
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