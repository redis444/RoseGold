package com.rosegold.ui.scene;

import com.rosegold.ui.anim.AnimationEngine;
import com.rosegold.ui.theme.RoseGoldTheme;
import com.rosegold.ui.widget.RoseButton;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import java.util.*;

public abstract class DialogueStageScreen extends Screen {
    public record DialogueLine(int speakerSlot, String text, int color) {}

    protected final Screen parent;
    protected final AnimationEngine anim = new AnimationEngine();
    protected int participantCount = 2;
    protected int selectedSlot = 0;
    protected int activeLineIndex = -1;
    protected int typingMsPerChar = 50;
    protected int soundEveryNChars = 2;

    protected double charProgress = 0.0;
    protected long lastStepMs = 0L;
    protected long finishedLineAtMs = 0L;
    protected boolean autoPlaying = false;
    private int lastSpokenCharCount = 0;

    private RoseButton editLineBtn;
    private RoseButton resetLineBtn;
    private RoseButton newTopicBtn;
    private RoseButton delTopicBtn;
    private RoseButton voicePlayBtn;
    private long voicePreviewCooldownUntil = 0L;

    private final List<int[]> lineHitboxes = new ArrayList<>();
    private final List<int[]> prevArrowHitboxes = new ArrayList<>();
    private final List<int[]> nextArrowHitboxes = new ArrayList<>();

    protected DialogueStageScreen(Screen parent, Component title) {
        super(title);
        this.parent = parent;
    }

    protected abstract ResourceLocation getBackdropTexture();
    protected abstract ResourceLocation getCharacterTexture(int slot);
    protected abstract String getEventLabel();
    protected abstract String getVoiceLabel(int slot);
    protected abstract List<DialogueLine> getDialogueLines();

    protected void onCycleEvent(int dir) { stopPlayback(); activeLineIndex = -1; }
    protected void onCycleVoice(int slot, int dir) {}
    protected void onPlayVoicePreview(int slot) {}
    protected void onPlayTypingSound(int slot) {}
    protected void onOpenSoundsFolder() {}
    protected boolean canCycleDialogueLine(int lineIndex) { return false; }
    protected void onCycleDialogueLine(int lineIndex, int dir) {}
    protected void onEditDialogueLine(int lineIndex, String newText) {}
    protected void onResetDialogueLine(int lineIndex) {}
    protected boolean canCreateTopic() { return false; }
    protected boolean canDeleteTopic() { return false; }
    protected String getTopicButtonLabel() { return "New Banter"; }
    protected void onCreateTopic() {}
    protected void onDeleteTopic() {}

    protected void toggleAutoPlay() {
        if (autoPlaying) { stopPlayback(); return; }
        List<DialogueLine> lines = getDialogueLines();
        if (lines.isEmpty()) return;
        autoPlaying = true;
        startLine(0);
    }

    protected void startLine(int index) {
        List<DialogueLine> lines = getDialogueLines();
        if (index < 0 || index >= lines.size()) { stopPlayback(); return; }
        activeLineIndex = index;
        selectedSlot = Math.max(0, Math.min(participantCount - 1, lines.get(index).speakerSlot()));
        charProgress = 0.0;
        lastSpokenCharCount = 0;
        lastStepMs = System.currentTimeMillis();
        finishedLineAtMs = 0L;
    }

    protected void stopPlayback() {
        autoPlaying = false;
        lastStepMs = 0L;
        finishedLineAtMs = 0L;
        charProgress = 0.0;
        lastSpokenCharCount = 0;
    }

    @Override
    protected void init() {
        anim.clear();
        int topY = 12;
        addRenderableWidget(new RoseButton(anim, "back", width - 78, topY, 64, 18, Component.translatable("rosegold.config.back"), false, b -> onClose()));
        addRenderableWidget(new RoseButton(anim, "count", width - 104, topY, 22, 18,
            Component.literal(participantCount == 1 ? "-" : String.valueOf(participantCount)), false, b -> {
                participantCount = (participantCount % 4) + 1;
                if (selectedSlot >= participantCount) selectedSlot = participantCount - 1;
                stopPlayback(); activeLineIndex = -1;
                b.setMessage(Component.literal(participantCount == 1 ? "-" : String.valueOf(participantCount)));
                rebuildWidgets();
            }));

        int evW = Math.min(240, Math.max(130, (int) (width * 0.36f))), evX = width / 2 - evW / 2;
        addRenderableWidget(new RoseButton(anim, "ev_prev", evX - 22, 34, 18, 18, Component.literal("<"), false, b -> onCycleEvent(-1)));
        addRenderableWidget(new RoseButton(anim, "ev_next", evX + evW + 4, 34, 18, 18, Component.literal(">"), false, b -> onCycleEvent(1)));
        addRenderableWidget(new RoseButton(anim, "play_all", width / 2 - 44, 56, 88, 16, Component.literal(autoPlaying ? "Stop" : "Play"), true, b -> toggleAutoPlay()));

        int rowX = canCreateTopic() ? (width / 2 - 138) : (width / 2 - 74);
        editLineBtn = new RoseButton(anim, "edit_line", rowX, 180, 84, 16, Component.literal("Edit Line"), true, b -> openLineEditor());
        resetLineBtn = new RoseButton(anim, "reset_line", rowX + 88, 180, 52, 16, Component.literal("Reset"), false, b -> { if (activeLineIndex >= 0) { stopPlayback(); onResetDialogueLine(activeLineIndex); } });
        addRenderableWidget(editLineBtn);
        addRenderableWidget(resetLineBtn);
        if (canCreateTopic()) {
            newTopicBtn = new RoseButton(anim, "new_topic", rowX + 144, 180, 80, 16, Component.literal(getTopicButtonLabel()), false, b -> { stopPlayback(); onCreateTopic(); });
            delTopicBtn = new RoseButton(anim, "del_topic", rowX + 228, 180, 48, 16, Component.literal("Delete"), false, b -> { stopPlayback(); onDeleteTopic(); rebuildWidgets(); });
            addRenderableWidget(newTopicBtn);
            addRenderableWidget(delTopicBtn);
        }

        int dockW = Math.min(220, Math.max(160, width / 3));
        int dx = width / 2 - dockW / 2, yVoice = height - 28, subW = dockW - 42;
        addRenderableWidget(new RoseButton(anim, "v_prev", dx, yVoice, 18, 18, Component.literal("<"), false, b -> onCycleVoice(selectedSlot, -1)));
        addRenderableWidget(new RoseButton(anim, "v_next", dx + subW - 18, yVoice, 18, 18, Component.literal(">"), false, b -> onCycleVoice(selectedSlot, 1)));
        voicePlayBtn = new RoseButton(anim, "v_play", dx + subW + 2, yVoice, 18, 18, Component.literal(">"), true, b -> { long now = System.currentTimeMillis(); if (now >= voicePreviewCooldownUntil) { voicePreviewCooldownUntil = now + 900L; onPlayVoicePreview(selectedSlot); } });
        addRenderableWidget(voicePlayBtn);
        addRenderableWidget(new RoseButton(anim, "v_dir", dx + subW + 22, yVoice, 20, 18, Component.literal("..."), false, b -> onOpenSoundsFolder()));
    }

    private void openLineEditor() {
        List<DialogueLine> lines = getDialogueLines();
        if (activeLineIndex < 0 || activeLineIndex >= lines.size() || minecraft == null) return;
        stopPlayback();
        int idx = activeLineIndex;
        minecraft.setScreen(new LineEditScreen(this, lines.get(idx).text(), txt -> onEditDialogueLine(idx, txt)));
    }

    @Override
    public void renderBackground(GuiGraphics g, int mx, int my, float pt) {}
    @Override
    public void render(GuiGraphics g, int mx, int my, float pt) {
        anim.beginFrame();
        ResourceLocation bg = getBackdropTexture();
        if (bg != null) {
            g.blit(bg, 0, 0, 0f, 0f, width, height, width, height);
            g.fill(0, 0, width, height, 0x7A090406);
        } else {
            RoseGoldTheme.drawBackdrop(g, width, height, 0f, 0f);
        }

        g.drawString(font, title, 16, 16, RoseGoldTheme.ACCENT_GOLD);

        int evW = Math.min(240, Math.max(130, (int) (width * 0.36f))), evX = width / 2 - evW / 2;
        RoseGoldTheme.drawCard(g, evX, 34, evW, 18, 0f, false);
        RoseGoldTheme.drawFittedString(g, font, getEventLabel(), evX + 6, 39, evW - 12, RoseGoldTheme.TEXT_PRIMARY);

        for (int i = 0; i < participantCount; i++) {
            int[] r = slotRect(i);
            boolean sel = (i == selectedSlot);
            float h = anim.smooth("slot_" + i, (mx >= r[0] && mx <= r[0] + r[2] && my >= r[1] && my <= r[1] + r[3]) ? 1f : 0f, 12f);
            RoseGoldTheme.drawCard(g, r[0], r[1], r[2], r[3], h, sel);
            ResourceLocation tex = getCharacterTexture(i);
            if (tex != null) g.blit(tex, r[0] + 4, r[1] + 4, 0f, 0f, r[2] - 8, r[3] - 8, r[2] - 8, r[3] - 8);
            g.drawCenteredString(font, "P" + (i + 1), r[0] + r[2] / 2, r[1] + r[3] + 3, sel ? RoseGoldTheme.ACCENT_GOLD : RoseGoldTheme.TEXT_MUTED);
        }

        List<DialogueLine> lines = getDialogueLines();
        boolean hasLine = activeLineIndex >= 0 && activeLineIndex < lines.size();
        boolean isLineSpeaking = autoPlaying || (hasLine && lastStepMs > 0L && finishedLineAtMs == 0L);
        if (voicePlayBtn != null) voicePlayBtn.active = !isLineSpeaking && System.currentTimeMillis() >= voicePreviewCooldownUntil;
        if (editLineBtn != null) editLineBtn.active = hasLine;
        if (resetLineBtn != null) resetLineBtn.active = hasLine;
        if (delTopicBtn != null) delTopicBtn.active = canDeleteTopic();

        int centerW = Math.min(290, Math.max(150, (int) (width * 0.44f))), cx = width / 2 - centerW / 2, cy = 78;
        lineHitboxes.clear(); prevArrowHitboxes.clear(); nextArrowHitboxes.clear();

        for (int i = 0; i < lines.size(); i++) {
            DialogueLine line = lines.get(i);
            boolean isActive = (i == activeLineIndex);
            boolean canCycle = canCycleDialogueLine(i);
            int y = cy + i * 24;
            lineHitboxes.add(new int[]{cx, y, centerW, 20});

            if (canCycle) {
                int[] pBox = {cx - 18, y + 1, 16, 18}, nBox = {cx + centerW + 2, y + 1, 16, 18};
                prevArrowHitboxes.add(pBox); nextArrowHitboxes.add(nBox);
                boolean hp = mx >= pBox[0] && mx <= pBox[0] + pBox[2] && my >= pBox[1] && my <= pBox[1] + pBox[3];
                boolean hn = mx >= nBox[0] && mx <= nBox[0] + nBox[2] && my >= nBox[1] && my <= nBox[1] + nBox[3];
                RoseGoldTheme.drawCard(g, pBox[0], pBox[1], pBox[2], pBox[3], hp ? 1f : 0f, false);
                g.drawCenteredString(font, "<", pBox[0] + 8, pBox[1] + 5, hp ? RoseGoldTheme.ACCENT_GOLD : RoseGoldTheme.TEXT_MUTED);
                RoseGoldTheme.drawCard(g, nBox[0], nBox[1], nBox[2], nBox[3], hn ? 1f : 0f, false);
                g.drawCenteredString(font, ">", nBox[0] + 8, nBox[1] + 5, hn ? RoseGoldTheme.ACCENT_GOLD : RoseGoldTheme.TEXT_MUTED);
            } else {
                prevArrowHitboxes.add(null); nextArrowHitboxes.add(null);
            }

            float lh = anim.smooth("line_" + i, (mx >= cx && mx <= cx + centerW && my >= y && my <= y + 20) ? 1f : 0f, 12f);
            RoseGoldTheme.drawCard(g, cx, y, centerW, 20, lh, isActive);

            String shown = line.text();
            if (isActive && lastStepMs > 0L) {
                long now = System.currentTimeMillis();
                double stepMs = Math.max(10.0, typingMsPerChar);
                if (finishedLineAtMs == 0L) {
                    charProgress += (now - lastStepMs) / stepMs;
                    lastStepMs = now;
                    int vis = Math.min(shown.length(), (int) Math.floor(charProgress));
                    if (vis > lastSpokenCharCount) {
                        for (int c = lastSpokenCharCount + 1; c <= vis; c++) {
                            char ch = shown.charAt(c - 1);
                            if (!Character.isWhitespace(ch) && (c == 1 || c % Math.max(1, soundEveryNChars) == 0)) onPlayTypingSound(line.speakerSlot());
                        }
                        lastSpokenCharCount = vis;
                    }
                    shown = shown.substring(0, vis);
                    if (vis >= line.text().length()) finishedLineAtMs = now;
                } else if (autoPlaying && now - finishedLineAtMs >= 750L) {
                    startLine(activeLineIndex + 1);
                }
            }
            RoseGoldTheme.drawFittedString(g, font, shown, cx + 6, y + 6, centerW - 12, line.color());
        }

        int dockW = Math.min(220, Math.max(160, width / 3)), dx = width / 2 - dockW / 2, yVoice = height - 28, subW = dockW - 42;
        RoseGoldTheme.drawCard(g, dx + 20, yVoice, subW - 40, 18, 0f, false);
        String vText = "P" + (selectedSlot + 1) + ": " + getVoiceLabel(selectedSlot);
        RoseGoldTheme.drawFittedString(g, font, vText, dx + 24, yVoice + 5, subW - 48, RoseGoldTheme.ACCENT_GOLD);

        super.render(g, mx, my, pt);
    }
    private int[] slotRect(int i) {
        int cardW = 30, cardH = 38;
        int x = (i % 2 == 0) ? (int) (width * 0.21f) - cardW / 2 : (int) (width * 0.79f) - cardW / 2;
        int y = (i < 2) ? 96 : 154;
        return new int[]{x, y, cardW, cardH};
    }

    @Override
    public boolean mouseClicked(double mx, double my, int btn) {
        if (btn == 0) {
            for (int i = 0; i < prevArrowHitboxes.size(); i++) {
                int[] pb = prevArrowHitboxes.get(i), nb = nextArrowHitboxes.get(i);
                if (pb != null && mx >= pb[0] && mx <= pb[0] + pb[2] && my >= pb[1] && my <= pb[1] + pb[3]) { stopPlayback(); onCycleDialogueLine(i, -1); return true; }
                if (nb != null && mx >= nb[0] && mx <= nb[0] + nb[2] && my >= nb[1] && my <= nb[1] + nb[3]) { stopPlayback(); onCycleDialogueLine(i, 1); return true; }
            }
            for (int i = 0; i < lineHitboxes.size(); i++) {
                int[] b = lineHitboxes.get(i);
                if (mx >= b[0] && mx <= b[0] + b[2] && my >= b[1] && my <= b[1] + b[3]) { autoPlaying = false; startLine(i); return true; }
            }
        }
        if (super.mouseClicked(mx, my, btn)) return true;
        if (btn == 0 && my < 176) {
            for (int i = 0; i < participantCount; i++) {
                int[] r = slotRect(i);
                if (mx >= r[0] && mx <= r[0] + r[2] && my >= r[1] && my <= r[1] + r[3]) { selectedSlot = i; return true; }
            }
        }
        return false;
    }

    @Override
    public void removed() { anim.clear(); super.removed(); }

    @Override
    public void onClose() { if (minecraft != null) minecraft.setScreen(parent); }

    private static final class LineEditScreen extends Screen {
        private final Screen parent;
        private final String initial;
        private final java.util.function.Consumer<String> onSave;
        private final AnimationEngine anim = new AnimationEngine();
        private EditBox box;

        LineEditScreen(Screen parent, String initial, java.util.function.Consumer<String> onSave) {
            super(Component.literal("Edit Dialogue Line"));
            this.parent = parent;
            this.initial = initial;
            this.onSave = onSave;
        }

        @Override
        protected void init() {
            int w = Math.min(360, width - 36), x = (width - w) / 2, y = height / 2 - 22;
            box = new EditBox(font, x + 6, y + 6, w - 12, 12, Component.literal("Line"));
            box.setBordered(false);
            box.setTextColor(RoseGoldTheme.TEXT_PRIMARY);
            box.setMaxLength(128);
            box.setValue(initial);
            addRenderableWidget(box);
            setInitialFocus(box);
            addRenderableWidget(new RoseButton(anim, "apply", x, y + 28, 96, 20, Component.literal("Apply"), true, b -> {
                String val = box.getValue().trim();
                if (!val.isEmpty()) onSave.accept(val);
                onClose();
            }));
            addRenderableWidget(new RoseButton(anim, "cancel", x + w - 80, y + 28, 80, 20, Component.translatable("rosegold.config.back"), false, b -> onClose()));
        }

        @Override public void renderBackground(GuiGraphics g, int mx, int my, float pt) {}
        @Override
        public void render(GuiGraphics g, int mx, int my, float pt) {
            anim.beginFrame();
            RoseGoldTheme.drawBackdrop(g, width, height, 0f, 0f);
            int w = Math.min(360, width - 36), x = (width - w) / 2, y = height / 2 - 22;
            g.drawString(font, title, x, y - 16, RoseGoldTheme.ACCENT_GOLD);
            RoseGoldTheme.drawCard(g, x, y, w, 20, box != null && box.isFocused() ? 1f : 0f, box != null && box.isFocused());
            super.render(g, mx, my, pt);
        }

        @Override
        public void removed() { anim.clear(); super.removed(); }

        @Override
        public void onClose() { if (minecraft != null) minecraft.setScreen(parent); }
    }
}
