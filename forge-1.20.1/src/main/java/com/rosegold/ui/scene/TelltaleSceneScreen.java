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

public abstract class TelltaleSceneScreen extends Screen {
    public record DialogueLine(boolean fromLeft, String text, int color) {}

    protected final Screen parent;
    protected final AnimationEngine anim = new AnimationEngine();
    protected final ParallaxCanvas parallax = new ParallaxCanvas(anim);
    protected boolean secondCharacterActive = false;

    protected TelltaleSceneScreen(Screen parent, Component title) { super(title); this.parent = parent; }

    protected ResourceLocation getBackdropTexture() { return null; }
    protected abstract ResourceLocation getLeftCharacterTexture();
    protected abstract ResourceLocation getRightCharacterTexture();
    protected abstract List<DialogueLine> getDialogueLines();
    protected void onDialogueLineClicked(int index, DialogueLine line) {}

    @Override
    protected void init() {
        clearWidgets();
        addRenderableWidget(new RoseButton(anim, "toggle_p2", width - 196, 12, 108, 20,
            Component.literal(secondCharacterActive ? "- Remove P2" : "+ Add P2"), !secondCharacterActive,
            b -> { secondCharacterActive = !secondCharacterActive; init(); }));
        addRenderableWidget(new RoseButton(anim, "back", width - 82, 12, 68, 20,
            Component.translatable("rosegold.config.back"), false, b -> onClose()));
    }

    @Override
    public boolean mouseClicked(double mx, double my, int btn) {
        if (btn == 0) {
            List<DialogueLine> lines = getDialogueLines();
            int startY = height / 2 - (lines.size() * 26) / 2;
            int centerW = Math.min(240, width / 3), cx = width / 2 - centerW / 2;
            for (int i = 0; i < lines.size(); i++) {
                int y = startY + i * 26;
                if (mx >= cx && mx <= cx + centerW && my >= y && my <= y + 22) { onDialogueLineClicked(i, lines.get(i)); return true; }
            }
        }
        return super.mouseClicked(mx, my, btn);
    }

    @Override
    public void render(GuiGraphics g, int mouseX, int mouseY, float partialTick) {
        anim.beginFrame(); parallax.updateCursor(mouseX, mouseY, width, height);
        ResourceLocation bg = getBackdropTexture();
        if (bg != null) parallax.renderLayer(g, bg, -24, -16, width + 48, height + 32, 12f, 1.0f);
        else RoseGoldTheme.drawBackdrop(g, width, height, parallax.offsetX(12f), parallax.offsetY(12f));

        int charW = Math.min(160, width / 4), charH = (int) (charW * 1.35f), charY = height - charH - 46;
        ResourceLocation leftTex = getLeftCharacterTexture();
        if (leftTex != null) parallax.renderLayer(g, leftTex, 24, charY, charW, charH, 22f, 1.0f);
        else RoseGoldTheme.drawCard(g, 24, charY, charW, charH, 0.2f, true);

        float p2Alpha = anim.smooth("p2_alpha", secondCharacterActive ? 1.0f : 0.28f, 8.0f);
        ResourceLocation rightTex = getRightCharacterTexture();
        if (rightTex != null) parallax.renderLayer(g, rightTex, width - charW - 24, charY, charW, charH, 22f, p2Alpha);
        else RoseGoldTheme.drawCard(g, width - charW - 24, charY, charW, charH, secondCharacterActive ? 0.2f : 0f, secondCharacterActive);

        List<DialogueLine> lines = getDialogueLines();
        int startY = height / 2 - (lines.size() * 26) / 2, centerW = Math.min(240, width / 3), cx = width / 2 - centerW / 2;
        for (int i = 0; i < lines.size(); i++) {
            DialogueLine line = lines.get(i); int y = startY + i * 26;
            boolean hov = mouseX >= cx && mouseX <= cx + centerW && mouseY >= y && mouseY <= y + 22;
            RoseGoldTheme.drawCard(g, cx, y, centerW, 22, anim.smooth("dl_" + i, hov ? 1f : 0f, 12f), false);
            String label = font.plainSubstrByWidth(line.fromLeft() ? (line.text() + " ->") : ("<- " + line.text()), centerW - 16);
            if (line.fromLeft()) g.drawString(font, label, cx + 8, y + 7, line.color());
            else g.drawString(font, label, cx + centerW - 8 - font.width(label), y + 7, line.color());
        }
        g.drawString(font, title, 16, 16, RoseGoldTheme.ACCENT_GOLD);
        super.render(g, mouseX, mouseY, partialTick);
    }

    @Override
    public void onClose() { if (minecraft != null) minecraft.setScreen(parent); }
}