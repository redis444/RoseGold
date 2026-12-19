package com.rosegold.ui.scene;

import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import java.util.*;

public final class DialogueSimulatorScreen extends DialogueStageScreen {
    private static final String[] PERS = {"DEFAULT", "OPTIMIST", "CYNIC", "CAUTIOUS", "RECKLESS"};
    private static final String[] VOICES = {"AUTO", "HARP", "FLUTE", "GUITAR", "BASS"};
    private static final String[] EVENTS = {"Found Diamond", "Low Health", "Creeper Nearby"};
    private final int[] pIdx = {0, 1, 2, 3};
    private final int[] vIdx = {0, 1, 2, 3};
    private int evIdx = 0;

    public DialogueSimulatorScreen(Screen parent) {
        super(parent, Component.literal("Dialogue Simulator"));
    }

    @Override protected ResourceLocation getCharacterTexture(int slot) { return null; }
    @Override protected String getEventLabel() { return EVENTS[evIdx]; }
    @Override protected String getPersonalityLabel(int slot) { return PERS[pIdx[slot]]; }
    @Override protected String getVoiceLabel(int slot) { return VOICES[vIdx[slot]]; }
    @Override protected void onCycleEvent(int dir) { super.onCycleEvent(dir); evIdx = Math.floorMod(evIdx + dir, EVENTS.length); }
    @Override protected void onCyclePersonality(int slot, int dir) { pIdx[slot] = Math.floorMod(pIdx[slot] + dir, PERS.length); }
    @Override protected void onCycleVoice(int slot, int dir) { vIdx[slot] = Math.floorMod(vIdx[slot] + dir, VOICES.length); }

    @Override
    protected List<DialogueLine> getDialogueLines() {
        List<DialogueLine> list = new ArrayList<>();
        if (evIdx == 0) {
            list.add(new DialogueLine(0, "Ого, алмазы прямо перед нами!", 0xFFF5EFEF));
            if (participantCount >= 2) list.add(new DialogueLine(1, "Не копай прямо под себя...", 0xFFE5A49B));
            if (participantCount >= 3) list.add(new DialogueLine(2, "Я прикрою спину, добывай.", 0xFFF3C6B8));
            if (participantCount >= 4) list.add(new DialogueLine(3, "Делим поровну, чур я первый!", 0xFF8FD694));
        } else if (evIdx == 1) {
            list.add(new DialogueLine(0, "Плохо дело, здоровье на нуле...", 0xFFE06C75));
            if (participantCount >= 2) list.add(new DialogueLine(1, "Отходи назад, я прикрою!", 0xFFF3C6B8));
            if (participantCount >= 3) list.add(new DialogueLine(2, "У кого осталась еда?", 0xFFF5EFEF));
            if (participantCount >= 4) list.add(new DialogueLine(3, "Держись, сейчас вытащим!", 0xFF8FD694));
        } else {
            list.add(new DialogueLine(0, "Слышите шипение?! Крипер!", 0xFF98C379));
            if (participantCount >= 2) list.add(new DialogueLine(1, "Назад, сейчас рванёт!", 0xFFE5A49B));
            if (participantCount >= 3) list.add(new DialogueLine(2, "Щиты вверх!", 0xFFF3C6B8));
            if (participantCount >= 4) list.add(new DialogueLine(3, "Фух, еле успели отбежать.", 0xFFF5EFEF));
        }
        return list;
    }
}