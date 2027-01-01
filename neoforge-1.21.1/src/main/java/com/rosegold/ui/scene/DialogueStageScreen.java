package com.rosegold.ui.scene;

import com.rosegold.ui.anim.AnimationEngine;
import com.rosegold.ui.render.ParallaxCanvas;
import com.rosegold.ui.theme.RoseGoldTheme;
import com.rosegold.ui.widget.RoseButton;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import java.util.*;

public abstract class DialogueStageScreen extends Screen {
    public record DialogueLine(int participantIndex, String text, int color, String badge) {
        public DialogueLine(int participantIndex, String text, int color) { this(participantIndex, text, color, null); }
    }

    protected final Screen parent;
    protected final AnimationEngine anim = new AnimationEngine();
    protected final ParallaxCanvas parallax = new ParallaxCanvas(anim);
    protected int participantCount = 1;
    protected int selectedSlot = 0;
    protected int speakingSlot = 0;
    protected int activeLineIndex = -1;
    private boolean autoPlaying = false;
    private long lastStepMs = 0L;
    private double charProgress = 0.0;
    private long finishedLineAtMs = 0L;
    private int lastSoundedChar = 0;
    protected int typingMsPerChar = 45;
    protected int soundEveryNChars = 2;
    protected int pauseBetweenLinesMs = 950;

    private RoseButton editLineBtn;
    private RoseButton resetLineBtn;
    private RoseButton newTopicBtn;
    private RoseButton delTopicBtn;
    private RoseButton voicePlayBtn;
    private long voicePreviewCooldownUntil = 0L;

    protected DialogueStageScreen(Screen parent, Component title) { super(title); this.parent = parent; }

    protected ResourceLocation getBackdropTexture() { return null; }
    protected abstract ResourceLocation getCharacterTexture(int slotIndex);
    protected abstract List<DialogueLine> getDialogueLines();

    protected String getEventLabel() { return "Event"; }
    protected String getVoiceLabel(int slotIndex) { return "AUTO"; }

    protected void onCycleEvent(int dir) { boolean wasPlaying = autoPlaying; activeLineIndex = -1; speakingSlot = selectedSlot; autoPlaying = false; lastStepMs = 0L; finishedLineAtMs = 0L; if (wasPlaying) init(); }
    protected void onCycleVoice(int slotIndex, int dir) {}
    protected void onPlayVoicePreview(int slotIndex) {}
    protected void onPlayTypingSound(int slotIndex) { onPlayVoicePreview(slotIndex); }
    protected void onOpenSoundsFolder() {}
    protected boolean canCycleDialogueLine(int lineIndex) { return false; }
    protected void onCycleDialogueLine(int lineIndex, int dir) {}
    protected void onEditDialogueLine(int lineIndex, String newText) {}
    protected boolean canResetDialogueLine(int lineIndex) { return false; }
    protected void onResetDialogueLine(int lineIndex) {}
    protected boolean canCreateTopic() { return false; }
    protected boolean canDeleteTopic() { return false; }
    protected String getTopicButtonLabel() { return net.minecraft.client.resources.language.I18n.get("rosegold.sim.add_banter"); }
    protected void onCreateTopic() {}
    protected void onDeleteTopic() {}

    protected void triggerLine(int index, DialogueLine line) {
        this.activeLineIndex = index;
        int slot = Math.max(0, Math.min(participantCount - 1, line.participantIndex()));
        this.speakingSlot = slot;
        this.selectedSlot = slot;
        this.lastStepMs = System.currentTimeMillis();
        this.charProgress = 1.0;
        this.finishedLineAtMs = 0L;
        this.lastSoundedChar = 1;
        onPlayTypingSound(slot);
    }

    @Override
    protected void init() {
        clearWidgets();
        int topY = 12, rightX = width - 14;
        addRenderableWidget(new RoseButton(anim, "back", rightX - 58, topY, 58, 18,
            Component.translatable("rosegold.config.back"), false, b -> onClose()));
        rightX -= 62;

        if (participantCount > 1) {
            addRenderableWidget(new RoseButton(anim, "rem_p", rightX - 20, topY, 20, 18, Component.literal("-"), false, b -> {
                participantCount--;
                if (selectedSlot >= participantCount) selectedSlot = participantCount - 1;
                if (speakingSlot >= participantCount) speakingSlot = 0;
                stopPlayback(); activeLineIndex = -1; speakingSlot = selectedSlot;
                init();
            }));
            rightX -= 24;
        }
        if (participantCount < 4) {
            addRenderableWidget(new RoseButton(anim, "add_p", rightX - 68, topY, 68, 18,
                Component.translatable("rosegold.sim.add_player", participantCount + 1), true, b -> {
                    participantCount++;
                    selectedSlot = participantCount - 1; stopPlayback(); activeLineIndex = -1; speakingSlot = selectedSlot;
                    init();
                }));
        }

        int evW = Math.min(240, Math.max(130, (int) (width * 0.36f))), evX = width / 2 - evW / 2;
        addRenderableWidget(new RoseButton(anim, "ev_prev", evX - 20, 34, 18, 18, Component.literal("<"), false, b -> { onCycleEvent(-1); init(); }));
        addRenderableWidget(new RoseButton(anim, "ev_next", evX + evW + 2, 34, 18, 18, Component.literal(">"), false, b -> { onCycleEvent(1); init(); }));
        addRenderableWidget(new RoseButton(anim, "play_all", width / 2 - 44, 56, 88, 16,
            Component.translatable(autoPlaying ? "rosegold.sim.stop" : "rosegold.sim.play"), true, b -> toggleAutoPlay()));

        int rowX = canCreateTopic() ? (width / 2 - 138) : (width / 2 - 74);
        editLineBtn = new RoseButton(anim, "edit_line", rowX, 180, 84, 16, Component.translatable("rosegold.sim.edit_line"), true, b -> openLineEditor());
        resetLineBtn = new RoseButton(anim, "reset_line", rowX + 88, 180, 52, 16, Component.translatable("rosegold.sim.reset"), false, b -> { if (activeLineIndex >= 0 && canResetDialogueLine(activeLineIndex)) { stopPlayback(); onResetDialogueLine(activeLineIndex); } });
        addRenderableWidget(editLineBtn);
        addRenderableWidget(resetLineBtn);
        if (canCreateTopic()) {
            newTopicBtn = new RoseButton(anim, "new_topic", rowX + 144, 180, 80, 16, Component.literal(getTopicButtonLabel()), false, b -> { stopPlayback(); onCreateTopic(); });
            delTopicBtn = new RoseButton(anim, "del_topic", rowX + 228, 180, 48, 16, Component.translatable("rosegold.sim.delete"), false, b -> { stopPlayback(); onDeleteTopic(); init(); });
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

    private void stopPlayback() { autoPlaying = false; lastStepMs = 0L; finishedLineAtMs = 0L; charProgress = 0.0; }

    private void toggleAutoPlay() {
        if (autoPlaying) stopPlayback();
        else { autoPlaying = true; List<DialogueLine> lines = getDialogueLines(); if (!lines.isEmpty()) triggerLine(0, lines.get(0)); else autoPlaying = false; }
        init();
    }

    private int[] getSlotRect(int slot) {
        int fw = Math.min(132, Math.max(84, width / 6)), fh = (int) (fw * 1.45f);
        int bw = (int) (fw * 0.82f), bh = (int) (fh * 0.82f);
        int fy = height - fh - 38, by = fy - 14;
        return switch (slot) {
            case 0 -> new int[]{14, fy, fw, fh, 26};
            case 1 -> new int[]{width - fw - 14, fy, fw, fh, 26};
            case 2 -> new int[]{14 + (int) (fw * 0.78f), by, bw, bh, 15};
            default -> new int[]{width - bw - 14 - (int) (fw * 0.78f), by, bw, bh, 15};
        };
    }

    private static boolean isDots(String s, int idx) {
        if (idx < 0 || idx >= s.length()) return false;
        if (s.charAt(idx) == 0x2026) return true;
        if (s.charAt(idx) != '.') return false;
        int run = 1;
        for (int i = idx - 1; i >= 0 && s.charAt(i) == '.'; i--) run++;
        for (int i = idx + 1; i < s.length() && s.charAt(i) == '.'; i++) run++;
        return run >= 3;
    }

    @Override
    public void renderBackground(GuiGraphics g, int mx, int my, float pt) {}
    @Override
    public boolean mouseClicked(double mx, double my, int btn) {
        if (super.mouseClicked(mx, my, btn)) return true;
        if (btn == 0 && my >= 74 && my <= height - 34) {
            List<DialogueLine> lines = getDialogueLines();
            int startY = 82, centerW = Math.min(350, Math.max(170, (int) (width * 0.52f))), cx = width / 2 - centerW / 2;
            for (int i = 0; i < lines.size(); i++) {
                int y = startY + i * 24;
                if (canCycleDialogueLine(i)) {
                    if (mx >= cx - 18 && mx <= cx - 2 && my >= y + 1 && my <= y + 19) { stopPlayback(); onCycleDialogueLine(i, -1); return true; }
                    if (mx >= cx + centerW + 2 && mx <= cx + centerW + 18 && my >= y + 1 && my <= y + 19) { stopPlayback(); onCycleDialogueLine(i, 1); return true; }
                }
                if (mx >= cx && mx <= cx + centerW && my >= y && my <= y + 20) { autoPlaying = false; triggerLine(i, lines.get(i)); return true; }
            }
            for (int slot = 0; slot < participantCount; slot++) {
                int[] r = getSlotRect(slot);
                if (mx >= r[0] && mx <= r[0] + r[2] && my >= r[1] && my <= r[1] + r[3]) {
                    boolean wasAuto = autoPlaying; stopPlayback(); selectedSlot = slot; speakingSlot = slot;
                    for (int i = 0; i < lines.size(); i++) { if (lines.get(i).participantIndex() == slot) { triggerLine(i, lines.get(i)); break; } }
                    if (wasAuto) init();
                    return true;
                }
            }
        }
        return false;
    }

    @Override
    public void render(GuiGraphics g, int mouseX, int mouseY, float partialTick) {
        anim.beginFrame(); parallax.updateCursor(mouseX, mouseY, width, height);
        if (autoPlaying && finishedLineAtMs > 0L) {
            List<DialogueLine> lines = getDialogueLines();
            int next = activeLineIndex + 1;
            long waitMs = (next < lines.size()) ? pauseBetweenLinesMs : 120L;
            if ((System.currentTimeMillis() - finishedLineAtMs) >= waitMs) {
                if (next < lines.size()) triggerLine(next, lines.get(next));
                else { autoPlaying = false; init(); }
            }
        }

        ResourceLocation bg = getBackdropTexture();
        if (bg != null) parallax.renderLayer(g, bg, -24, -16, width + 48, height + 32, 10f, 1.0f);
        else RoseGoldTheme.drawBackdrop(g, width, height, parallax.offsetX(10f), parallax.offsetY(10f));

        int[] drawOrder = {2, 3, 0, 1};
        for (int slot : drawOrder) {
            if (slot > participantCount) continue;
            boolean isGhost = (slot == participantCount);
            boolean isSpeaking = !isGhost && (speakingSlot == slot);
            float alpha = anim.smooth("slot_a_" + slot, isGhost ? 0.24f : (isSpeaking || participantCount == 1 ? 1.0f : 0.50f), 9.0f);
            int[] r = getSlotRect(slot);
            ResourceLocation tex = getCharacterTexture(slot);
            if (tex != null) parallax.renderLayer(g, tex, r[0], r[1], r[2], r[3], r[4], alpha);
            else {
                g.pose().pushPose(); g.pose().translate(parallax.offsetX(r[4]), parallax.offsetY(r[4]), 0f);
                int aByte = (int) (alpha * 180) << 24;
                g.fill(r[0] + 12, r[1] + 24, r[0] + r[2] - 12, r[1] + r[3], aByte | 0x261C20);
                int headS = r[2] / 3;
                g.fill(r[0] + r[2] / 2 - headS / 2, r[1] + 4, r[0] + r[2] / 2 + headS / 2, r[1] + 4 + headS, aByte | (isSpeaking ? 0xE5A49B : 0x6E555B));
                String tag = isGhost ? "+ " + net.minecraft.client.resources.language.I18n.get("rosegold.sim.player", slot + 1) : net.minecraft.client.resources.language.I18n.get("rosegold.sim.player", slot + 1);
                g.drawCenteredString(font, tag, r[0] + r[2] / 2, r[1] + r[3] / 2, isSpeaking ? RoseGoldTheme.ACCENT_GOLD : RoseGoldTheme.TEXT_MUTED);
                g.pose().popPose();
            }
        }
        int evW = Math.min(240, Math.max(130, (int) (width * 0.36f))), evX = width / 2 - evW / 2;
        RoseGoldTheme.drawCard(g, evX, 34, evW, 18, 0f, true);
        RoseGoldTheme.drawFittedCentered(g, font, getEventLabel(), width / 2, 39, evW - 10, RoseGoldTheme.ACCENT_GOLD);

        List<DialogueLine> lines = getDialogueLines();
        boolean hasLine = activeLineIndex >= 0 && activeLineIndex < lines.size();
        boolean isLineSpeaking = autoPlaying || (hasLine && lastStepMs > 0L && finishedLineAtMs == 0L);
        if (voicePlayBtn != null) voicePlayBtn.active = !isLineSpeaking && System.currentTimeMillis() >= voicePreviewCooldownUntil;
        if (editLineBtn != null) editLineBtn.active = hasLine;
        if (resetLineBtn != null) resetLineBtn.active = hasLine && canResetDialogueLine(activeLineIndex);
        if (delTopicBtn != null) delTopicBtn.active = canDeleteTopic();

        int startY = 82, centerW = Math.min(350, Math.max(170, (int) (width * 0.52f))), cx = width / 2 - centerW / 2;
        for (int i = 0; i < lines.size(); i++) {
            DialogueLine line = lines.get(i); int y = startY + i * 24;
            boolean hov = mouseX >= cx && mouseX <= cx + centerW && mouseY >= y && mouseY <= y + 20;
            boolean act = (i == activeLineIndex);
            if (canCycleDialogueLine(i)) {
                boolean hp = mouseX >= cx - 18 && mouseX <= cx - 2 && mouseY >= y + 1 && mouseY <= y + 19;
                boolean hn = mouseX >= cx + centerW + 2 && mouseX <= cx + centerW + 18 && mouseY >= y + 1 && mouseY <= y + 19;
                RoseGoldTheme.drawCard(g, cx - 18, y + 1, 16, 18, hp ? 1f : 0f, false);
                g.drawCenteredString(font, "<", cx - 10, y + 6, hp ? RoseGoldTheme.ACCENT_GOLD : RoseGoldTheme.TEXT_MUTED);
                RoseGoldTheme.drawCard(g, cx + centerW + 2, y + 1, 16, 18, hn ? 1f : 0f, false);
                g.drawCenteredString(font, ">", cx + centerW + 10, y + 6, hn ? RoseGoldTheme.ACCENT_GOLD : RoseGoldTheme.TEXT_MUTED);
            }
            RoseGoldTheme.drawCard(g, cx, y, centerW, 20, anim.smooth("dl_" + i, (hov || act) ? 1f : 0f, 12f), act);
            if (line.badge() != null && !line.badge().isEmpty()) {
                RoseGoldTheme.drawFittedCentered(g, font, line.badge(), cx + centerW / 2, y - 8, centerW - 16, RoseGoldTheme.ACCENT_ROSE);
            }
            String full = line.text(), shown = full;
            if (act && lastStepMs > 0L && !full.isEmpty()) {
                long now = System.currentTimeMillis();
                double rem = Math.max(0L, now - lastStepMs); lastStepMs = now;
                double stepMs = Math.max(20.0, typingMsPerChar);
                while (rem > 0.0 && charProgress < full.length()) {
                    int idx = Math.min(full.length() - 1, (int) charProgress);
                    boolean dots = isDots(full, idx), after = idx > 0 && isDots(full, idx - 1) && !dots;
                    double eff = stepMs * (dots ? 3.5 : (after ? 8.0 : 1.0));
                    double toNext = (Math.floor(charProgress) + 1.0 - charProgress) * eff;
                    if (rem >= toNext) { rem -= toNext; charProgress = Math.floor(charProgress) + 1.0; }
                    else { charProgress += rem / eff; rem = 0.0; }
                }
                int vis = Math.max(1, Math.min(full.length(), (int) charProgress));
                shown = full.substring(0, vis);
                if (vis > lastSoundedChar) {
                    for (int c = lastSoundedChar; c < vis; c++) {
                        if ((isDots(full, c) || (c + 1) % Math.max(1, soundEveryNChars) == 0) && !Character.isWhitespace(full.charAt(c))) { onPlayTypingSound(speakingSlot); break; }
                    }
                    lastSoundedChar = vis;
                }
                if (vis >= full.length() && finishedLineAtMs == 0L) finishedLineAtMs = now;
            }
            RoseGoldTheme.drawFittedCentered(g, font, shown, cx + centerW / 2, y + 6, centerW - 12, line.color());
        }

        int dockW = Math.min(220, Math.max(160, width / 3)), dx = width / 2 - dockW / 2, yVoice = height - 28, subW = dockW - 42;
        RoseGoldTheme.drawCard(g, dx + 20, yVoice, subW - 40, 18, 0f, false);
        RoseGoldTheme.drawFittedCentered(g, font, net.minecraft.client.resources.language.I18n.get("rosegold.sim.player", selectedSlot + 1) + ": " + RoseGoldTheme.named(getVoiceLabel(selectedSlot)), dx + 20 + (subW - 40) / 2, yVoice + 5, subW - 44, RoseGoldTheme.ACCENT_GOLD);
        g.drawString(font, title, 16, 16, RoseGoldTheme.ACCENT_GOLD);
        super.render(g, mouseX, mouseY, partialTick);
    }

    @Override public void removed() { anim.clear(); super.removed(); }
    @Override public void onClose() { if (minecraft != null) minecraft.setScreen(parent); }

    private static final class LineEditScreen extends Screen {
        private final Screen parent; private final String initial; private final java.util.function.Consumer<String> onSave;
        private final AnimationEngine anim = new AnimationEngine(); private EditBox box;
        LineEditScreen(Screen parent, String initial, java.util.function.Consumer<String> onSave) { super(Component.translatable("rosegold.sim.edit_title")); this.parent = parent; this.initial = initial; this.onSave = onSave; }
        @Override protected void init() {
            int w = Math.min(360, width - 36), x = (width - w) / 2, y = height / 2 - 22;
            box = new EditBox(font, x + 6, y + 6, w - 12, 12, Component.literal("Line")); box.setBordered(false); box.setTextColor(RoseGoldTheme.TEXT_PRIMARY); box.setMaxLength(128); box.setValue(initial); addRenderableWidget(box); setInitialFocus(box);
            addRenderableWidget(new RoseButton(anim, "apply", x, y + 28, 96, 20, Component.translatable("rosegold.sim.apply"), true, b -> { String val = box.getValue().trim(); if (!val.isEmpty()) onSave.accept(val); onClose(); }));
            addRenderableWidget(new RoseButton(anim, "cancel", x + w - 80, y + 28, 80, 20, Component.translatable("rosegold.config.back"), false, b -> onClose()));
        }

        @Override public void renderBackground(GuiGraphics g, int mx, int my, float pt) {}
        @Override public void render(GuiGraphics g, int mx, int my, float pt) {
            anim.beginFrame(); RoseGoldTheme.drawBackdrop(g, width, height, 0f, 0f);
            int w = Math.min(360, width - 36), x = (width - w) / 2, y = height / 2 - 22;
            g.drawString(font, title, x, y - 16, RoseGoldTheme.ACCENT_GOLD);
            RoseGoldTheme.drawCard(g, x, y, w, 20, box != null && box.isFocused() ? 1f : 0f, box != null && box.isFocused());
            super.render(g, mx, my, pt);
        }
        @Override public void removed() { anim.clear(); super.removed(); }
        @Override public void onClose() { if (minecraft != null) minecraft.setScreen(parent); }
    }
}
