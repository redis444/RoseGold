package com.rosegold.ui.widget;

import com.rosegold.ui.anim.AnimationEngine;
import com.rosegold.ui.theme.RoseGoldTheme;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.network.chat.Component;

public final class RoseButton extends Button {
    private final AnimationEngine anim;
    private final String animKey;
    private final boolean primary;

    public RoseButton(AnimationEngine anim, String key, int x, int y, int w, int h, Component msg, boolean primary, OnPress onPress) {
        super(x, y, w, h, msg, onPress, DEFAULT_NARRATION);
        this.anim = anim;
        this.animKey = "btn_" + key;
        this.primary = primary;
    }

    @Override
    protected void renderWidget(GuiGraphics g, int mouseX, int mouseY, float partialTick) {
        float target = (this.active && this.isHoveredOrFocused()) ? 1.0f : 0.0f;
        float hover = anim.smooth(animKey, target, 12.0f);
        RoseGoldTheme.drawCard(g, getX(), getY(), width, height, hover, primary && active);
        int textColor = !active ? RoseGoldTheme.TEXT_MUTED : (primary ? RoseGoldTheme.ACCENT_GOLD : RoseGoldTheme.TEXT_PRIMARY);
        var font = Minecraft.getInstance().font;
        int textWidth = font.width(getMessage());
        float scale = textWidth > width - 6 ? (width - 6) / (float) textWidth : 1.0f;
        g.pose().pushPose();
        g.pose().translate(getX() + width / 2.0f, getY() + height / 2.0f, 0.0f);
        g.pose().scale(scale, scale, 1.0f);
        g.drawString(font, getMessage(), -textWidth / 2, -4, textColor);
        g.pose().popPose();
    }
}