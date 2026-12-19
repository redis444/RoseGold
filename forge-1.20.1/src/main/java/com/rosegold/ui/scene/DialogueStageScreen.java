package com.rosegold.ui.scene;

import com.rosegold.ui.anim.AnimationEngine;
import com.rosegold.ui.render.ParallaxCanvas;
import com.rosegold.ui.theme.RoseGoldTheme;
import com.rosegold.ui.widget.RoseButton;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import java.util.*;

public abstract class DialogueStageScreen extends Screen {
    public record DialogueLine(int participantIndex, String text, int color) {}

    protected final Screen parent;
    protected final AnimationEngine anim = new AnimationEngine();
    protected final ParallaxCanvas parallax = new ParallaxCanvas(anim);
    protected int participantCount = 1; // 1..4
    protected int activeRightSlot = 1;  // 1..3 (P2..P4)
    protected int speakingSlot = 0;     // 0 = P1, 1..3 = P2..P4
    protected int activeLineIndex = 0;

    protected DialogueStageScreen(Screen parent, Component title) { super(title); this.parent = parent; }

    protected ResourceLocation getBackdropTexture() { return null; }
    protected abstract ResourceLocation getCharacterTexture(int slotIndex);
    protected abstract List<DialogueLine> getDialogueLines();

    protected String getEventLabel() { return "Event"; }
    protected String getPersonalityLabel(int slotIndex) { return "DEFAULT"; }
    protected String getVoiceLabel(int slotIndex) { return "AUTO"; }

    protected void onCycleEvent(int dir) {}
    protected void onCyclePersonality(int slotIndex, int dir) {}
    protected void onCycleVoice(int slotIndex, int dir) {}
    protected void onPlayVoicePreview(int slotIndex) {}
    protected void onOpenSoundsFolder() {}
    protected void onOpenAdvancedConfig() {}

    protected void onDialogueLineClicked(int index, DialogueLine line) {
        this.activeLineIndex = index;
        this.speakingSlot = Math.max(0, Math.min(participantCount - 1, line.participantIndex()));
        if (this.speakingSlot > 0) this.activeRightSlot = this.speakingSlot;
        onPlayVoicePreview(this.speakingSlot);
    }

    @Override
    protected void init() {
        clearWidgets();
        int topY = 12, rightX = width - 14;
        addRenderableWidget(new RoseButton(anim, "back", rightX - 54, topY, 54, 18, Component.translatable("rosegold.config.back"), false, b -> onClose()));
        rightX -= 58;
        addRenderableWidget(new RoseButton(anim, "adv", rightX - 66, topY, 66, 18, Component.literal("All Config"), false, b -> onOpenAdvancedConfig()));
        rightX -= 70;

        if (participantCount > 1) {
            addRenderableWidget(new RoseButton(anim, "rem_p", rightX - 20, topY, 20, 18, Component.literal("-"), false, b -> {
                participantCount--;
                if (activeRightSlot >= participantCount) activeRightSlot = Math.max(1, participantCount - 1);
                if (speakingSlot >= participantCount) speakingSlot = 0;
                init();
            }));
            rightX -= 24;
        }
        if (participantCount < 4) {
            addRenderableWidget(new RoseButton(anim, "add_p", rightX - 68, topY, 68, 18,
                Component.literal("+ Add P" + (participantCount + 1)), true, b -> {
                    participantCount++;
                    activeRightSlot = participantCount - 1;
                    init();
                }));
        }

        int evW = Math.min(200, Math.max(115, width / 3)), evX = width / 2 - evW / 2;
        addRenderableWidget(new RoseButton(anim, "ev_prev", evX - 20, 36, 18, 18, Component.literal("<"), false, b -> onCycleEvent(-1)));
        addRenderableWidget(new RoseButton(anim, "ev_next", evX + evW + 2, 36, 18, 18, Component.literal(">"), false, b -> onCycleEvent(1)));
        buildDockControls();
    }
    private void buildDockControls() {
        int dockW = Math.min(168, Math.max(124, width / 4));
        int leftX = 16, yPers = height - 46, yVoice = height - 24, subW = dockW - 42;

        addRenderableWidget(new RoseButton(anim, "lp_prev", leftX, yPers, 18, 18, Component.literal("<"), false, b -> onCyclePersonality(0, -1)));
        addRenderableWidget(new RoseButton(anim, "lp_next", leftX + dockW - 18, yPers, 18, 18, Component.literal(">"), false, b -> onCyclePersonality(0, 1)));
        addRenderableWidget(new RoseButton(anim, "lv_prev", leftX, yVoice, 18, 18, Component.literal("<"), false, b -> onCycleVoice(0, -1)));
        addRenderableWidget(new RoseButton(anim, "lv_next", leftX + subW - 18, yVoice, 18, 18, Component.literal(">"), false, b -> onCycleVoice(0, 1)));
        addRenderableWidget(new RoseButton(anim, "lv_play", leftX + subW + 2, yVoice, 18, 18, Component.literal(">"), true, b -> onPlayVoicePreview(0)));
        addRenderableWidget(new RoseButton(anim, "lv_dir", leftX + subW + 22, yVoice, 20, 18, Component.literal("..."), false, b -> onOpenSoundsFolder()));

        if (participantCount > 1) {
            int rightX = width - dockW - 16;
            if (participantCount > 2) {
                int tabW = (dockW - (participantCount - 2) * 4) / (participantCount - 1);
                for (int s = 1; s < participantCount; s++) {
                    final int slot = s;
                    int tx = rightX + (s - 1) * (tabW + 4);
                    addRenderableWidget(new RoseButton(anim, "rslot_" + s, tx, 36, tabW, 16,
                        Component.literal("P" + (s + 1)), activeRightSlot == s, b -> { activeRightSlot = slot; speakingSlot = slot; init(); }));
                }
            }
            addRenderableWidget(new RoseButton(anim, "rp_prev", rightX, yPers, 18, 18, Component.literal("<"), false, b -> onCyclePersonality(activeRightSlot, -1)));
            addRenderableWidget(new RoseButton(anim, "rp_next", rightX + dockW - 18, yPers, 18, 18, Component.literal(">"), false, b -> onCyclePersonality(activeRightSlot, 1)));
            addRenderableWidget(new RoseButton(anim, "rv_prev", rightX, yVoice, 18, 18, Component.literal("<"), false, b -> onCycleVoice(activeRightSlot, -1)));
            addRenderableWidget(new RoseButton(anim, "rv_next", rightX + subW - 18, yVoice, 18, 18, Component.literal(">"), false, b -> onCycleVoice(activeRightSlot, 1)));
            addRenderableWidget(new RoseButton(anim, "rv_play", rightX + subW + 2, yVoice, 18, 18, Component.literal(">"), true, b -> onPlayVoicePreview(activeRightSlot)));
            addRenderableWidget(new RoseButton(anim, "rv_dir", rightX + subW + 22, yVoice, 20, 18, Component.literal("..."), false, b -> onOpenSoundsFolder()));
        }
    }

    @Override
    public boolean mouseClicked(double mx, double my, int btn) {
        if (btn == 0) {
            List<DialogueLine> lines = getDialogueLines();
            int startY = Math.max(64, height / 2 - (lines.size() * 25) / 2);
            int centerW = Math.min(240, Math.max(130, width / 3)), cx = width / 2 - centerW / 2;
            for (int i = 0; i < lines.size(); i++) {
                int y = startY + i * 25;
                if (mx >= cx && mx <= cx + centerW && my >= y && my <= y + 21) { onDialogueLineClicked(i, lines.get(i)); return true; }
            }
        }
        return super.mouseClicked(mx, my, btn);
    }

    @Override
    public void render(GuiGraphics g, int mouseX, int mouseY, float partialTick) {
        anim.beginFrame(); parallax.updateCursor(mouseX, mouseY, width, height);
        ResourceLocation bg = getBackdropTexture();
        if (bg != null) parallax.renderLayer(g, bg, -24, -16, width + 48, height + 32, 10f, 1.0f);
        else RoseGoldTheme.drawBackdrop(g, width, height, parallax.offsetX(10f), parallax.offsetY(10f));

        int dockW = Math.min(168, Math.max(124, width / 4));
        int charH = Math.min((int) (dockW * 1.25f), Math.max(88, height - 115));
        int charY = height - charH - 52;

        boolean leftSpeaking = (speakingSlot == 0);
        float leftAlpha = anim.smooth("p1_alpha", (!leftSpeaking && participantCount > 1) ? 0.52f : 1.0f, 9.0f);
        ResourceLocation leftTex = getCharacterTexture(0);
        if (leftTex != null) parallax.renderLayer(g, leftTex, 16, charY, dockW, charH, 22f, leftAlpha);
        else {
            RoseGoldTheme.drawCard(g, 16, charY, dockW, charH, leftSpeaking ? 0.8f : 0.1f, leftSpeaking);
            g.drawCenteredString(font, "P1 (" + getPersonalityLabel(0) + ")", 16 + dockW / 2, charY + charH / 2 - 4, RoseGoldTheme.TEXT_MUTED);
        }

        boolean hasRight = participantCount > 1;
        boolean rightSpeaking = hasRight && (speakingSlot == activeRightSlot);
        float rightAlpha = anim.smooth("p2_alpha", !hasRight ? 0.25f : (rightSpeaking ? 1.0f : 0.52f), 9.0f);
        ResourceLocation rightTex = getCharacterTexture(activeRightSlot);
        if (rightTex != null) parallax.renderLayer(g, rightTex, width - dockW - 16, charY, dockW, charH, 22f, rightAlpha);
        else {
            RoseGoldTheme.drawCard(g, width - dockW - 16, charY, dockW, charH, rightSpeaking ? 0.8f : 0.1f, rightSpeaking);
            String lbl = hasRight ? ("P" + (activeRightSlot + 1) + " (" + getPersonalityLabel(activeRightSlot) + ")") : "P2 (Ghost)";
            g.drawCenteredString(font, lbl, width - 16 - dockW / 2, charY + charH / 2 - 4, RoseGoldTheme.TEXT_MUTED);
        }

        int evW = Math.min(200, Math.max(115, width / 3)), evX = width / 2 - evW / 2;
        RoseGoldTheme.drawCard(g, evX, 36, evW, 18, 0f, true);
        g.drawCenteredString(font, font.plainSubstrByWidth(getEventLabel(), evW - 12), width / 2, 41, RoseGoldTheme.ACCENT_GOLD);

        renderDockLabels(g, 16, dockW, getPersonalityLabel(0), getVoiceLabel(0));
        if (hasRight) renderDockLabels(g, width - dockW - 16, dockW, getPersonalityLabel(activeRightSlot), getVoiceLabel(activeRightSlot));

        List<DialogueLine> lines = getDialogueLines();
        int startY = Math.max(64, height / 2 - (lines.size() * 25) / 2), centerW = Math.min(240, Math.max(130, width / 3)), cx = width / 2 - centerW / 2;
        for (int i = 0; i < lines.size(); i++) {
            DialogueLine line = lines.get(i); int y = startY + i * 25;
            boolean hov = mouseX >= cx && mouseX <= cx + centerW && mouseY >= y && mouseY <= y + 21;
            boolean act = (i == activeLineIndex);
            RoseGoldTheme.drawCard(g, cx, y, centerW, 21, anim.smooth("dl_" + i, (hov || act) ? 1f : 0f, 12f), act);
            g.drawCenteredString(font, font.plainSubstrByWidth(line.text(), centerW - 14), cx + centerW / 2, y + 6, line.color());
        }
        g.drawString(font, title, 16, 16, RoseGoldTheme.ACCENT_GOLD);
        super.render(g, mouseX, mouseY, partialTick);
    }

    private void renderDockLabels(GuiGraphics g, int x, int dockW, String pers, String voice) {
        int yPers = height - 46, yVoice = height - 24, subW = dockW - 42;
        RoseGoldTheme.drawCard(g, x + 20, yPers, dockW - 40, 18, 0f, false);
        g.drawCenteredString(font, font.plainSubstrByWidth(pers, dockW - 46), x + dockW / 2, yPers + 5, RoseGoldTheme.ACCENT_ROSE);
        RoseGoldTheme.drawCard(g, x + 20, yVoice, subW - 40, 18, 0f, false);
        g.drawCenteredString(font, font.plainSubstrByWidth(voice, subW - 44), x + 20 + (subW - 40) / 2, yVoice + 5, RoseGoldTheme.TEXT_PRIMARY);
    }

    @Override
    public void onClose() { if (minecraft != null) minecraft.setScreen(parent); }
}